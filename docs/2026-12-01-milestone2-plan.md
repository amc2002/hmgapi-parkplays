# EV6 Plex Player, Milestone 2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Plex Player 0.10.0: browse the full libraries (movies; shows > seasons > episodes), step quality down automatically when the stream keeps stalling, keep the radio silent after the app is left, and fix the milestone 1 review items that matter in the car.

**Architecture:** Same `player/` project and patterns as milestone 1. New pure classes (library parsing, paging, step-down) are unit-tested on the PC; new screens (`LibraryActivity`, `ShowActivity`) reuse `Style`, `PosterCache`, `Http`, `Settings` and open `PlayerActivity` exactly as Home does.

**Tech Stack:** unchanged from milestone 1 (Java 8, AGP 8.7.3, Gradle 8.9, minSdk/targetSdk 19, Media3 1.4.1, JUnit 4 + org.json).

**Spec:** `docs/2026-11-30-plex-player-design.md`, sections 6.1 (screens), 6.3 (step-down rule), 8a-8c (car findings and the tester's decisions; 8c defines this milestone).

## Global Constraints

- Everything in milestone 1's Global Constraints still holds (package, API 19, GET_TASKS, SafeCodecSelector, no disk cache, redacted log, NEMESIS Wi-Fi text, look, Plex headers).
- Version 0.10.0: `BuildInfo.VERSION = "0.10.0"`, `versionCode 3`, mod.json `"version": "0.10.0"`.
- Plex calls (confirmed from Plezy's client 2026-12-01): libraries `GET <server>/library/sections` (`MediaContainer.Directory[]`: `key`, `title`, `type` = `movie` | `show`); contents `GET <server>/library/sections/<key>/all?X-Plex-Container-Start=<n>&X-Plex-Container-Size=60` (`MediaContainer.Metadata[]`, `MediaContainer.totalSize`); children `GET <server>/library/metadata/<ratingKey>/children` (show -> seasons, season -> episodes).
- Page size 60. Posters 240x360 as in milestone 1, through `PosterCache` (memory only).
- Step-down order (design 6.3, the tester prefers lower resolution at a healthy bitrate): `P720_HIGH -> P480_HIGH`, `P720_STD -> P480_HIGH`, `P480_HIGH -> P480_STD`, `P480_STD -> none`. Trigger: 3 stalls (buffering after the first frame) within 120 s. One step per trigger, then the stall count restarts. Never step up automatically. The on-screen note says "Quality lowered to <label>".
- Audio focus: held from the moment the app opens and NOT released when the app is left (the tester: "silence instead of the radio until something else plays is fine").
- Out of scope (milestone 3): subtitle and audio track choice.

## Review Focus

1. A library with more than 60 items: "Load more" fetches the next page from `start + 60` and stops when `totalSize` is reached (no endless button). Test in Task 1 (`Page.nextStart`).
2. A show with a single season: still lists the season, and an episode list with episode numbers (`S2E1 - Title`). Test in Task 1 (`Item.episodeLabel`).
3. A stall right after a seek or quality change (buffering before the first frame) does not count toward step-down. Test in Task 2 (`StallWatch`).
4. Stalls at the lowest preset: no further step, no note, no restart loop. Test in Task 2.
5. Hotspot gone for 2-3 minutes: the player keeps retrying for 3 minutes before "Lost the connection", however fast the failures come; a 5xx says the server had a problem, not the hotspot. Test in Task 3 (`RetryPolicy`).

---

### Task 1: Library data (pure Java)

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/plex/Section.java`, `Page.java`
- Modify: `plex/Item.java` (add fields `leafCount`, `viewedLeafCount`, method `episodeLabel()`)
- Test: `player/app/src/test/java/dev/amc2002/plexplayer/plex/LibraryTest.java`

**Interfaces:**
- Produces:
  - `Section` fields `String key, title, type`; `static List<Section> Section.parse(JSONObject mediaContainer)` keeping only `movie` and `show` libraries, in server order.
  - `Page` fields `List<Item> items; int start; int totalSize`; `static Page Page.parse(JSONObject mediaContainer, int start)`; `int nextStart()` = `start + items.size()` when that is `< totalSize`, else `-1`; `static String Page.query(int start)` = `"X-Plex-Container-Start=<start>&X-Plex-Container-Size=60"`.
  - `Item.episodeLabel()` = `"S<season>E<episode> - <title>"` for episodes, `title` otherwise; `Item.leafCount`, `Item.viewedLeafCount` (shows and seasons; 0 when absent). `Item(JSONObject)` becomes package-visible to `Page` (already is).

- [ ] **Step 1: Write the failing tests**

```java
// sections: one movie, one show, one music library -> 2 kept
List<Section> s = Section.parse(new JSONObject("{\"Directory\":[{\"key\":\"1\",\"title\":\"Movies\",\"type\":\"movie\"},"
    + "{\"key\":\"2\",\"title\":\"TV Shows\",\"type\":\"show\"},{\"key\":\"3\",\"title\":\"Music\",\"type\":\"artist\"}]}"));
assertEquals(2, s.size()); assertEquals("TV Shows", s.get(1).title); assertEquals("show", s.get(1).type);
// page: 60 items of 130 starting at 60 -> nextStart 120; last page (10 items from 120) -> -1
assertEquals(120, Page.parse(mcWith(60, 130), 60).nextStart());
assertEquals(-1, Page.parse(mcWith(10, 130), 120).nextStart());
assertEquals(-1, Page.parse(mcWith(0, 0), 0).nextStart());
assertEquals("X-Plex-Container-Start=60&X-Plex-Container-Size=60", Page.query(60));
// episode label
assertEquals("S2E1 - Monster", episode("Monster", 2, 1).episodeLabel());
Item s2 = season("Season 2", /* leafCount */ 6, /* viewedLeafCount */ 2);
assertEquals("Season 2", s2.title); assertEquals(6, s2.leafCount); assertEquals(2, s2.viewedLeafCount);
// test helpers mcWith(n, total), episode(title, season, index), season(title, leaf, viewed) build the JSON in the test
```

- [ ] **Step 2:** Run `sh player/tools/gw.sh :app:testReleaseUnitTest`. Expected: FAIL (missing classes/methods).
- [ ] **Step 3:** Implement `Section`, `Page`, the `Item` additions.
- [ ] **Step 4:** Run tests. Expected: PASS.
- [ ] **Step 5:** Commit `player: library sections, paging, episode labels`.

### Task 2: Automatic step-down (pure Java)

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/play/StepDown.java`, `StallWatch.java`
- Test: `player/app/src/test/java/dev/amc2002/plexplayer/play/StepDownTest.java`

**Interfaces:**
- Produces: `static Preset StepDown.next(Preset p)` (order in Global Constraints; `null` after `P480_STD`); `StallWatch` with `void firstFrame()`, `boolean stall(long nowMs)` returning true when the 3rd stall after the first frame falls within 120 s of the 1st counted one (then it resets), `void reset()` (called on every new stream).

- [ ] **Step 1: Write the failing tests**

```java
assertEquals(Preset.P480_HIGH, StepDown.next(Preset.P720_HIGH));
assertEquals(Preset.P480_HIGH, StepDown.next(Preset.P720_STD));
assertEquals(Preset.P480_STD, StepDown.next(Preset.P480_HIGH));
assertNull(StepDown.next(Preset.P480_STD));
StallWatch w = new StallWatch();
assertFalse(w.stall(0));                 // before the first frame: not counted (Review Focus 3)
w.firstFrame();
assertFalse(w.stall(10_000)); assertFalse(w.stall(20_000)); assertTrue(w.stall(30_000));
assertFalse(w.stall(31_000));            // reset after a trigger
StallWatch slow = new StallWatch(); slow.firstFrame();
slow.stall(0); slow.stall(100_000); assertFalse(slow.stall(130_000)); // 1st has aged out of 120 s
```

- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement. **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit `player: automatic quality step-down rule`.

### Task 3: Retry by time, and the other review fixes

**Files:**
- Modify: `play/RetryPolicy.java`, `ui/PlayerActivity.java`, `ui/PlayerOverlay.java`, `ui/HomeActivity.java`, `ui/SignInActivity.java`, `net/SignIn.java`
- Test: `play/PlayerLogicTest.java` (RetryPolicy cases updated), `play/RetryPolicyTimeTest.java`

**Interfaces:**
- Produces: `RetryPolicy.onError(int status, long nowMs)` returns `RETRY` for network errors and 5xx until 3 minutes have passed since the first error of the current outage (`onPlaying()` ends an outage), then `GIVE_UP_EXHAUSTED`; 4xx stays `GIVE_UP_TERMINAL`; `boolean lastWasServerError()` true when the last error was a 5xx. Retry delay grows 3 s, 6 s, 10 s, then stays at 10 s (`long nextDelayMs()`).

- [ ] **Step 1: Write the failing tests**

```java
RetryPolicy p = new RetryPolicy();
for (long t = 0; t < 180_000; t += 1_000) assertEquals(RetryPolicy.Decision.RETRY, p.onError(-1, t)); // fast failures, 3 min
assertEquals(RetryPolicy.Decision.GIVE_UP_EXHAUSTED, p.onError(-1, 180_001));
RetryPolicy q = new RetryPolicy(); q.onError(503, 0); assertTrue(q.lastWasServerError());
RetryPolicy d = new RetryPolicy(); d.onError(-1, 0); assertEquals(3000, d.nextDelayMs());
d.onError(-1, 3000); assertEquals(6000, d.nextDelayMs()); d.onError(-1, 9000); assertEquals(10000, d.nextDelayMs());
d.onError(-1, 19000); assertEquals(10000, d.nextDelayMs());
RetryPolicy r = new RetryPolicy(); r.onError(-1, 0); r.onPlaying(); assertEquals(RetryPolicy.Decision.RETRY, r.onError(-1, 500_000));
```
(Remove milestone 1's count-based cases `elevenErrorsInFiveMinutesGiveUp` and `oldErrorsAgeOut`; keep the 4xx and onPlaying cases.)

- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement `RetryPolicy`. **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Wire (Android, no PC test): PlayerActivity uses `nextDelayMs()`; on give-up after a 5xx the message is "Your Plex server had a problem. Try again in a minute."; `PlayerOverlay` ignores the seek bar when the duration is unknown (0); `HomeActivity` rebuilds its screen after a successful load that follows a "No internet" screen; `SignInActivity` stops the code polling when it is destroyed (`SignIn.cancel()` flag checked in both polling loops); on-screen error text passes through `Redact.text`.
- [ ] **Step 6:** Build, tests PASS, `check-apk.sh` OK. Commit `player: retry by time, server-error message, review fixes`.

### Task 4: Library screens

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/ui/LibraryActivity.java`, `ui/ShowActivity.java`, `ui/PosterGrid.java`
- Modify: `ui/HomeActivity.java` (a row of library buttons under the top bar), `AndroidManifest.xml`

**Interfaces:**
- Consumes: Task 1 `Section`, `Page`, `Item.episodeLabel`; milestone 1 `Settings`, `Http`, `PlexHeaders`, `Images`, `PosterCache`, `Resume`, `Style`, `NoInternetView`.
- Produces: Home shows one button per `Section` (loaded with Continue Watching). `LibraryActivity` (extras `sectionKey`, `sectionTitle`, `sectionType`) shows a 6-column poster grid (`PosterGrid`: posters 240x360, title under each, progress bar when `viewOffsetMs > 0`), pages of 60 with a "Load more" button while `nextStart() >= 0`. Movie tap: opens PlayerActivity like Home (`Resume.startMs`). Show tap: `ShowActivity` (extras `ratingKey`, `title`) lists seasons as buttons along the top (`children` of the show), and the chosen season's episodes below as rows (`episodeLabel()`, progress bar, tap plays). Opens on the first season with unwatched episodes (`viewedLeafCount < leafCount`), else the first. Network failures show `NoInternetView` with Retry.

- [ ] **Step 1:** Implement (Android screens; their data logic is Task 1's).
- [ ] **Step 2:** Build, tests PASS, `check-apk.sh` OK. Commit `player: library and show screens`.

### Task 5: Step-down and focus wiring

**Files:**
- Modify: `ui/PlayerActivity.java`, `App.java`

- [ ] **Step 1:** PlayerActivity: `StallWatch.reset()` in `beginStream`, `firstFrame()` in `onRenderedFirstFrame`, `stall(now)` on `STATE_BUFFERING`; when it returns true and `StepDown.next(preset) != null`: set the preset, log `step-down <from> -> <to>`, show "Quality lowered to <label>" for 4 s, restart the stream at the current position.
- [ ] **Step 2:** App: the ForegroundCounter's `left()` no longer releases focus; it logs `focus kept after leaving (silence instead of the radio)`.
- [ ] **Step 3:** Build, tests PASS, `check-apk.sh` OK. Commit `player: automatic step-down, keep audio focus after leaving`.

### Task 6: Version 0.10.0, README, stick

**Files:**
- Modify: `BuildInfo.java`, `app/build.gradle`, `mod/plex-player/mod.json`, `tools/build.sh` (README text), `plex/PlexHeadersTest.java` (version 0.10.0)

- [ ] **Step 1:** Update the version test to `"0.10.0"`; run; Expected: FAIL. Bump the versions; run; Expected: PASS.
- [ ] **Step 2:** README: libraries (Home buttons, Load more, seasons and episodes), automatic quality step-down ("Quality lowered to ..."), the radio stays silent after leaving the app, what to note on this test (library browsing, any "Quality lowered" note, what the car's own source buttons do after leaving the app).
- [ ] **Step 3:** `test-mod.sh` PASS; `build.sh <sdk> <key>` done; copy the stick to `<local path>`. Commit `player 0.10.0: milestone 2`.
