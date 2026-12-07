# ParkPlays for Plex

Plays your Plex library on Gen5W head units while parked: an [HMG-API](https://github.com/Open-HMG/HMG-API) mod,
tested on a 2023 US Kia EV6. Works with Plex; not affiliated with Plex, Inc.

**The goal: the highest-performing, most lightweight Plex client a Gen5W head unit can run, written from the ground
up for it.** It is not a fork, port or patched copy of any other app: no code from Plex's own Android app, from
[safe-plex](https://github.com/geekd4d-labs/safe-plex) or from [Plezy](https://github.com/edde746/plezy) (both were
read for what they document about Plex's API and this head unit, and are credited below). It talks to Plex through
Plex's public web APIs and plays video with Google's Media3.

This is an early release for people who already run HMG-API and NEMESIS on their head unit, or are ready to. Read
the next section before installing.

## Before you install

- **Head unit:** needs [HMG-API](https://github.com/Open-HMG/HMG-API) 1.1.0 or newer, and
  [NEMESIS](https://github.com/xwtk/hmg_nemesis) for the Wi-Fi. Tested only on a 2023 US Kia EV6 with head unit
  software CVEV.USA.0000.V015.012.260507. Kia's newer software 260903 has no HMG-API map yet
  ([HMG-API #448](https://github.com/Open-HMG/HMG-API/issues/448)).
- **Parked only:** the car closes the app when it leaves P; your place is saved to Plex.
- **Internet comes from your phone's hotspot, with the phone's own Wi-Fi off.** With both on, the phone passes its
  Wi-Fi connection on to the car and video can freeze ([car runs 7-8](docs/car-tests.md)). The head unit joins the
  hotspot through **NEMESIS Manager > WiFi**. HMG-API's own Home Wi-Fi (Connect now) showed as up but connections were
  refused on the test car (car run 1); HMG-API's fixes are merged for its 2.0 release, not yet released (as of
  2026-12-06).
- **Joining Wi-Fi keeps wireless Android Auto off until the head unit restarts.** ParkPlays' Exit offers to bring it
  back: through [Bounce Connection](https://github.com/lemoyneiv/hmgapi-bounce) if it is installed (a few seconds, no
  restart), otherwise by opening HMG-API, where Restart unit is.
- **Plex:** your server needs remote access, and Plex requires a Plex Pass or Remote Watch Pass for remote playback
  (since 2025-04-29). ParkPlays plays every title as a 720p or 480p H.264 conversion made by your server, so the server
  must be able to transcode.
- **Data:** 720p high is about 4 Mb/s, roughly 1.8 GB an hour on your phone's plan; 480p standard about 0.7 GB.
- **Dolby Vision profile 5 files** (no HDR10/SDR base layer) can't be converted by the Plex server; the app shows the
  server's reason.
- **The car's media screen** may open over the app once, at the first sign-in after installing (car runs 12-13:
  only then).
- **Sound and picture** may be slightly out of step on this head unit: the player's **Sync** button shifts them
  (car runs 10-12 settled at -50 to -150 ms).
- **No subtitles or audio-track choice yet** (both are on the [roadmap](#roadmap)).
- **Stay signed in** (off at first) keeps your sign-in on the head unit; anything with root access there could read it.
- **The diagnostics log** (`ParkPlays/player-log.txt` on the USB stick) hides your Plex sign-in and your server's
  address, but lists what you played.

## Screenshots

Photos of the head unit's screen (1920x720), taken in the car.

**Sign-in:** the code to enter at plex.tv/link on your phone (this one has long expired), and Exit.

![Sign-in screen with the link code](docs/images/ParkPlays-signin.jpg)

**Home:** Continue Watching, one button per library, the default quality, Exit and Sign out.

![Home screen with Continue Watching](docs/images/ParkPlays-home.jpg)

**A library:** the poster grid, 60 titles at a time.

![A music films library](docs/images/ParkPlays-library.jpg)

**Exit on Wi-Fi:** the offer to bring wireless Android Auto back, here through Bounce Connection.

![Exit question offering to reconnect wireless Android Auto](docs/images/ParkPlays-exit.jpg)

## Install

1. Download `parkplays-<version>.zip` from the [latest release](https://github.com/amc2002/hmgapi-parkplays/releases/latest).
   Do not unzip it.
2. On a USB stick (FAT32 or exFAT), put it at `HMGAPI/updates/parkplays-<version>.zip`, and make an empty folder
   `ParkPlays` at the top level (it receives the diagnostics log).
3. Car on, in P. Plug in the stick, open the HMG-API app, check for USB updates and install "ParkPlays". Confirm the
   author key if asked: the release notes give its Mod UUID.
4. A "ParkPlays" tile appears in the all-apps menu.

To remove it: HMG-API app > Mods > ParkPlays > Uninstall.

## Using it

- Open ParkPlays. The first time (and after Sign out) it shows a code: enter it at plex.tv/link on your phone. It
  finds your server and shows Continue Watching and your libraries.
- Tap a title to play. Tap the picture for the controls: Pause/Play, -10 s, +30 s, the seek bar, Quality, **Sync**,
  Back. Seeks and quality changes restart the stream at that point (a few seconds of loading).
- **Quality** (720p high 4 Mb/s, 720p standard 2.5, 480p high 2.5, 480p standard 1.5) steps down by itself once when
  the connection can't keep up: a wait of 8 s after the picture appeared (5 s after a first drop), 15 s for a start
  or seek, 3 pieces of video in a row that load slower than they play, or 3 stalls within 2 minutes. It never steps
  back up by itself.
- **Exit** (top bar, and on the sign-in code screen) closes the app; on Wi-Fi it offers to bring wireless Android
  Auto back. **Sign out** forgets the sign-in on the head unit and cancels it at plex.tv. **Stay signed in**
  (HMG-API app > Mods > ParkPlays) keeps it across Exit and restarts.
- Leaving the app keeps the radio silent until something else plays.

## Roadmap

Planned, in no particular order and with no dates yet:

- **Subtitles:** choose a subtitle track while playing.
- **Audio track selection:** choose another language or commentary track while playing.
- **Watched / unwatched:** mark a movie or episode as watched or unwatched from the app.
- **Remove from Continue Watching:** take a title off the home screen's Continue Watching row.

Suggestions are welcome as [issues](https://github.com/amc2002/hmgapi-parkplays/issues).

## Reporting problems

Open an [issue](https://github.com/amc2002/hmgapi-parkplays/issues) and attach `ParkPlays/player-log.txt` from the
USB stick (leave the stick in for about 10 seconds after closing the app: a service copies the log every 10 s). Say
your car, head unit software, HMG-API and NEMESIS versions.

## What has been tested

ParkPlays has been through 15 car runs (2026-11-30 to 2026-12-06) on one 2023 US Kia EV6: sign-in, browsing,
playback at every quality, seeking, resume points, Exit with Bounce Connection, and Stay signed in. The automatic
quality drop has fired on the car once (car run 12, on a 1.2-1.4 Mb/s link; the crash after it was fixed in 0.11.2);
no run since has had a link slow enough to trigger it. Every run, with what worked and what didn't, is in
[docs/car-tests.md](docs/car-tests.md); every version is in [CHANGELOG.md](CHANGELOG.md).

## How it handles this head unit

- **Decoders:** Media3's stock decoder lookup fails here (some decoders throw on a capabilities query), so the app
  uses `SafeCodecSelector`, which skips those. H.264 plays on the hardware decoder `OMX.TCC.avcdec`.
- **Transcoding:** everything goes through Plex's transcoder as 720p or 480p H.264 + AAC over HLS.
- **GET_TASKS:** this head unit's ActivityManager requires it for `Activity.finish()`; without it every screen close
  crashed.
- **Audio focus:** held from app start and kept after leaving, so the head unit doesn't switch back to the radio.
- **Errors:** network and 5xx errors are retried for 3 minutes; decoder and parser errors stop at once.
- **Sync:** the audio clock can be shifted -300 to +300 ms; taps go negative first (the head unit plays audio slightly
  ahead of the picture).
- **Diagnostics:** `player-log.txt` records each stream's request and delivered format, decoder choice, audio stages,
  waits, per-segment download speed, sync value and errors. Plex tokens and server addresses are masked.

## Build from source

Requirements: JDK 17, the Android SDK (build-tools 36.0.0), Python 3, the HMG-API mod SDK 1.1.0 (unpacked), an
HMG-API author key, and an app signing key for release builds. Machine paths go in `player/tools/local.env` (copy
`local.env.example`; not committed); the app key comes from `PARKPLAYS_KEYSTORE` and `PARKPLAYS_KEYSTORE_PASSWORD`.
Pinned: Gradle 8.9, AGP 8.7.3, compileSdk 35, minSdk/targetSdk 19, AndroidX Media3 1.4.1 (the last line supporting
API 19). Details in [player/README.md](player/README.md) and [docs/maintaining.md](docs/maintaining.md).

    cd player
    sh tools/gw.sh testDebugUnitTest                      # unit tests on the PC
    sh tools/build.sh <HMG-API SDK> <author key>          # signed mod + stick folder in dist/
    sh tools/test-mod.sh                                  # HMG-API engine plan/apply off-car
    sh ../tools/privacy-check.sh                          # before any push

## Repository layout

| Path | What |
|---|---|
| `player/` | the app and its HMG-API mod (`mod/parkplays/`), build and check scripts (`tools/`) |
| `probe/` | phase 0 test mod (`plex-probe`) that measured the head unit before the app was built; retired |
| `docs/` | the design and the plans it was built from; [research.md](docs/research.md) (what was learned about the head unit, HMG-API and Plex); [car-tests.md](docs/car-tests.md) (every car run); [maintaining.md](docs/maintaining.md) (build, release, keys, troubleshooting, working rules, open items) |
| `tools/` | the privacy check run before publishing anything |
| `CHANGELOG.md` | every version |

## Rules this project follows

- Parked only: the app is closed by the car's own driving restriction when it leaves P.
- Nothing from the car or the Plex server is committed as files: no logs, reports, server addresses, hostnames,
  account names or tokens. Findings are written up in `docs/`; the app redacts Plex tokens in its own log.
- Every claim about the head unit, HMG-API or Plex names its source: a car log or report, a named project's code, or
  the owner's own observation ([research.md](docs/research.md)).
- A milestone starts with a written plan, logic is test-first, and a fresh review of the whole milestone comes before
  the car ([maintaining.md](docs/maintaining.md)).

## Credits

- [HMG-API](https://github.com/Open-HMG/HMG-API) (Open-HMG): the app is an HMG-API mod; its mod SDK signs and checks
  the package, and its daemon runs the log export service.
- [NEMESIS](https://github.com/xwtk/hmg_nemesis) by xwtk: its Wi-Fi page is how the head unit joins the phone hotspot.
- [AndroidX Media3](https://github.com/androidx/media) 1.4.1: the player.
- [Plezy](https://github.com/edde746/plezy) by edde746: consulted for Plex's transcode parameters and API calls. No
  code copied.
- [safe-plex](https://github.com/geekd4d-labs/safe-plex) by geekd4d-labs: its notes on this head unit (`GET_TASKS`,
  the radio returning when audio focus is given up) shaped two early fixes. No code or APK used.
- [Bounce Connection](https://github.com/lemoyneiv/hmgapi-bounce) by lemoyneiv: when it is installed, ParkPlays'
  Exit asks it to reset Wi-Fi, Bluetooth and wireless projection, which brings wireless Android Auto back after a
  NEMESIS Wi-Fi session in a few seconds without a restart (car run 13). ParkPlays only sends its public broadcast
  (`dev.lemoyne.bounce.ACTION_BOUNCE`); no code copied.
- The bundled CA certificates are Mozilla's root certificate data as extracted by curl
  (https://curl.se/docs/caextract.html).

## License

[GNU Affero General Public License v3.0](LICENSE) (AGPL-3.0). This is an unofficial project with no connection to
Plex, Inc., Kia, Hyundai or HKMC.
