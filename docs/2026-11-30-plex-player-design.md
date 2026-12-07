# EV6 Plex player (HMG-API mod): design

Status: APPROVED by the tester 2026-11-30 ("it's fine as written"). Builder check done; his answers folded in. Working name "Plex Player", mod id `plex-player` (my call; rename freely).

## 1. Intent and why

The tester wants to watch his own Plex library on the EV6 head unit **while parked away from home**, with the head unit on his
**phone's mobile hotspot**, streaming from his own Plex server at home (remote access on; 300 Mb/s upload).

The aim: the highest-performing, most lightweight Plex client this head unit can run. safe-plex (geekd4d-labs)
packages Plex's own Android app (6.17.1, from ~2014) for NEMESIS, and its notes on this head unit were a big help
here. Plezy (edde746/plezy) cannot run here: it needs Android 7.1 (minSdk 25) and Flutter, whose engine needs Android
7.0 (minSdk 24). So this is a new, small client written for this head unit, installed as an HMG-API mod like his other
mods (Qi pad star, EQ Engine tile).

Success = parked away from home, he opens the app, it resumes what he was watching within a few seconds, plays cleanly, survives
signal dips without fuss, and leaves nothing large behind on the head unit.

## 2. Goals, non-goals, anti-goals

Goals
- Sign in once, on his phone, by a link code (plex.tv/link). No password or 2FA typed in the car.
- First screen = Continue Watching (On Deck); libraries one tap away (Movies, TV: show > season > episode).
- Stream via the server's transcoder at a chosen quality; prefer lower resolution at a healthy bitrate over higher
  resolution at a starved bitrate (the tester).
- Recover from signal loss on its own ("Reconnecting..."), and step down quality if it keeps stalling.
- Report playback position to Plex so a session can be resumed later, here or on another Plex app.
- Audio and subtitle track choice on the player; subtitles burned in by the server.
- Closed by the car's own driving restriction when not in Park.

Non-goals
- Downloads / offline playback (the tester: not needed, and should be disabled).
- Music, photos, live TV, Plex's free streaming catalogue, playlists, search (search may come later).
- Plex Home user switching, casting, Jellyfin.
- Running on any car other than his 2023 EV6 (other Gen5W units may work; not a goal).

Anti-goals (a failure even if it "works")
- Writing video, large caches or growing files to the head unit's storage (free space unknown).
- Playing, or keeping video on screen, outside Park.
- Using the car's own cellular link.
- Needing a password typed on the head unit.
- Leaving wireless Android Auto off after use. (Known limit, 2026-12-04: with NEMESIS Wi-Fi, wireless Android Auto
  stays off until the head unit restarts; the plan below assumed HMG-API's Connect now, which hands it back. Since
  0.11.5, Exit on Wi-Fi offers to open HMG-API, whose Restart unit brings it back. See research.md section 4.)
- Using any of Plex Inc.'s app code or artwork, or Launchpad/EQ Engine code (no license).

## 3. Constraints (checked 2026-11-30 unless marked)

- Head unit: Android 4.4.2, API 19, 32-bit ARM, 1920x720 screen (safe-plex README and its EV6 validation doc). Free
  storage and RAM: UNKNOWN; measured in phase 0.
- HMG-API v1.1.0 (released 2026-11-28; mod-reference at tag v1.1.0):
  - `"apps": [{"apk", "package"}]` ships our APK (installed with HMG-API's signature workaround, data kept on update,
    removed with the mod).
  - `"not_while_driving": ["<package>"]`: the car's own driving restriction and popup close the app outside Park.
  - **Internet: a mod's apps are refused on the car's cellular link (rmnet), DNS included.** They get internet only via
    `"wifi": {"home": true}`: the car's own Wi-Fi client joins a saved network. With the car ON this happens only via
    the HMG-API app's "Connect now" (in P only; ends on "back", out of P, restart, or after 30 min default / 240 max / 0
    = until out of P). While joined, wireless CarPlay/Android Auto are OFF; the hotspot returns when it ends. Saved
    networks are added in the HMG-API app (typing a key needs P). His phone hotspot would be one such saved network.
    IPv4 only.
  - Settings page from `settings.json`, read in-app with `hmgapi-client.jar` (`HmgApi.settings()`);
    `HmgApi.homeWifiUp()` / `homeWifi()` report connection state.
  - Mod signed with an author key (the existing Qi pad author key, as the EQ Engine tile did, is my default).
