# EV6 Plex Player, Milestone 1 (parked player) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A usable HMG-API mod app for parked use: sign in by link code, open on Continue Watching, play a title with Media3 (letterboxed, resumed, position reported to Plex, quality chosen on the player), and log every audio stage so the "no audio" problem from car run 3 is located on the first car test.

**Architecture:** New Gradle project `player/` in the existing repo, beside `probe/`. Proven probe code (redaction, logging, HTTP/TLS, Plex request building, the safe decoder selector) is copied into package `dev.amc2002.plexplayer` with its tests. Pure logic is unit-tested on the PC; screens are verified on the car. Packaged like the probe: HMG-API mod with the app, a root export service for the diagnostics log, and a launcher tile. Milestone 2 (separate plan, after this one is on the car): library browsing, audio/subtitle track choice, automatic quality step-down, settings polish.

**Tech Stack:** Java 8 language level, AGP 8.7.3, Gradle 8.9 wrapper, compileSdk 35, minSdk/targetSdk 19, AndroidX Media3 1.4.1 (exoplayer, exoplayer-hls), androidx.multidex 2.0.1, JUnit 4 + org.json (tests), HMG-API mod SDK 1.1.0, portable JDK 17.

**Spec:** `docs/2026-11-30-plex-player-design.md` (approved 2026-11-30), including sections 8a (car run 1) and 8b (car run 3), which override earlier sections where they differ.

## Global Constraints

- minSdk 19, targetSdk 19 (Android 4.4.2, armeabi-v7a), screen 1920x720. Java only.
- Package `dev.amc2002.plexplayer`; mod id `plex-player`, name "Plex Player", version `0.9.0`, `"hmgapi": ">=1.1.0"`, authors `["amc2002"]`, license AGPL-3.0. App `versionName "0.9.0"`, `versionCode 1`.
- Media3 pinned to 1.4.1. Every Media3 player is built with `new DefaultRenderersFactory(ctx).setMediaCodecSelector(new SafeCodecSelector())` (spec 8b: OMX.google.h264.decoder throws; stock lookup fails).
- Manifest MUST declare `android.permission.GET_TASKS` (spec 8b: every `Activity.finish()` crashed without it), plus INTERNET, ACCESS_NETWORK_STATE, ACCESS_WIFI_STATE.
- Internet is NEMESIS Wi-Fi on his phone hotspot (spec 8a). The "no internet" screen says: "No internet. Connect the head unit to your phone's hotspot in NEMESIS Manager > WiFi." `mod.json` keeps `"wifi": {"home": true}` (the configuration that worked in runs 2-3).
- Nothing large on the head unit: no Media3 cache, no download code, no HTTP response cache, artwork in memory only (LruCache, max 16 MB). Saved files: SharedPreferences + one diagnostics log (`files/player-log.txt`, trimmed to its last 256 KB at app start).
- The log never contains Plex tokens (use `Redact`), VIN, serial, GPS, Wi-Fi names or account email.
- Plex client headers: `X-Plex-Product: EV6 Plex Player`, `X-Plex-Version: 0.9.0`, `X-Plex-Platform: Android`, `X-Plex-Platform-Version: 4.4.2`, `X-Plex-Device: EV6 head unit`, `X-Plex-Device-Name: EV6`, `X-Plex-Client-Identifier: <UUID made once>`, `Accept: application/json`, plus `X-Plex-Token` when signed in.
- Quality presets (resolution and bitrate set separately; the tester prefers lower resolution at a healthy bitrate): `P720_HIGH` 1280x720 / 4000 kbps / q100 (default), `P720_STD` 1280x720 / 2500 / q100, `P480_HIGH` 720x480 / 2500 / q100, `P480_STD` 720x480 / 1500 / q100.
- Plex calls (confirmed from Plezy's client 2026-11-30): sign-in PIN `POST https://plex.tv/api/v2/pins` (non-strong) + poll `GET .../pins/{id}`; servers `GET https://plex.tv/api/v2/resources?includeHttps=1&includeRelay=1`; Continue Watching `GET <server>/hubs?identifier=home.continue,home.ondeck&count=20`; stream `GET <server>/video/:/transcode/universal/start.m3u8` (probe's `Transcode.url`); progress `POST <server>/:/timeline?ratingKey=&key=/library/metadata/<rk>&time=<ms>&state=playing|paused|stopped&duration=<ms>` with header `X-Plex-Session-Identifier`; posters `<server>/photo/:/transcode?width=&height=&minSize=1&upscale=0&url=<thumb path>&X-Plex-Token=`.
- Look: dark background `#101010`, text `#DCDCDC`, accent cream `#FFDF9E`; touch targets at least 96 px tall; no Plex logo or artwork of Plex Inc.
- Repo `<repo>` (local, no remote); author key `<author key>` (never in the repo, never printed); SDK at `<HMG-API SDK>`.

