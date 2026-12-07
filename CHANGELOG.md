# Changelog

ParkPlays, formerly Plex Player (`player/`, mod `parkplays`; `parkplay` 0.11.0-0.12.1, `plex-player` before 0.11.0). Car runs referenced here are in [docs/car-tests.md](docs/car-tests.md).

## 0.14.1 (first public release)
- **Exit question: the buttons really are taller now.** On the head unit the 0.12.1 minimum height did nothing and the
  two-row "Reconnect wireless / Android Auto" was clipped (car run 16, tester's photo): the buttons' own height is
  set, a fixed height on their bar gives way, and the log records the heights the dialog lays out.

## 0.14.0 (2026-12-06, car run 16; not published)
- **Server addresses are masked in the diagnostics log** (and in on-screen error text): plex.direct hosts become
  `<server>.plex.direct` and IP addresses `<ip>`, as Plex tokens already were, so a log can be attached to a public
  issue.
- **Signed with its own app key** (`CN=ParkPlays`) instead of the build machine's debug key, so anyone holding the key
  can build updates that install over it. Release builds refuse to run without the key. Installs fresh: uninstall
  0.13.0 or earlier first.
- **Public repository** `amc2002/hmgapi-parkplays`: README for early adopters with every gotcha first, AGPL-3.0
  LICENSE, new screenshots, and a privacy check (`tools/privacy-check.sh`) that blocks names, user-folder paths,
  private folder names, IP addresses, real plex.direct hosts, session links, tokens and key blocks.
- **Stick README for anyone installing** (`tools/stick-readme.sh`): gotchas first, where to report problems; a test
  round's checklist only with `--test-notes`. Its quality text now describes the 0.12.0 rules.
- **Build settings come from the environment** (`tools/local.env`, not committed) instead of paths on the build PC.

## 0.13.0 (2026-12-06)
- **Mod id `parkplays`** (was `parkplay`), stick folder `ParkPlays/` (was `ParkPlay/`), package file
  `parkplays-<version>.zip`, ahead of going public, so every name people see matches. It installs as a new mod: on a
  head unit with 0.12.1 or earlier, uninstall that first (both carry the same Android package,
  `dev.amc2002.parkplay`, which stays: it is never shown, and changing it would touch every source file). A new
  plex.tv/link code once.

## 0.12.1 (2026-12-06)
- **Exit question: taller buttons** (128 px, room for two rows), and "Reconnect wireless / Android Auto" on two rows:
  on one row it ran past the button's edges (car run 14, tester's photo).
- **Bounce request hardened:** sent to Bounce Connection's package with its action, not to its receiver's class name,
  so an update that renames the receiver still gets it; and "Reconnect" is offered only when a receiver in Bounce's
  package answers the action. If none does (Bounce renamed or dropped it), Exit offers the HMG-API restart instead of a
  button that does nothing, and the log says why.

## 0.12.0 (2026-12-05)
- **Renamed ParkPlays** (a joke on Park Place): tile, HMG-API mod list, sign-in and start screens, the name plex.tv
  shows, the app log. The mod id `parkplay` and the package stay, so it installs as an update.
- **Quality rules** (tester-approved numbers; design `docs/2026-12-05-parkplays-0.12.0.md`): 6 s buffered before
  playback starts (was 2.5 s); a long stall after the first frame drops quality at 8 s (was 10 s), then at 5 s once the
  title has had a long stall or a drop; a wait before the first frame now counts at 15 s (car run 13: a 30 s wait after
  a seek never dropped), but only once the stream has loaded something, so a dropout is not taken for a slow start;
  and 3 video segments in a row, after the first frame, that took longer to load than they play drop quality before a
  stall (`SpeedWatch`). A failed stream's wait and slow segments are forgotten before its retry, so one hotspot
  dropout no longer walks quality down (fresh review of 0.12.0).
- Step-downs asked for from inside Media3's callbacks (the 3-stalls rule, slow segments) now run afterwards on the UI
  thread, and only for the same stream: releasing the player inside a callback is what crashed car run 12.