- Player: AndroidX Media3 (ExoPlayer) **1.4.x**, the last line supporting API 19 (Media3 release notes: 1.3.0 raised
  minSdk to 19, 1.5.0 to 21). Pin it; never upgrade past 1.4.x.
- Plex remote playback rules (Plex support page "Requirements for remote playback of personal media"): since 2025-04-29
  remote video needs a Plex Pass or Remote Watch Pass on the viewer's account, or a Plex Pass on the server admin's;
  press reports say enforcement extends to third-party API clients in 2026. Use away from home is remote. **The tester HAS Plex Pass
  (his answer, 2026-11-30).**
- Plex sign-in: PIN flow per Plex's forum guide "Authenticating with Plex": POST `plex.tv/api/v2/pins` (non-strong code
  for plex.tv/link), poll `GET plex.tv/api/v2/pins/{id}` until `authToken` is set; codes last ~10 min (third-party
  note). A newer JWT/device-key flow exists on clients.plex.tv; forum users report trouble with it. Use the classic flow;
  watch for its retirement.
- Android 4.4 networking: an app's own HTTPS trust store and TLS settings may be needed (safe-plex had to replace Plex's
  2011 CA bundle; whether 4.4's system store and default TLS reach plex.tv / plex.direct: UNTESTED, phase 0).

## 4. Approaches (the tester picked A, 2026-11-30)

Common to both: native Android app (Java, API 19), HMG-API mod packaging, link-code sign-in. Only the player differs.

- **A. Media3 / ExoPlayer 1.4.x (CHOSEN).** Built for streaming: buffer size under app control and in memory, automatic
  retry, HLS from Plex's transcoder, mid-stream quality change. Costs: a few MB larger APK, legacy multidex on API 19,
  uses the hardware decoder through MediaCodec (untested on this unit).
- **B. Android's built-in MediaPlayer/VideoView.** Smallest app, no libraries. Little control over buffering (cannot
  promise nothing lands on storage); recovery and quality changes mean restarting the stream (a visible pause); HLS on
  4.4 reputedly flaky (unverified). **Kept as fallback:** phase 0 tries both players on the same stream.
- Ruled out: Plezy (minSdk 25); patching Plex's old app (proprietary code, and safe-plex already offers that route); a web page in the 4.4
  browser/WebView (too old for good video); another existing API-19 Plex client (none known; not researched).

## 5. Decided by the tester (his words where quoted)

- Video comes from his server; remote access is on; server upload 300 Mb/s.
- Use case: over his phone's mobile hotspot while parked away from home.
- Downloads not necessary, "should actually be disabled if possible"; no large cached files on the head unit.
- "720p should be fine. Maybe even 480p on that screen. But I'd like a higher bitrate at a lower resolution over a lower
  bitrate on a higher resolution."
- Player approach A.
- Has Plex Pass. While parked, the car is fully on, in Utility mode (in P).
- Pre-check done by him: phone hotspot saved in HMG-API, Connect now in P "shows as connected" (2026-11-30).
- Server: Plex on his TrueNAS box, a Xeon "with plenty of horsepower", NO hardware transcoding: all transcodes and
  burned subtitles run on the CPU. Phase 0 includes one 4K HEVC title, if the library has any, to confirm start time.
- Agreed (said "All good" / no objection): Continue Watching first; position saved often; auto-reconnect with step-down;
  quality setting; burned-in subtitles; track choice on the player screen; memory-only artwork; minimal saved files.

## 6. Design (my calls are marked [call])