## Review Focus

1. Server ends the session (timeline answer carries `terminationCode`) or the stream returns HTTP 400/404 mid-play: the player shows a plain message and stops reporting, never loops "Reconnecting...". Test in Task 2 (`Timeline.terminated`) and Task 3 (`RetryPolicy` gives up on 4xx).
2. Hotspot drops for 20-60 s while parked away from home: playback shows "Reconnecting...", retries from the last position, and resumes without a restart by hand. Test in Task 3 (`RetryPolicy`).
3. A title watched almost to the end (viewOffset within 60 s of duration, or no duration) starts from 0, not 5 s before the credits end. Test in Task 2 (`Resume.startMs`).
4. Continue Watching lists the same episode in both "continue" and "on deck" hubs: shown once, keeping the in-progress copy. Test in Task 2 (`Hubs.continueWatching`).
5. A 2.39:1 movie and a 4:3 show on the 1920x720 screen: letterboxed/pillarboxed, never stretched (run 3 stretched). Test in Task 3 (`Fit.box`).

---

### Task 1: Project, ported core code, crash log, diagnostics log

**Files:**
- Create: `player/` Gradle project copied from `probe/` (settings.gradle with rootProject "plex-player", build.gradle, gradle.properties, wrapper, `tools/gw.sh`, `tools/check-apk.sh` with package `dev.amc2002.plexplayer`), `player/README.md`.
- Create (copy from probe, package renamed `dev.amc2002.plexprobe` -> `dev.amc2002.plexplayer`, tests copied with them): `log/Redact.java`, `log/Errors.java`, `log/ProbeLog.java` (rename class to `DiagLog`, same API), `log/BusyGate.java`, `net/PemCerts.java`, `net/Tls12SocketFactory.java`, `net/Http.java`, `plex/Pin.java`, `plex/Server.java`, `plex/Connection.java`, `plex/Connections.java`, `plex/Transcode.java`, `plex/PlexHeaders.java`, `play/SafeCodecs.java`, `play/PlatformCodecs.java`, `play/SafeCodecSelector.java` (logs via `App.log`), `assets/cacert.pem`.
- Create: `plex/Preset.java` (the four presets in Global Constraints), `App.java` (Application: opens `DiagLog` on `files/player-log.txt` after trimming to the last 256 KB, sets the crash handler that writes `CRASH ... Errors.describe(e)` then delegates), `ProbeLog`-equivalent tests renamed.
- Test: all copied tests, plus `plex/PresetTest.java`, `log/LogTrimTest.java`.

**Interfaces:**
- Produces: `App.log` (static `DiagLog`, never null after `Application.onCreate`); `static void LogTrim.trim(File f, long maxBytes)` keeping the last `maxBytes` bytes starting at a line boundary; `enum Preset { P720_HIGH, P720_STD, P480_HIGH, P480_STD; String resolution; int kbps; int quality; String label; }` with labels "720p high", "720p standard", "480p high", "480p standard"; everything else keeps the probe's signatures.

