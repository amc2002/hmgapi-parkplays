# Research record

What this project learned about the Gen5W head unit (measured on a 2023 US Kia EV6), its network, HMG-API and Plex, and where each fact comes from.
Dated test-by-test results are in [car-tests.md](car-tests.md); decisions are in the design, sections 5 and 8a-8d.
Sources: "probe" = the phase 0 test mod's reports on the car; "log" = Plex Player's diagnostics log on the car;
"server stats" = the Plex server's transcoder statistics; "owner" = what the owner saw in the car.

## 1. The head unit

| Fact | Source |
|---|---|
| Android 4.4.2 (API 19), 32-bit ARM (`armeabi-v7a`), `dev-keys` build | safe-plex README and its EV6 validation notes; probe run 1 |
| Model `wp_daudioplus`, display `KVT49L`, 1920x720 | probe run 1 |
| `/data`: 772 MB free of 991 MB. RAM 3669 MB (about 2.5 GB free). Per-app heap 256 MB (large 512 MB) | probe run 1 |
| Software `CVEV.USA.0000.V015.012.260507` | owner (head unit screen); HMG-API's map for it is checked on a car |

## 2. Video and audio decoding

- **Media3's stock decoder lookup fails.** `ERROR_CODE_DECODER_QUERY_FAILED` on every Media3 attempt (probe run 1).
  Listing decoders with `MediaCodecList` also threw `IllegalArgumentException`.
- **Cause.** `OMX.google.h264.decoder` and `OMX.TCC.hevcdec` throw `IllegalArgumentException` from
  `getCapabilitiesForType`; `OMX.TCC.avcdec` (hardware H.264) and `OMX.google.aac.decoder` do not (probe run 3,
  one query per decoder). Media3 1.4.1's `MediaCodecUtil.getDecoderInfosInternal` rethrows when the first matching
  decoder's query throws on API 23 and below (Media3 source).
- **Fix.** `SafeCodecSelector` skips decoders whose query throws. Video plays on `OMX.TCC.avcdec`; audio on
  `OMX.google.aac.decoder` (log, every run since 0.9.0: `[codec-select] video/avc usable=[OMX.TCC.avcdec]`).
- Android's built-in `MediaPlayer` failed with `MEDIA_ERROR_IO` (-1004) on every attempt (probe runs 1-3); not used.
- **Audio slightly ahead of the picture** on this head unit: the same amount on every file; the same files are in
  sync in other Plex apps (owner, after car run 8). Cause unknown. 0.10.3 adds a Sync control (0-300 ms); 0.10.4 makes it -300 to +300 ms. Car run 10: in sync, Sync works both ways.

## 3. Android quirks of this head unit

- **`GET_TASKS` is required.** Without `android.permission.GET_TASKS`, `Activity.finish()` throws a
  `SecurityException` from `getTasks()` and the app restarts on every screen close (probe run 3). safe-plex's first
  patch to the stock Plex app is the same permission.
- **Audio focus.** When an app gives up audio focus, the head unit switches back to the previous source (the radio):
  safe-plex README ("the Gen5W AudioServiceHelper ... auto-restores the previous AV source"); seen at Back in car run 4
  and at the car's Setup button in run 5. The app takes focus when it opens and keeps it after it is left (owner:
  "silence instead of the radio until something else plays is fine").
- **Media selection screen.** The head unit's media selection screen opens over the app around launch or sign-in
  (owner: "every time"). In car run 6's log it shows as a second Home reload 5 s after sign-in with no tap in between.
  Cause unknown.