### 6.1 Screens (dark, large touch targets for 1920x720) [call]
```
[ Sign in ]   "Go to plex.tv/link on your phone and enter  K7Q2"   (code large; refreshes when expired)
[ Home ]      Continue Watching row (poster, title, progress bar)   | Movies | TV Shows | Settings
[ Library ]   poster grid, paged (no endless preload)
[ Show ]      seasons > episodes (title, watched mark, progress)
[ Player ]    full screen 16:9 (pillarboxed on 1920x720); tap = overlay: play/pause, -10/+30 s, seek bar,
              Audio, Subtitles, Quality; "Reconnecting..." banner when stalled
[ Settings ]  server (auto-picked; choose if several), default quality, sign out
```
No network: one clear screen: "No internet. In the HMG-API app tap Connect now (car in P)", with live state from
`HmgApi.homeWifi()`.

Wi-Fi session [call, from the builder check]: tell the tester to use Connect now with no time limit (`0` = until out of P),
so a film is never cut at 30 min. Leaving P ends the session, so wireless Android Auto always comes back when he drives
off: the anti-goal is met without the app ending the session itself. If the session ends while playing (state no longer
`up`), show "Wi-Fi session ended" with the fix, not an endless "Reconnecting...". Whether the client jar can end or
start a session from the app: builder checks the 1.1.0 SDK; nice to have only.

### 6.2 Sign-in and server [call]
- PIN flow (section 3). Token saved in app-private SharedPreferences. Client identifier = random UUID made once.
- Server list from plex.tv resources (owned + shared), with connections; prefer a remote HTTPS connection when not on
  the server's LAN; remember the last good connection, retry the others on failure.
- All Plex requests carry the standard X-Plex-* client headers (product, version, platform Android, device name,
  client identifier, token).

### 6.3 Playback [call]
- Always transcode via the server's universal transcoder to HLS, H.264 + AAC stereo, subtitles burned when chosen.
  Start at the saved position.
