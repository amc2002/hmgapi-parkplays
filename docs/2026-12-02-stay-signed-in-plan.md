# EV6 Plex Player 0.11.0: Stay signed in, Exit, real Sign out — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Plex Player 0.11.0: an HMG-API setting "Stay signed in" (off by default), an Exit button, and a Sign out that cancels the token on plex.tv.

**Architecture:** A pure `Session` class decides where the sign-in lives (memory only, or memory + SharedPreferences) and sits behind the existing `Settings` getters, so no screen changes how it reads tokens. `StayPref` reads the mod's setting through `hmgapi-client.jar` (already a dependency). `net/SignOut` calls plex.tv and turns the two HTTP statuses into one log line. `HomeActivity` wires them up: applies the setting before its token check, adds Exit, and routes Sign out through `SignOut`.

**Tech Stack:** unchanged (Java 8, AGP 8.7.3, minSdk/targetSdk 19, Media3 1.4.1, JUnit 4 + org.json); `hmgapi.client.HmgApi` from the HMG-API 1.1.0 SDK.

**Spec:** `docs/2026-12-02-stay-signed-in-design.md` (approved 2026-12-02).

## Global Constraints

- Setting key `stay_signed_in`, type `toggle`, default `false`, title "Stay signed in"; description exactly as the spec's quote.
- Off (or unreadable, or missing): tokens are never written to storage. HMG-API not reachable = off, logged.
- Sign out: `DELETE https://plex.tv/api/v2/users/signout`, then `GET https://plex.tv/api/v2/user`, both with the account token; 401 on the check = cancelled; log both statuses; then forget locally; no network = forget locally and log a line starting "not cancelled on plex.tv (offline" (Task 3 adds the error after a colon).
- Exit closes the app; with the setting off it does the full Sign out first.
- Version 0.11.0 (versionCode 8).
- Tokens never appear in the log (every line goes through `Redact`; do not log a token or a URL carrying one).
- Do not stage `README.md`, `docs/maintaining.md` or `docs/research.md`: they hold the uncommitted round-2 docs waiting on the license answer. Stage every commit's files by name.
- `hmgapid setting-get` returns only values that were saved, `{}` before the first save (Qi pad car finding, 2026-12-02): the app applies the default itself. A saved toggle may arrive as JSON `true` or as the string `"true"`: accept both.
- Network calls never on the UI thread.

## Review Focus

1. Android restores Library/Show/Player after the system killed the process, with the setting off: tokens are gone and the screen must not crash or loop; it should end at sign-in (`PlayerActivity`/`LibraryActivity` with `s.token() == null`).
2. HMG-API slow or hung at app start: Home must not freeze; the read has a 3000 ms timeout and runs off the UI thread.
3. Exit or Sign out tapped twice, or while the sign-out request is running: one sign-out, no crash after `finish()`.
4. Switching on -> off while a saved sign-in exists: the next start keeps working without a code, and storage no longer holds the tokens (Task 1 test `switchingOffMovesSavedSignInIntoMemoryAndDeletesItFromDisk`).
5. plex.tv answers the sign-out with a 4xx/5xx or the check with 200: logged as NOT cancelled, the local sign-in is still forgotten (Task 3 test `checkStill200IsNotCancelled`, `localSignInForgottenEvenWhenPlexFails`).

---