- **TLS.** Android 4.4's own certificate store and default TLS reached plex.tv and the server's plex.direct HTTPS
  address (probe run 1). The app keeps a bundled CA file (Mozilla's root certificates as extracted by curl) and a
  TLS 1.2 mode as a fallback; neither has been needed on this car.

## 4. Network in the car

- **Route that works:** the phone's hotspot, joined with **NEMESIS Manager > WiFi** (probe run 1 onward).
- **HMG-API Home Wi-Fi** showed "up" but every connection to plex.tv was refused (`ECONNREFUSED`, probe run 1). HMG-API PR #420 describes the same symptom: its rule that keeps mods off mobile data rejected their
  connections before they were routed to Wi-Fi. Open, in the HMG-API 2.0 stack (#467), not released (checked
  2026-12-02).
- **Phone Wi-Fi and hotspot together.** With the phone's own Wi-Fi on, the phone passed its home Wi-Fi connection to
  the car: the server recorded the car's address as the home router's, and downloads ran at about 1 Mb/s (server
  stats, car run 7). With the phone's Wi-Fi off, media segments loaded at 6-11 Mb/s (log, car run 8).
- **Wireless Android Auto stays off after the head unit joins Wi-Fi** (NEMESIS Wi-Fi) until the head unit restarts.
  Source: the tester, and a known point in the HMG-API Discord (it is mentioned when Android Auto is switched off to
  start Wi-Fi); not measured by this project. It may change once HMG-API's own Wi-Fi works. A mod's app cannot restart
  the unit (hmgapid gives a mod no `reboot`, `core/hmgapid/hmgapid.c`); HMG-API's main screen (`hmgapi.app/.MainActivity`)
  has Restart unit. 0.11.5's Exit offers to open it when the head unit is on Wi-Fi.
- **HMG-API mods are kept off the car's own mobile data.** The mod uses `"wifi": {"home": true}`.

## 5. HMG-API behaviour this mod depends on

- **USB folder.** `hmgapid usb` lists a mod's USB folder only if the folder already exists on the stick, so the stick
  ships an empty `PlexPlayer/` folder and the app's log reaches the stick through a root export service that copies
  it every 10 s (probe 0.1.1, `op_usb` in HMG-API's `hmgapid`).
- **Driving restriction.** `"not_while_driving"` hands the app to the car's own restriction: closed when not in P.
- **Version range.** HMG-API treats `1.1.0-rc.N` as meeting `">=1.1.0"` (HMG-API `Version.java`), so the mod's range
  alone doesn't tell an RC from the release.
- **HMG-API 2.0** (planned, issue #468): will not install alongside NEMESIS; the mod's API stays 1.x. The mod calls
  nothing from NEMESIS, but the car's hotspot route (NEMESIS Wi-Fi) would go with NEMESIS.

## 6. Plex

- **Sign-in:** `POST https://plex.tv/api/v2/pins` (not "strong", so the code works at plex.tv/link), then
  `GET /api/v2/pins/{id}` until `authToken` is set. Servers: `GET /api/v2/resources?includeHttps=1&includeRelay=1`;
  connections tried remote HTTPS first, then remote HTTP, local, relay last; `GET <server>/identity` to test one.
- **Remote playback** needs a Plex Pass or Remote Watch Pass since 2025-04-29 (Plex support page "Requirements for remote
  playback of personal media"; design section 3). The owner has Plex Pass.
- **Lists:** Continue Watching `GET /hubs?identifier=home.continue,home.ondeck&count=20`; libraries
  `GET /library/sections` (movie and show types kept); contents
  `GET /library/sections/<key>/all?X-Plex-Container-Start=<n>&X-Plex-Container-Size=60` (`totalSize` for paging);
  seasons and episodes `GET /library/metadata/<ratingKey>/children`. Posters through `/photo/:/transcode` at 240x360.
- **Watched state** (Plezy's rule): `viewCount > 0` = watched; `0 < viewOffset < duration` = in progress.
- **Playback:** `/video/:/transcode/universal/start.m3u8` with `protocol=hls`, `directPlay=0`, `directStream=0`,
  `videoResolution`, `offset` (seconds), a session id, and `X-Plex-Client-Profile-Extra` setting an upper bound on
  video bitrate and an HLS / MPEG-TS / H.264 / AAC target (parameters as Plezy sends them). Plex headers go in the
  query string because a player can't add headers to segment requests. `/video/:/transcode/universal/decision` with
  the same parameters tells what the server will send (`generalDecisionText`, stream decisions).
- **Positions are absolute after `offset=`.** A stream started at offset 1160743 ms showed its first frame at
  1160000 ms of player time, so the player's position is already the title position (car run 4; fixed in 0.9.1).
- **Seeking and quality changes** restart the stream at the new offset with a new session. Stopping the old one:
  `/video/:/transcode/universal/stop?session=<id>` (answers 404 when the session is already gone).
- **Progress:** `GET /:/timeline` with `ratingKey`, `key`, `state`, `time`, `duration`.
- **Delivered vs requested:** 720p high asks for 4000 kb/s; the server's HLS stream measures about 4258 kb/s
  (log, `[delivered]`).
- **Files the server can't convert:** Dolby Vision profile 5 with compatibility id 0 (no HDR10 or SDR base layer):
  "Neither direct play nor conversion is available" (The Body S1E8 and Alien: Earth S1E7; ffprobe). A Dolby Vision
  profile 8.1 file with an HDR10 base layer converts and plays (Star Trek: Strange New Worlds S4E6, car run 4).
- **Server-side evidence:** the server's log download (`/diagnostics/logs`) includes
  `Plex Transcoder Statistics*.log`, one file per recent stream, with per-segment transcode and download timelines
  (how car run 7 was diagnosed). The main server log does not name the client's session or address at default
  verbosity.