- [ ] **Step 1:** Copy the project skeleton and the files above; rename packages; set versions, product header and `GET_TASKS` permission; application class `.App`.
- [ ] **Step 2: Write the failing tests**

```java
// PresetTest
assertEquals("1280x720", Preset.P720_HIGH.resolution); assertEquals(4000, Preset.P720_HIGH.kbps);
assertEquals(2500, Preset.P720_STD.kbps); assertEquals("720x480", Preset.P480_HIGH.resolution);
assertEquals(2500, Preset.P480_HIGH.kbps); assertEquals(1500, Preset.P480_STD.kbps);
assertEquals("480p high", Preset.P480_HIGH.label);
// LogTrimTest: a file with lines "a..." x 10 of 100 bytes each, trim to 350 -> file starts at a line start, length <= 350, ends with the last line
// PlexHeadersTest: product "EV6 Plex Player", version "0.9.0"
```

- [ ] **Step 3:** Run `sh player/tools/gw.sh :app:testReleaseUnitTest`. Expected: FAIL (Preset, LogTrim, header values).
- [ ] **Step 4:** Implement `Preset`, `LogTrim`, `App`, header values.
- [ ] **Step 5:** Run tests (all copied + new). Expected: PASS. Build release; `check-apk.sh` OK; manifest dump (`aapt2 dump permissions`) lists `android.permission.GET_TASKS`.
- [ ] **Step 6:** Commit `player: project, ported core, presets, crash and diagnostics log`.

### Task 2: Plex data for milestone 1 (pure Java)

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/plex/Item.java`, `Hubs.java`, `Resume.java`, `Timeline.java`, `Images.java`
- Test: `HubsTest.java`, `ResumeTest.java`, `TimelineTest.java`, `ImagesTest.java`

**Interfaces:**
- Produces:
  - `Item` fields: `String ratingKey, type ("movie"|"episode"), title, showTitle (grandparentTitle or null), String thumb (episode: grandparentThumb, else thumb), long viewOffsetMs, long durationMs, int season (parentIndex, -1), int episode (index, -1)`; `String displayTitle()` = movie: title; episode: `"<show> S<season>E<episode> - <title>"` (e.g. `"Star Trek: Strange New Worlds S3E10 - Off-Hour"`).
  - `static List<Item> Hubs.continueWatching(JSONObject mediaContainer)`: all `Hub[].Metadata[]` items, de-duplicated by ratingKey keeping the copy with the larger viewOffset, in first-seen order.
  - `static long Resume.startMs(long viewOffsetMs, long durationMs)`: 0 if viewOffset <= 0, or durationMs <= 0, or viewOffset > durationMs - 60_000; else viewOffset.
  - `static Map<String,String> Timeline.params(String ratingKey, String state, long timeMs, long durationMs)`; `static boolean Timeline.terminated(JSONObject responseBody)` true when `MediaContainer.terminationCode` is present.
  - `static String Images.poster(String base, String path, int w, int h, String token)` = `<base>/photo/:/transcode?width=<w>&height=<h>&minSize=1&upscale=0&url=<urlencoded path>&X-Plex-Token=<token>`.

- [ ] **Step 1: Write the failing tests**

```java
// HubsTest: two hubs; ratingKey "5" appears in both (viewOffset 0 and 120000), "7" once
List<Item> l = Hubs.continueWatching(mc);
assertEquals(2, l.size()); assertEquals("5", l.get(0).ratingKey); assertEquals(120000, l.get(0).viewOffsetMs);
assertEquals("Star Trek: Strange New Worlds S3E10 - Off-Hour", episode.displayTitle());
assertEquals("/library/metadata/9/thumb/1", episode.thumb); // grandparentThumb for episodes
// ResumeTest
assertEquals(0, Resume.startMs(0, 3_000_000)); assertEquals(600_000, Resume.startMs(600_000, 3_000_000));
assertEquals(0, Resume.startMs(2_950_000, 3_000_000)); assertEquals(0, Resume.startMs(600_000, 0));
// TimelineTest
Map<String,String> p = Timeline.params("123", "playing", 61_000, 3_000_000);
assertEquals("/library/metadata/123", p.get("key")); assertEquals("61000", p.get("time")); assertEquals("playing", p.get("state"));
assertTrue(Timeline.terminated(new JSONObject("{\"MediaContainer\":{\"terminationCode\":2,\"terminationText\":\"x\"}}")));
assertFalse(Timeline.terminated(new JSONObject("{\"MediaContainer\":{\"size\":0}}")));
// ImagesTest
assertEquals("https://s:32400/photo/:/transcode?width=240&height=360&minSize=1&upscale=0&url=%2Flibrary%2Fmetadata%2F9%2Fthumb%2F1&X-Plex-Token=t",
    Images.poster("https://s:32400", "/library/metadata/9/thumb/1", 240, 360, "t"));