### Task 1: `Session`: where the sign-in lives

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/Session.java`
- Modify: `player/app/src/main/java/dev/amc2002/plexplayer/Settings.java` (token/server getters, setters, `clear()`)
- Test: `player/app/src/test/java/dev/amc2002/plexplayer/SessionTest.java`

**Interfaces:**
- Produces:
  - `final class Session` with `interface Store { String get(String k); void put(String k, String v); void remove(String k); }`, `enum Mode { UNKNOWN, KEEP, MEMORY }`, `static final String[] KEYS = {"token", "serverBase", "serverToken", "serverName", "serverKind"}`.
  - `Session(Store disk)`; `synchronized String get(String key)`; `synchronized void put(String key, String value)`; `synchronized void clear()`; `synchronized String apply(boolean stay)` (returns "" or a short note for the log: "saved sign-in moved to memory" / "sign-in saved"); `synchronized Mode mode()`.
  - `Settings`: `public String applyStay(boolean stay)`, `public boolean staysSignedIn()` (mode == KEEP). `token()`, `setToken`, `serverBase()`, `serverToken()`, `serverName()`, `serverKind()`, `setServer(...)` keep their signatures and go through one process-wide `Session` (created once, `synchronized`, over a `Store` on the existing "player" SharedPreferences). `clear()` = `session.clear()` plus removing `tlsMode`, as today.
- Rules: `get` returns the memory value, else the disk value unless mode is MEMORY. `put` always writes memory, and disk only when mode is KEEP. `apply(true)` sets KEEP and writes every memory value to disk. `apply(false)` sets MEMORY, copies disk values into memory where memory has none, and removes all KEYS from disk. `clear()` removes KEYS from memory and disk.

- [ ] **Step 1: Write the failing tests** (fake `Store` over a `HashMap`):
  - `unknownModeReadsDiskAndWritesMemoryOnly`: disk has token "a"; `get("token")` == "a"; `put("token","b")`; `get` == "b"; disk still "a".
  - `memoryModeNeverWritesDisk`: `apply(false)`; `put("token","t")`; disk `get("token")` == null; `get("token")` == "t".
  - `keepModeWritesDisk`: `apply(true)`; `put("serverToken","s")`; disk has "s".
  - `switchingOffMovesSavedSignInIntoMemoryAndDeletesItFromDisk`: disk has all five KEYS; `apply(false)` returns "saved sign-in moved to memory"; every `get(k)` returns the old value; disk has none of KEYS.
  - `switchingOnSavesTheSignInFromMemory`: `apply(false)`; `put("token","t")`; `apply(true)` returns "sign-in saved"; disk has "t".
  - `memoryModeIgnoresStaleDiskValue`: `apply(false)`; then disk gets token "x" directly; `get("token")` == null.
  - `clearForgetsBothPlaces`: KEEP, put token; `clear()`; `get` null and disk null.
- [ ] **Step 2: Run** `sh tools/gw.sh :app:testReleaseUnitTest --tests dev.amc2002.plexplayer.SessionTest` (from `player/`). Expected: FAIL, `Session` does not exist.
- [ ] **Step 3: Implement `Session`** per the Rules above, then switch `Settings` to it.
- [ ] **Step 4: Run** the whole suite: `sh tools/gw.sh :app:testReleaseUnitTest`. Expected: PASS, previous 123+ tests plus 7.
- [ ] **Step 5: Commit** `Session.java`, `Settings.java`, `SessionTest.java`: "player: Session keeps the sign-in in memory unless Stay signed in".

### Task 2: `StayPref` and the mod setting

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/StayPref.java`
- Create: `player/mod/plex-player/settings.json`
- Test: `player/app/src/test/java/dev/amc2002/plexplayer/StayPrefTest.java`