- Quality ladder (bitrates provisional until phase 0 and Plex's accepted parameters are confirmed):
  720p high (~4 Mb/s, default), 720p standard (~2.5), 480p high (~2.5), 480p standard (~1.5).
- Step-down rule (the tester's preference): after repeated stalls in a short window, go to the next rung that keeps
  bitrate-per-pixel healthy (720p high -> 480p high before 720p standard). Never step down silently more than once
  without showing a small "Quality lowered" note. Never step back up on its own [call]; he can raise it on the player.
- Buffer: in memory only, about 20-40 s ahead (Media3 LoadControl). No disk cache (no SimpleCache), no download
  service, no offline features compiled in.
- Timeline: report position to the server every ~10 s while playing and on pause/stop/exit; mark watched at the end.
- On `not_while_driving` close, Android kills the app: last report may be up to ~10 s old (accepted).

### 6.4 Storage and memory [call]
- Writes only: SharedPreferences (token, client id, server choice, quality) = a few KB.
- Artwork: in-memory LRU cache sized to the visible screen, cleared on leaving it; posters requested at display size
  from the server's photo transcoder. No disk image cache.
- Clear Media3's and HTTP stack's defaults that might write to cache dirs; phase 0 checks the app's data folder size
  after a long play.

### 6.5 Packaging [call]
- HMG-API mod folder `plex-player/` with `mod.json`: `apps` (our APK), `not_while_driving` (our package),
  `wifi: {"home": true}`, `provides.launcher` tile with day/night icons from `tools/mkicon.sh` (own glyph, no Plex logo),
  `hmgapi` floor 1.1.0. Optional `settings.json` mirroring default quality.
- Java, Gradle, minSdk/targetSdk 19 compile against a current SDK; Media3 1.4.x (exoplayer, exoplayer-hls, ui only if
  small enough, else own controls); legacy multidex. No Kotlin (avoids its runtime) [call].
- Repo: private GitHub repository `hmg-plex-lite` since 2026-12-01 (local folder `hmgapi-plex-player`). Raw car logs
  and reports stay out of the repository (they contain server addresses); findings are in `docs/car-tests.md`.

## 7. Phase 0: car test stick before building screens

One small throwaway test app (HMG-API mod with `wifi.home`), one button per test, results shown on screen and written to
a small text log on the USB stick (no GPS, no VIN):
1. Free storage (`/data`) and RAM (total / available / per-app limit).
2. Network: home Wi-Fi state; HTTPS to plex.tv with system trust store and default TLS; same with a bundled CA set and
   TLS 1.2 forced.
3. Sign-in by link code end to end (proves PIN flow + TLS).
4. Remote HLS transcode from his server at 720p/4 Mb/s and 480p/2.5 Mb/s in Media3: start time, dropped frames, CPU.
5. Same stream in the built-in player (approach B), for comparison.
6. `not_while_driving`: shift out of P (stationary, foot on brake) closes it.
7. App data folder size after 10 min of play.
8. Log the connection used (local, direct remote, or Plex relay) and the server's transcode decision for each test
   stream, so a relay or server-side limit is not mistaken for a head unit failure [call, from the builder check].
Pass = 1-4 and 6 work, 7 shows no growth. If Media3 fails and B works, switch to B and revisit section 6.3.

Before the stick (no code, the tester): save the phone hotspot in the HMG-API app, tap Connect now in P, and confirm the
app shows the home Wi-Fi state "up". If that fails, the project stops here until HMG-API's Wi-Fi works with a hotspot.

## 8. Left to the builder
- Exact Plex endpoints and parameter names (universal transcoder, resources, timeline, on-deck, library sections,
  photo transcoder); confirm against Plex's developer docs or an open-source client before coding.
- Exact bitrates, stall thresholds, buffer sizes (tune in phase 0).
- Layout details within section 6.1.

## 8a. Phase 0 car run 1 (2026-11-30): findings that change this design
- Internet: the tester: "HMG-API's Connect now didn't work. I had to use NEMESIS." With HMG-API home Wi-Fi "up"
  (22:31) plex.tv was refused (ECONNREFUSED); with NEMESIS Wi-Fi on the hotspot (22:52) the probe reached plex.tv
  and the server. So section 3's Connect now path is NOT the working route on his car; NEMESIS Wi-Fi is (as
  safe-plex documents). Section 6.1's "No internet" screen and the README must point to NEMESIS Wi-Fi.
- Playback: Media3 failed with ERROR_CODE_DECODER_QUERY_FAILED; listing decoders via MediaCodecList also threw
  IllegalArgumentException. Built-in player: MEDIA_ERROR_IO (-1004). Next probe tests a decoder selector that
  skips decoders whose query throws.
- Storage 772/991 MB free on /data; RAM 3.6 GB (2.5 GB free); per-app heap 256 MB. Remote plex.direct HTTPS with
  Android's own certificates works.

## 8b. Phase 0 car run 3 (probe 0.1.2, 2026-11-30): Media3 plays
- Root cause: OMX.google.h264.decoder (and OMX.TCC.hevcdec) throw IllegalArgumentException from
  getCapabilitiesForType; the capabilities queries of OMX.TCC.avcdec (hardware H.264) and OMX.google.aac.decoder do
  not throw (a query result only, not proof they decode or output anything). Stock Media3 lookup fails
  (DECODER_QUERY_FAILED); a MediaCodecSelector that skips throwing decoders plays: 720p transcode, picture in 5.0 s,
  0 stalls, 0 dropped frames in 60 s, app CPU 4.6%. The tester: "smooth and crisp". REQUIREMENT: the app uses that selector.
- REQUIREMENT: android.permission.GET_TASKS in the manifest (every Activity.finish() crashed without it).
- No audio (the tester). The report only shows the AAC decoder's capabilities query passed and that the selector offered it
  to Media3; nothing measured whether audio was decoded or output. Cause unknown; needs measurement.
- Aspect ratio: the probe stretched the picture; the app must letterbox (fit, keep 16:9 / 2.4:1).
- Open: HTTP 400 from start.m3u8 for two HEVC episodes after an interrupted session (cause unknown).
- The built-in player (approach B) failed with MEDIA_ERROR_IO in every run: dropped.

## 8c. Car runs 4-5 (Plex Player 0.9.0 / 0.9.1, 2026-12-01) and the tester's decisions
- Works (the tester): picture, audio, aspect ratio, posters, "the slider was perfect", "seeks started playing", Back keeps
  the radio off (audio focus held while the app is open).
- Position: Plex's transcode playlist is absolute after offset= (fixed in 0.9.1).
- Leaving the app: the tester: "silence instead of the radio until something else plays is fine" -> milestone 2 keeps
  holding audio focus after the app is left (until another source takes it or the process ends).
- Subtitles: the tester: "don't worry about the CC right now" (subtitles appeared on one show, probably a selection made
  on another device, unconfirmed). Subtitle and audio track choice move to milestone 3.
- Dolby Vision profile 5 files (e.g. The Body S1E8) cannot be converted by his server; the app shows the server's reason.
- Milestone 2 (the tester: "plan milestone 2 now. I will try it out tomorrow"): library browsing, automatic quality
  step-down on stalls, focus kept after leaving, polish from the milestone 1 review's deferred list.

## 8d. Car runs 6-8 (Plex Player 0.10.0-0.10.2, 2026-12-01/02) and decisions since
- Milestone 2 works on the car (run 6): libraries, Load more, seasons and episodes, seeks; audio focus kept after
  leaving ("quiet"). Watched marks on the show screen added in 0.10.1 at the tester's request ("a list is OK").
- Dolby Vision profile 5 (no HDR10/SDR base layer) is refused by his server: The Body S1E8 and Alien: Earth S1E7
  (ffprobe: hevc Main 10, dv_profile 5, compatibility id 0). Milestone 3 may flag these before playing.
- The head unit's media selection screen covers the app around launch or sign-in (the tester: "every time"); run 6's log
  shows it as an extra Home reload 5 s after sign-in. Cause unknown.
- Run 7 froze after the first frame on every stream. The server's transcoder statistics (matched by session id)
  showed transcoding at 2.5-5.7x real time but downloads to the car at ~1 Mb/s. Run 8 found the cause: the phone had
  its own Wi-Fi on while sharing the hotspot, so the car got home Wi-Fi through the phone. With the phone's Wi-Fi
  off, segments loaded at 6-11 Mb/s. RULE (README, stick README): phone Wi-Fi off when its hotspot feeds the car.
- Section 6.3's step-down missed run 7 (one long wait = one stall). 0.10.2 adds a long-stall rule: one wait of more
  than 10 s past the later of the wait's start and the first frame steps down once. 0.10.2 also logs waits and
  per-segment download speed.
- A/V offset: audio slightly ahead of the picture, the same on every file, in sync in other Plex apps, so it is
  added on the head unit. 0.10.3 adds a Sync control (0-300 ms) that reports the audio clock later so frames show
  earlier; the right value is to be found on the car (run 9).
- HMG-API status (checked 2026-12-02): Home Wi-Fi fixes are open PRs #419 (supplicant checksum) and #420 (mods'
  connections over Home Wi-Fi were rejected, which matches run 1's ECONNREFUSED), stacked for HMG-API 2.0 (stack
  #467, base release/2.0). HMG-API 2.0 will not install alongside NEMESIS (issue #468). Until then NEMESIS Wi-Fi
  stays the route (section 9's first two questions: answered for now).
- Head unit software: the car stays on 260507 (checked map). Kia's 260903 has no HMG-API map yet (tracker #448).

## 9. Open questions
- Whether the head unit reaches the internet (not only joins the hotspot): phase 0 test 2.
- Saving the phone hotspot as a network in HMG-API: does it coexist with NEMESIS's own Wi-Fi setting (safe-plex used
  NEMESIS Wi-Fi)?