```

- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement. **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit `player: continue watching, resume, timeline, poster URLs`.

### Task 3: Player logic (pure Java): fit, retry, audio stages, reporter cadence

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/play/Fit.java`, `RetryPolicy.java`, `AudioStages.java`, `ReportClock.java`
- Test: `FitTest.java`, `RetryPolicyTest.java`, `AudioStagesTest.java`, `ReportClockTest.java`

**Interfaces:**
- Produces:
  - `static int[] Fit.box(int srcW, int srcH, float pixelRatio, int dstW, int dstH)` -> `{x, y, w, h}` largest rectangle with the source's display aspect, centred.
  - `RetryPolicy` with `Decision onError(int httpStatusOrMinus1, long nowMs)` returning `RETRY` (after 3 s), `GIVE_UP_TERMINAL` (any 4xx), or `GIVE_UP_EXHAUSTED` (more than 10 retries within 5 minutes); `void onPlaying()` resets the count.
  - `AudioStages` with `void enabled()`, `decoder(String name)`, `format(String sampleMime, int rate, int channels)`, `track()`, `advancing()`, `error(String kind, String msg)`, `void musicActive(boolean)`, and `String summary()` = stages reached joined by `>`, then ` | stopped before: <first missing stage>` or ` | all stages reached`, then any errors.
  - `ReportClock` with `boolean due(long nowMs)` true at most every 10 000 ms while playing.

- [ ] **Step 1: Write the failing tests**

```java
// FitTest (screen 1920x720 = 2.667:1, wider than every source, so height-limited and pillarboxed):
// 2.397:1 movie 1280x534 -> h=720, w=round(720*1280/534)=1726, x=(1920-1726)/2=97
assertArrayEquals(new int[] {97, 0, 1726, 720}, Fit.box(1280, 534, 1f, 1920, 720));
// 16:9 1280x720 -> h=720, w=1280, x=320
assertArrayEquals(new int[] {320, 0, 1280, 720}, Fit.box(1280, 720, 1f, 1920, 720));
// anamorphic 720x480 with pixelRatio 1.1852 (display 16:9) -> w=round(720*720*1.1852/480)=1280
assertArrayEquals(new int[] {320, 0, 1280, 720}, Fit.box(720, 480, 1.1852f, 1920, 720));
// RetryPolicyTest
RetryPolicy p = new RetryPolicy();
assertEquals(RetryPolicy.Decision.RETRY, p.onError(-1, 0));
assertEquals(RetryPolicy.Decision.GIVE_UP_TERMINAL, p.onError(400, 1000));
// 11 IO errors within 5 min -> 11th GIVE_UP_EXHAUSTED; after onPlaying() the count restarts
// AudioStagesTest
AudioStages a = new AudioStages(); a.enabled(); a.decoder("OMX.google.aac.decoder"); a.format("audio/mp4a-latm", 48000, 2);
assertEquals("enabled>decoder(OMX.google.aac.decoder)>format(audio/mp4a-latm 48000Hz 2ch) | stopped before: track", a.summary());
// ReportClockTest: due(0)=true, due(5000)=false, due(10000)=true
```

- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement. **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit `player: letterbox fit, retry policy, audio stage log, report cadence`.

### Task 4: Settings store, sign-in and server screens

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/Settings.java`, `ui/SignInActivity.java`, `ui/NoInternetView.java`, `ui/Style.java`
- Modify: `AndroidManifest.xml`

**Interfaces:**
- Consumes: Task 1 `Pin`, `Connections`, `Http`, `PlexHeaders`, `App.log`.
- Produces: `Settings` over SharedPreferences "player": `clientId()` (UUID made once), `token()/setToken`, `serverBase()/serverToken()/serverName()/setServer(...)`, `tlsMode()/setTlsMode`, `quality()/setQuality(Preset)` default `P720_HIGH`, `clear()` (sign out keeps clientId). `SignInActivity`: shows "Go to plex.tv/link on your phone and enter <CODE>" (code in 72 sp), polls as in the probe (local-clock expiry, 4xx = new code, IOException = keep polling, 30 min give-up); then picks the server as the probe's 8a did (owned servers, rank, `/identity`, system TLS then bundled TLS 1.2 fallback), stores it, opens Home. `Style` holds the colours and the 96 px minimum.

- [ ] **Step 1:** Implement `Settings` and the sign-in flow (no PC test: Android screens; logic already tested in Tasks 1-2). Every network failure shows `NoInternetView` with the NEMESIS sentence and a Retry button, and logs `Errors.describe`.
- [ ] **Step 2:** Build, unit tests PASS, `check-apk.sh` OK.
- [ ] **Step 3:** Commit `player: settings, sign-in and server pick`.

### Task 5: Home screen: Continue Watching

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/ui/HomeActivity.java`, `ui/PosterCache.java`
- Modify: `AndroidManifest.xml` (HomeActivity is the launcher activity; it opens SignInActivity when `Settings.token()` is null)

**Interfaces:**
- Consumes: Task 2 `Hubs`, `Item`, `Images`; Task 4 `Settings`.
- Produces: Home lists Continue Watching as a horizontal row of posters (240x360) with `displayTitle()` and a progress bar (`viewOffset/duration`); tap opens `PlayerActivity` with extras `ratingKey`, `title`, `startMs` (from `Resume.startMs`), `durationMs`. A small top bar: server name, current default quality (tap cycles the four presets and saves), "Sign out". `PosterCache` = `LruCache<String,Bitmap>` sized 16 MB, cleared in `onStop`. Refreshes the list in `onResume`.