**Interfaces:**
- Produces: `final class StayPref` with `static final String KEY = "stay_signed_in"`; `interface Source { org.json.JSONObject settings() throws Exception; }` (returns null when HMG-API is not there); `static boolean read(Source src, StringBuilder why)`: true only when the value is JSON `true` or the string `"true"`; `why` gets one of "on (HMG-API)", "off (HMG-API)", "off (not set)", "off (HMG-API not reachable)", "off (HMG-API error: <message>)". `static Source hmgapi()`: `HmgApi api = HmgApi.connect().timeout(3000)`; returns null if `!api.available() || api.mod() == null`, else `api.settings()`.
- `settings.json`: `{"version": 1, "settings": [{"key": "stay_signed_in", "type": "toggle", "default": false, "title": "Stay signed in", "apply": "live", "description": "<the spec's description, verbatim>"}]}` (same shape as the Qi pad mod's).

- [ ] **Step 1: Write the failing tests:** `trueWhenSavedTrue` (`{"stay_signed_in":true}` -> true, why "on (HMG-API)"); `trueWhenSavedAsString` (`"true"`); `falseWhenSavedFalse` (why "off (HMG-API)"); `falseWhenNothingSaved` (`{}` -> why "off (not set)"); `falseWhenHmgApiMissing` (source returns null -> "off (HMG-API not reachable)"); `falseWhenSourceThrows` (IOException("busy") -> why starts "off (HMG-API error"); `modSettingsFileMatchesSpec`: parse `../mod/plex-player/settings.json` (unit tests run in `player/app`), one setting, key `stay_signed_in`, type `toggle`, default `false`, description contains "slight security risk" and "never saved".
- [ ] **Step 2: Run** `sh tools/gw.sh :app:testReleaseUnitTest --tests dev.amc2002.plexplayer.StayPrefTest`. Expected: FAIL (class and file missing).
- [ ] **Step 3: Implement** `StayPref` and write `settings.json`.
- [ ] **Step 4: Run** the whole suite. Expected: PASS.
- [ ] **Step 5: Commit** the three files: "player: Stay signed in setting (off by default), read through HMG-API".

### Task 3: `SignOut`: cancel the token on plex.tv

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/net/SignOut.java`
- Test: `player/app/src/test/java/dev/amc2002/plexplayer/net/SignOutTest.java`

**Interfaces:**
- Consumes: `Settings` (Task 1), `SignIn.PLEX` (`"https://plex.tv/api/v2"`, package-private, same package), `PlexHeaders.build(clientId, token)`, `Http.request(method, url, headers, mode)`, `Errors.describe(Exception)`.
- Produces:
  - `static String verdict(Integer signoutCode, Integer checkCode, Exception error)`: error -> "not cancelled on plex.tv (offline: " + Errors.describe(error) + ")"; checkCode == 401 -> "cancelled on plex.tv (signout HTTP <s>, check HTTP 401)"; otherwise "NOT cancelled on plex.tv (signout HTTP <s>, check HTTP <c>)".
  - `interface Calls { int delete(String url) throws Exception; int get(String url) throws Exception; }` and `static String run(String token, Calls calls, Runnable forgetLocally)`: token null -> forget, return "no sign-in to cancel"; else DELETE `PLEX + "/users/signout"`, GET `PLEX + "/user"`, verdict; `forgetLocally` runs in a `finally`, always.
  - `static String run(Settings s)`: builds `Calls` over `Http.request` with `PlexHeaders.build(s.clientId(), s.token())` and `s.tlsMode()`, forget = `s::clear`. Call it off the UI thread only.

- [ ] **Step 1: Write the failing tests:** `checkStill401IsCancelled`; `checkStill200IsNotCancelled` (starts "NOT cancelled"); `offlineSaysNotCancelled` (verdict with an `UnknownHostException`); `runCallsSignoutThenCheck` (fake Calls records "DELETE https://plex.tv/api/v2/users/signout" then "GET https://plex.tv/api/v2/user"); `localSignInForgottenEvenWhenPlexFails` (delete throws IOException -> forget ran, result starts "not cancelled"); `noTokenJustForgets` (no calls made, forget ran).
- [ ] **Step 2: Run** `sh tools/gw.sh :app:testReleaseUnitTest --tests dev.amc2002.plexplayer.net.SignOutTest`. Expected: FAIL.
- [ ] **Step 3: Implement** `SignOut`.
- [ ] **Step 4: Run** the whole suite. Expected: PASS.
- [ ] **Step 5: Commit** both files: "player: Sign out cancels the token on plex.tv and logs whether it worked".

### Task 4: Home: apply the setting, Exit, Sign out

**Files:**
- Modify: `player/app/src/main/java/dev/amc2002/plexplayer/ui/HomeActivity.java` (onCreate token check ~line 51, top bar ~92-101, `goSignIn` ~146)
- Modify, only if Review Focus 1 needs it: `LibraryActivity`, `ShowActivity`, `PlayerActivity` (a null `s.token()` at create -> log and open `HomeActivity` cleared to top, then `finish()`).

**Interfaces:**
- Consumes: `Settings.applyStay`, `Settings.staysSignedIn`, `StayPref.read(StayPref.hmgapi(), why)`, `SignOut.run(Settings)`.

- [ ] **Step 1:** onCreate: before the existing `token() == null` check, read the setting on a background thread, `s.applyStay(stay)`, log `[signin] stay signed in: <why>[, <note>]`, then continue the existing start on the UI thread (skip if the activity is finishing).
- [ ] **Step 2:** Top bar: an **Exit** button before Sign out. Setting on: log `[home] exit (stays signed in)`, `finishAffinity()`. Setting off: disable both buttons, `SignOut.run(s)` on a thread, log `[home] exit: <verdict>`, then `finishAffinity()` on the UI thread.
- [ ] **Step 3:** Sign out: disable both buttons, log `[home] sign out`, `SignOut.run(s)` on a thread, log `[signout] <verdict>`, then open `SignInActivity` and `finish()`. `goSignIn` (plex.tv refused the saved token) keeps its local `s.clear()`.
- [ ] **Step 4:** Review Focus 1: open the other screens' `onCreate` and add the null-token guard where a null token would crash or loop.
- [ ] **Step 5: Verify:** `sh tools/gw.sh :app:testReleaseUnitTest` PASS, then `sh tools/build.sh` builds the APK and `sh tools/check-apk.sh` passes.
- [ ] **Step 6: Commit** the changed screens: "player: Exit button; Home applies Stay signed in; Sign out goes through plex.tv".

### Task 5: Version 0.11.0, docs, stick

**Files:**
- Modify: `player/app/src/test/java/dev/amc2002/plexplayer/plex/PlexHeadersTest.java` (expects "0.11.0"), `player/app/build.gradle` (versionName "0.11.0", versionCode 8), `player/app/src/main/java/dev/amc2002/plexplayer/BuildInfo.java`, `player/mod/plex-player/mod.json` ("version": "0.11.0"), `CHANGELOG.md`, `player/tools/build.sh` (stick README text), `docs/car-tests.md` (row 11 pending).

- [ ] **Step 1:** PlexHeadersTest expects "0.11.0"; run the suite: FAIL on that test only.
- [ ] **Step 2:** Bump build.gradle, BuildInfo, mod.json; run: PASS.
- [ ] **Step 3:** CHANGELOG `## 0.11.0`: the three features, the plex.tv finding (Sign out used to leave the device authorized), the default (off). Stick README: "EXIT closes the app. SIGN OUT forgets the sign-in here and cancels it at plex.tv. STAY SIGNED IN (HMG-API app > Mods > Plex Player): off = a new code after Exit; on = no code, a slight security risk." Car-tests row 11: pending, the spec's five car steps.
- [ ] **Step 4: Verify:** `sh tools/gw.sh :app:testReleaseUnitTest`, `sh tools/build.sh`, `sh tools/check-apk.sh`, `HMGAPI_SDK=<sdk> sh tools/test-mod.sh` (the engine plans and applies the mod with its new `settings.json`). All pass.
- [ ] **Step 5: Commit** those files: "player 0.11.0: Stay signed in, Exit, Sign out cancels at plex.tv".

### Task 6: Sign-in screen (added 2026-12-03, spec section "Sign-in screen")

**Files:**
- Create: `player/app/src/main/java/dev/amc2002/plexplayer/ui/SignInText.java`, `player/app/src/main/assets/signin-icon.png` (copy of `player/mod/plex-player/icon_night.png`)
- Modify: `player/app/src/main/java/dev/amc2002/plexplayer/ui/SignInActivity.java` (layout only; the sign-in flow is unchanged)
- Test: `player/app/src/test/java/dev/amc2002/plexplayer/ui/SignInTextTest.java`

**Interfaces:**
- Consumes: `Settings.staysSignedIn()` (Task 1).
- Produces: `SignInText.tiles(String code) -> List<String>` (upper case, one character per tile, spaces and dashes dropped, null -> empty); `SignInText.stayLine(boolean stays) -> String` (on: "Stay signed in: on. You won't need a code next time."; off: "Stay signed in: off. To keep the sign-in, turn it on in HMG-API > Mods > Plex Player.").

- [ ] **Step 1:** `SignInTextTest`: `tilesSplitTheCode` ("k7q2" -> K,7,Q,2), `tilesDropSpacesAndDashes` (" ab-cd " -> A,B,C,D), `tilesOfNothingIsEmpty` (null and ""), `stayLineOn`, `stayLineOff` (exact strings above). Run: FAIL (class missing).
- [ ] **Step 2:** Implement `SignInText`; run the suite: PASS.
- [ ] **Step 3:** Rebuild `SignInActivity`'s layout per the spec section (Views in code, as the other screens; tiles are TextViews on a rounded `GradientDrawable`); `showCode(String)` replaces the tiles when a new code arrives; `showStatus(String)` for "Connecting to Plex..." / "Finding your Plex server...".
- [ ] **Step 4: Verify:** suite, `build.sh`, `check-apk.sh` pass. Commit: "player 0.11.0: a clearer sign-in screen".
