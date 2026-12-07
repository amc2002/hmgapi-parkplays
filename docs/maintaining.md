# Maintaining this project

What it takes to build, check, release and carry on with ParkPlays (formerly ParkPlay and Plex Player). How it works and why: [the design](2026-11-30-plex-player-design.md);
what was learned about the head unit and Plex: [research.md](research.md); every car run: [car-tests.md](car-tests.md).

## What you need

- A Gen5W head unit (tested: a 2023 US Kia EV6 on software `CVEV.USA.0000.V015.012.260507`) with HMG-API (1.1.0 tested) and NEMESIS (for its
  Wi-Fi page). `mod.json` sets no head-unit software restriction, so HMG-API installs it on other Gen5W builds as
  well; only the tested one is known to work.
- A Plex Media Server with remote access, a Plex Pass, and a phone hotspot.
- To build:
  - JDK 17 (`PARKPLAYS_JDK`, else `JAVA_HOME` when that is a JDK 17).
  - The Android SDK with build-tools 36.0.0 (`check-apk.sh` uses its `aapt2` and `apksigner`; `ANDROID_HOME`).
  - These machine paths go in `player/tools/local.env` (copy `local.env.example`; it is gitignored, never committed);
    `tools/env.sh` reads it and names any missing setting.
  - Python 3 (zips, checks).
  - HMG-API's mod SDK 1.1.0: `hmgapi-mod-sdk-1.1.0.zip` from the HMG-API v1.1.0 release, unpacked. `HMGAPI_SDK` points at
    it (the app bundles its `lib/hmgapi-client.jar`; `build.sh` and `test-mod.sh` use `lib/hmgapi-engine.jar`).
  - The author key and the app key (next sections).

The scripts are POSIX sh and run under Git Bash or MSYS2 on Windows.

## The author key

HMG-API identifies a mod's author by the key its package is signed with. This mod is signed with the same author key
as the owner's other mods (Qi Pad Star Button, AA DPI): Mod UUID `e3264f78-8e52-846d-8ed6-28e59cd5f68a`. A head unit
takes an update only when it is signed with the key the installed version was signed with.

- The key is not in this repository and must never be. `build.sh` refuses a key inside the repository.
- A different key means a different UUID, and the installed mod has to be removed before the new one installs.

## The app key

From 0.14.0 the app inside the mod (APK) is signed with its own key, `parkplays-app.jks` (PKCS12, alias `parkplays`,
certificate `CN=ParkPlays`), kept outside the repository with the author key. Android installs an update over an app
only when both are signed with the same key, so every release must use it; losing it means every user uninstalls and
reinstalls. Keep a copy off the build PC.

- Release builds read it from `PARKPLAYS_KEYSTORE` (the file) and `PARKPLAYS_KEYSTORE_PASSWORD`, set in the shell of
  whoever builds. `app/build.gradle` and `build.sh` refuse a release build without them (no fall-back to the debug
  key), and `check-apk.sh` refuses an APK whose signer is not `CN=ParkPlays`.
- The password is never written to a file in this repository.

## Build and check

    cd player
    sh tools/gw.sh testDebugUnitTest                        # unit tests on the PC (205 at 0.14.0)
    sh tools/stick-readme-test.sh                           # the stick README's own checks
    sh tools/build.sh <sdk dir> <author key>                # signed mod + stick folder in dist/ (needs the app key)
    sh tools/test-mod.sh                                    # HMG-API's engine plans and applies the mod off the car
    sh ../tools/privacy-check.sh                            # before any push