- **Sync goes negative first:** 0, -50 ... -300, then +300 ... +50 (runs 10-12 settled at -50 to -150).
- **Exit offers Bounce Connection** ([lemoyneiv/hmgapi-bounce](https://github.com/lemoyneiv/hmgapi-bounce)) when it
  is installed: "Reconnect wireless Android Auto" asks it for a bounce (car run 13: wireless Android Auto back in
  seconds, no restart); otherwise HMG-API's restart as in 0.11.5. No Bounce code is used, only its public broadcast.
- **Exit button on the sign-in code screen**, the same Exit as Home's. A second tap while the Exit question shows does
  nothing (no stacked dialogs, no double Bounce request).

## 0.11.5 (2026-12-04)
- **Exit offers a restart for wireless Android Auto.** When the head unit is on Wi-Fi, Exit asks "Bring wireless Android
  Auto back?": Just exit, or Restart in HMG-API, which exits and opens HMG-API's main screen (Restart unit is there). A
  mod's app cannot restart the unit itself. Joining Wi-Fi (NEMESIS Wi-Fi today) keeps wireless Android Auto off until a
  restart (tester and the HMG-API Discord); the wording says "can", since HMG-API's own Wi-Fi may change that.
  (`ExitChoice`, `ExitChoiceTest`.)

## 0.11.4 (2026-12-04)
- **Home's top-bar buttons in colours by kind** (car photo: "these all blend into each other"): libraries slate
  `#455A64`, Quality teal `#00796B`, Exit orange `#B45309`, Sign out red `#B91C1C`; white text readable on each (WCAG
  4.5:1 or more, `PaletteTest`); lighter while pressed, dimmed while disabled, a small gap between buttons.
- Includes 0.11.3 (start image) and 0.11.2 (step-down crash fix), neither car-tested yet.

## 0.11.3 (2026-12-04)
- **Start image on a fresh start:** the app's icon (240 px, drawn by `tools/make_icons.py --splash`), "ParkPlay" and
  "for your Plex library" on the dark background, for at least 1 s (`SplashTiming`), in place of "Loading...". Shown
  only when Home is created; coming back from Maps or another app shows none. Drawn inside Home, not as its own
  screen, because hand-offs between screens brought up the car's media screen (run 11). Not Plex's artwork.
- Includes 0.11.2 (never car-tested on its own).

## 0.11.2 (2026-12-03)
- **Crash after an automatic quality step-down fixed.** Car run 12: on a slow connection (about 1.2-1.4 Mb/s) a long
  stall stepped 720p down to 480p; the step-down released the player and the same once-a-second tick then asked the
  released player whether it was playing (NullPointerException, PlayerActivity line 375), so the app crashed and
  restarted, twice. With Stay signed in off, each restart also lost the sign-in. The tick now ends after a step-down
  (`Tick`, `TickTest` reproduces the crash). The first car run where step-down ever happened.

## 0.11.1 (2026-12-03)
- **The car's media screen at the sign-in code:** Home no longer closes itself to hand over to the sign-in screen; it
  stays underneath, and the sign-in screen closes back to it. Car run 11: the media screen came up whenever Home handed
  over to sign-in (on the first open the sign-in screen appeared 5 s after Home closed), and never when the app opened
  straight to Home. Backing out of sign-in still closes the app. (`HomeFlow`, tested on the PC; the media screen itself
  only on the car.)

## 0.11.0 (2026-12-02)
- **Stay signed in** (HMG-API app > Mods > ParkPlay, off by default). Off: the sign-in is kept in memory only, never
  saved, and Exit signs out too. On: it is saved on the head unit, with a note on the HMG-API page that this is a slight
  security risk. Read at every start; HMG-API not reachable counts as off. Car run 10: every run ended with Sign out
  because it looked like the only way to leave the app.
- **Exit** button in the top bar.
- **Renamed ParkPlay** (was Plex Player), promoted as "ParkPlay for Plex": Plex's trademark guidelines (as quoted by
  Plex staff, forums.plex.tv/t/76652) rule out "Plex" or derivatives in an app's name but allow "for Plex" after a
  unique name. The launcher tile, HMG-API's mod list, the sign-in screen ("for your Plex library") and the name plex.tv
  shows for the device (`X-Plex-Product`) say ParkPlay. Renamed throughout for a fresh install: mod id `parkplay`
  (was `plex-player`), package `dev.amc2002.parkplay`, stick folder `ParkPlay/` (was `PlexPlayer/`), package file
  `parkplay-<version>.zip`. Remove the old mod first; it is a new install, a new sign-in and a new device on plex.tv.
  The repository is now `amc2002/hmg-parkplay`.
- **A clearer sign-in screen:** app icon and name, three numbered steps, the code in tiles with a spinner, and the
  Stay signed in line.
- Final review fixes: the setting is read again whenever Home comes back (a change made in HMG-API counts at Exit);
  HMG-API not answering leaves the sign-in as it is instead of deleting a saved one; Exit and Sign out move on at
  once, and cancelling at plex.tv finishes in the background.
- **Sign out cancels the token at plex.tv** (`DELETE /api/v2/users/signout`, then `GET /api/v2/user`: 401 = cancelled;
  both statuses logged). Before, Sign out only deleted the token on the head unit: after run 10's sign-out, plex.tv
  still listed "EV6 Plex Player" as an authorized device.

## 0.10.4 (2026-12-02)
- **Sync goes both ways:** taps run 0, +50 ... +300, then -300 ... -50, back to 0. Plus shows the picture earlier
  (sound ahead), minus later (sound behind). Car run 9 was in sync at 0, so the offset is not the same every session.
  The shifted audio clock never goes below 0. The label shows the sign ("Sync +150 ms").

## 0.10.3 (2026-12-02)
- **Sync button** in the player controls: shows the picture 0-300 ms earlier in 50 ms steps, live, saved across
  titles and sign-out. Car run 8: audio slightly ahead of the picture, the same on every file, in sync in other Plex
  apps. The audio clock is reported that much later (`ForwardingAudioSink` around `DefaultRenderersFactory`'s audio
  sink), so frames show that much earlier. Each tap and each stream's value is logged.
- Stick README: turn the phone's own Wi-Fi off while its hotspot feeds the car.

## 0.10.2 (2026-12-02)
- **Step down on one long wait:** quality drops once when buffering lasts 10 s past the later of the wait's start and
  the first frame. Car run 7: streams showed a first frame while still buffering, then starved; one long wait counted
  as one stall, so the 3-stalls rule never fired.
- Stall timing uses `SystemClock.elapsedRealtime`, not the wall clock.
- Log: each wait (start, length) and each media segment's size, load time and Mb/s, with Media3's bandwidth estimate.
- `check-apk.sh` counts dex files with Python's zipfile (no `unzip` needed).

## 0.10.1 (2026-12-01)
- **Watched marks** on the show screen: a cream dot for episodes not finished; watched episodes dimmed with
  "Watched"; started ones "In progress" with a bar (rule from Plezy: `viewCount > 0` watched,
  `0 < viewOffset < duration` in progress).
- The season list reloads when you come back from the player.

## 0.10.0 (2026-12-01): milestone 2
- **Libraries:** one button per movie or TV library; a library is a 6-column poster grid in pages of 60 with Load
  more; a show lists seasons along the top, opens on the first season with unwatched episodes, episodes below.
- **Automatic quality step-down:** 3 stalls after the first frame within 120 s step down once
  (720p high/standard -> 480p high -> 480p standard) with "Quality lowered to ...". Never steps up by itself.
- **Retry by time:** network and 5xx failures retry until the outage has lasted 3 minutes (3 s, 6 s, then 10 s
  apart); a give-up after a 5xx says the Plex server had a problem.
- **Audio focus kept after leaving the app** (silence instead of the radio).
- Final review fixes: only Media3 IO errors (2000-2999) are retried, decoder and parser errors stop at once ("This
  title can't play on the car"); library posters decoded RGB_565; library buttons in the top bar so Home fits 720 px.
- Smaller fixes: the seek bar is ignored while the duration is unknown; Home comes back after a load that follows No
  internet; closing sign-in stops the code polling; on-screen error text is redacted.

## 0.9.1 (2026-12-01): fixes from car run 4
- Position: Plex's transcode playlist is absolute after `offset=`, so positions no longer add the offset again (the
  slider showed more minutes than the episode).
- A new stream starts only after the server answers the old stream's stop (seeks had been refused with HTTP 400).
- Audio focus held while the app is open and taken before Media3 lets go (the radio came on at Back).
- A refused file shows the server's reason (e.g. Dolby Vision profile 5). A timeline answer ends a session only when
  it is a successful JSON answer. Posters no longer load after sign-out.

## 0.9.0 (2026-11-30): milestone 1
- Link-code sign-in and server pick (remote HTTPS first, relay last; Android's certificates, then a bundled TLS 1.2
  set), Continue Watching, resume, Plex timeline reporting.
- Media3 1.4.1 player with `SafeCodecSelector`, letterboxing, quality presets, restart-at-offset seeks, retry
  policy, audio stage log, diagnostics log with redaction, `GET_TASKS`.
- HMG-API mod with a root export service that copies `player-log.txt` to the stick.
- Final review fixes: a scheduled retry can't restart a stream the server ended or override a newer seek
  (`StreamGen`); the picture is re-placed only when its box changes; configuration changes don't end playback.

## Phase 0 probe (`probe/`, mod `plex-probe`, 2026-11-30, retired)
- **0.1.2:** per-decoder capability queries, Media3 with a selector that skips throwing decoders (test 4e), crash
  log, playlist fetch. Car run 3: Media3 plays with the selector.
- **0.1.1:** report always written on the head unit; a root export service copies it to the stick (HMG-API lists a
  mod's USB folder only if it already exists on the stick).
- **0.1.0:** device, storage, network, TLS, sign-in, server and playback tests. Car run 1.