- [ ] **Step 1:** Implement (Android screen; tested parts are Task 2's).
- [ ] **Step 2:** Build, tests PASS, `check-apk.sh` OK.
- [ ] **Step 3:** Commit `player: home screen with continue watching`.

### Task 6: Player screen

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/ui/PlayerActivity.java`, `ui/PlayerOverlay.java`
- Modify: `AndroidManifest.xml` (landscape, fullscreen)

**Interfaces:**
- Consumes: Task 1 `Transcode`, `Preset`, `SafeCodecSelector`, `App.log`; Task 2 `Timeline`, `Resume`; Task 3 `Fit`, `RetryPolicy`, `AudioStages`, `ReportClock`; Task 4 `Settings`.
- Produces: playback as below; logs one `player` line per event and, 20 s after the first frame and at stop, `audio <AudioStages.summary()>`.

- [ ] **Step 1:** Player build: `ExoPlayer.Builder(ctx, new DefaultRenderersFactory(ctx).setMediaCodecSelector(new SafeCodecSelector()))`, `DefaultLoadControl` buffers 15 s / 30 s / 2.5 s / 5 s, `setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), /* handleAudioFocus= */ true)`, HLS source from `Transcode.url(..., START, ratingKey, Settings.quality(), session, startMs, headers with serverToken)`; `X-Plex-Session-Identifier` = session.
- [ ] **Step 2:** Picture in a `SurfaceView` placed by `Fit.box` on every `onVideoSizeChanged` (Review Focus 5).
- [ ] **Step 3:** Audio measurement: an `AnalyticsListener` feeds `AudioStages` from `onAudioEnabled`, `onAudioDecoderInitialized`, `onAudioInputFormatChanged`, `onAudioTrackInitialized`, `onAudioPositionAdvancing`, `onAudioSinkError`, `onAudioCodecError`, `onAudioUnderrun`; 20 s after the first frame record `AudioManager.isMusicActive()` and log the summary. Also log the audio focus request result from `player.getAudioAttributes()` and the audio session id.
- [ ] **Step 3b:** Requested vs delivered (car run 3: the 720p/4000 request was delivered as 719x300 at 2.27 Mb/s; cause unknown): before playing, call `Transcode.DECISION` with the same parameters and log `generalDecisionText` and the video stream's decision/width/height/bitrate; on `onVideoInputFormatChanged` and `onAudioInputFormatChanged` log width x height, bitrate, sampleMimeType, codecs; log `requested=<preset label> delivered=<w>x<h> <kbps>`.
- [ ] **Step 4:** Overlay (tap to show, hides after 5 s): play/pause, -10 s, +30 s, seek bar with time, quality button (cycles presets; restarts the stream from the current position with a new session), Back. "Reconnecting..." banner while `RetryPolicy` says RETRY; a plain message on GIVE_UP (Review Focus 1-2).
- [ ] **Step 5:** Reporting: `POST /:/timeline` state `playing` when `ReportClock.due`, `paused` on pause, `stopped` on exit; if `Timeline.terminated`, stop playback and show "The server ended this stream." On exit also `GET /video/:/transcode/universal/stop?session=`.
- [ ] **Step 6:** `onPause` (car's driving restriction, Back, another screen): report `stopped`, release the player, finish (GET_TASKS makes finish safe).
- [ ] **Step 7:** Build, tests PASS, `check-apk.sh` OK. Commit `player: player screen with fit, retry, reporting and audio stage log`.

### Task 7: Mod package, export service, stick, README

**Files:**
- Create: `player/mod/plex-player/mod.json`, `player/mod/plex-player/svc/export.sh` (copy of the probe's with `SRC=/data/data/dev.amc2002.plexplayer/files` and glob `player-log*.txt`), icons via `player/tools/make_icons.py` (copy of the probe's glyph), `player/tools/build.sh`, `player/tools/test-mod.sh`, `player/tools/make_zip.py` (copies adapted from `probe/tools/`).

**Interfaces:**
- Produces: stick folder `player/dist/hmgapi-plex-player-0.9.0/` with `HMGAPI/updates/plex-player-0.9.0.zip`, an empty `PlexPlayer/` folder (`.keep`), `README.txt`; copied to `<local path>`.

- [ ] **Step 1:** `mod.json`: `apps` (`app/PlexPlayer.apk`, `dev.amc2002.plexplayer`), `services` (`export`, `svc/export.sh`, user root, start android, restart true), `wifi` home true, `not_while_driving` [package], `usb` ["PlexPlayer"], `provides.launcher` (title "Plex Player", class `.ui.HomeActivity`, four icons).
- [ ] **Step 2:** `check-scripts.sh` on the mod: ok. `test-mod.sh` (plan/apply/published as on; remove skipped on Windows): PASS.
- [ ] **Step 3:** `build.sh <sdk> <key>`: APK build + check, JSON + icon check (also asserts GET_TASKS is in the APK's permissions), sign, pack, verify UUID, engine usb-scan "new", README. README: install (copy HMGAPI and PlexPlayer folders), NEMESIS Wi-Fi to the hotspot, car in P, sign in at plex.tv/link, pick from Continue Watching, quality on the player, what to bring back (`PlexPlayer/player-log.txt`), and that the probe can be uninstalled (HMG-API app > Mods > Plex Probe (test) > Uninstall).
- [ ] **Step 4:** Commit `player: HMG-API mod package and stick`.