`build.sh` checks the APK (including `GET_TASKS`), signs the mod, verifies the package against the key's UUID, has
HMG-API's engine read the stick as an installable mod, and writes `dist/parkplays-<version>/` with
`HMGAPI/updates/parkplays-<version>.zip`, an empty `ParkPlays/` folder and `README.txt` (written by
`tools/stick-readme.sh` for anyone installing; `--test-notes tools/test-notes.txt` adds a test round's checklist). `test-mod.sh` skips the engine's remove step on Windows (it fails there for every mod).

## Releasing a version

1. Change the version test first: `PlexHeadersTest` expects the new `X-Plex-Version`. Run the tests; it fails.
2. Set the version in `BuildInfo.VERSION`, `app/build.gradle` (`versionName`, and `versionCode` + 1) and
   `mod/parkplays/mod.json`. Run the tests; they pass.
3. Update `tools/stick-readme.sh` when the steps or gotchas change (and the README's "Before you install"), and
   `tools/test-notes.txt` for a test round.
4. Build and check as above, then `build.sh` with the author key.
5. Update `CHANGELOG.md`. Run `sh tools/privacy-check.sh`: it must print
   `privacy check: OK` (it blocks names, user-folder paths, private folder names, IP addresses, plex.direct hosts with
   a real server id, session links, tokens and key blocks; `sh tools/privacy-check-test.sh` checks the check itself).
   Commit and push. (In the private archive repo use `--files`: its old commits carry session links and are never
   published.)
6. Car check: copy `dist/parkplays-<version>/` to a USB stick (both folders to the top level). On the car: HMG-API
   app > Check USB updates > install. Record the run in `car-tests.md`.
7. Publish: a GitHub release `v<version>` with `parkplays-<version>.zip` (the same file the car check used), its
   SHA-256 and the Mod UUID; download the asset back and compare its SHA-256.

## Working rules

1. Test parked (P). The mod also declares the car's own driving restriction for the app.
2. A milestone starts with a plan in `docs/` (scope, tasks, tests, review focus); logic that can run on a PC is
   test-first (`player/app/src/test/`); a fresh review of the whole milestone before it goes to the car.
3. Every car run gets a row in `docs/car-tests.md`; a finding that changes the design gets a design section (8a, 8b...).
4. Nothing from the car or the server goes into the repository as files: no raw logs, reports, server addresses,
   hostnames, account names or tokens. The app redacts Plex tokens in its own log; findings are written up instead.
5. Claims about the head unit, Plex or HMG-API come from a log, a report, the code of a named project, or the owner's
   own observation, and the docs say which.

## If a video doesn't play

Read `ParkPlays/player-log.txt` from the stick (`ParkPlay/` 0.11.0-0.12.1, `PlexPlayer/` before 0.11.0) (how: car-tests.md, "Reading a run"). In order:

- `[decision]`: what Plex will send. "Neither direct play nor conversion is available" = the server can't convert it
  (Dolby Vision profile 5 so far).
- `first frame` then nothing, and no `[load]` lines: the connection. Check that the phone's own Wi-Fi is off and the
  head unit is on the hotspot through NEMESIS Wi-Fi. `[load]` lines give the speed (720p high needs about 4.3 Mb/s).
- `error ...`: Media3's error name and HTTP status; 4xx stops at once, network and 5xx retry for 3 minutes.
- For the server's side, download the server's logs (Plex's diagnostics download) and read
  `Plex Transcoder Statistics*.log` for the session (`stream session=<id>` in the player log).

## Open items

- The automatic quality drop has fired on the car only once (car run 12, before the 0.11.2 crash fix and the 0.12.0
  rules); runs 13-15 never had a slow enough link. A run on a deliberately slow link would settle it.
- Milestone 3, not planned yet (a plan is written in `docs/` before building starts). Roadmap (README): subtitles, audio
  track selection, mark watched / unwatched, remove from Continue Watching. Other candidates: flag Dolby Vision profile 5 titles before playing; from the 0.11.0 review: the Stay signed in read can take
  up to ~9 s (three HMG-API calls), a turned-off mod is logged as "not reachable", every sign-out failure is labelled
  "offline", a 401 during a load could open the sign-in screen twice; Home's background loading while signing out
  (car run 12: harmless errors in the log); after an Exit from the code screen the closed sign-in poll is logged as
  "FAIL IOException: sign-in closed" (expected, but reads as a failure).
- The head unit's media selection screen opening over the app at the first sign-in after an install (cause unknown).
- Switch to HMG-API's own Home Wi-Fi when its fixes ship (Open-HMG/HMG-API PRs #419, #420; 2.0 checklist #468).
- Head unit software 260903 needs an HMG-API map first (tracker #448).

## Upstream projects

- HMG-API: https://github.com/Open-HMG/HMG-API (`docs/mod-reference.md`: the `mod.json` reference; the mod SDK is a
  release asset)
- NEMESIS: https://github.com/xwtk/hmg_nemesis (the Wi-Fi page used to join the hotspot)
- AndroidX Media3 1.4.1 (the player): https://github.com/androidx/media
- Plezy: https://github.com/edde746/plezy (consulted for Plex's transcode parameters and API calls; no code copied)
- safe-plex: https://github.com/geekd4d-labs/safe-plex (its notes on this head unit: `GET_TASKS`, audio focus)
