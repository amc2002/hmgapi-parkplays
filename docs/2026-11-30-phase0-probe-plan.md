# EV6 Plex Player, Phase 0 (car test stick "Plex Probe") Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A throwaway HMG-API mod, "Plex Probe", that the tester runs once on his EV6 (parked, phone hotspot via Connect now) to measure what the real Plex Player depends on: storage/RAM, TLS to plex.tv, link-code sign-in, remote HLS playback in Media3 and in Android's built-in player, the driving-restriction close, and on-disk growth. Results go to a text file on a USB stick.

**Architecture:** One Android app (Java, API 19) built with Gradle, wrapped as an HMG-API mod (`apps` + `wifi.home` + `not_while_driving` + `usb` + launcher tile), signed with the existing author key, written to a stick folder. Pure logic (redaction, Plex request building and parsing, stats) is unit-tested on the PC; everything that needs the car is a numbered button on one screen whose result is logged.

**Tech Stack:** Java 8 language level, Android Gradle Plugin + Gradle wrapper, AndroidX Media3 1.4.1 (exoplayer, exoplayer-hls), androidx.multidex, JUnit 4 + org.json (tests), HMG-API mod SDK 1.1.0 (`hmgapi-client.jar`, `hmgapi-engine.jar`), portable JDK 17, Android SDK at `<local path>` (build-tools 36.0.0; platforms android-19, android-37.0).

**Spec:** `docs/2026-11-30-plex-player-design.md` (approved 2026-11-30), section 7 "Phase 0".

## Global Constraints

- minSdk 19, targetSdk 19; armeabi-v7a head unit; screen 1920x720.
- Media3 pinned to exactly 1.4.1 (last line supporting API 19); never 1.5+.
- Java only (no Kotlin). Package `dev.amc2002.plexprobe`. Mod id `plex-probe`, name "Plex Probe (test)", version `0.1.0`, `"hmgapi": ">=1.1.0"`, `"authors": ["amc2002"]`, `"license": "AGPL-3.0"`.
- Repo `<repo>` (local only, no remote). Probe lives under `probe/`.
- Mod signing key: `<author key>` (+ `.pub`). Never copied into the repo, never printed.
- SDK: `<HMG-API SDK>` (HMG-API mod SDK 1.1.0). JDK: `<JDK 17>/bin` first on PATH.
- No disk caches: no Media3 `SimpleCache`, no download service, no HTTP response cache, no image disk cache.
- The log never contains: the Plex token (`X-Plex-Token` values, `authToken`), VIN, `Build.SERIAL`, GPS, Wi-Fi names, account email.
- No Plex Inc. code or artwork; launcher icon is our own glyph.
- Plex client headers on every Plex request: `X-Plex-Product: EV6 Plex Probe`, `X-Plex-Version: 0.1.0`, `X-Plex-Platform: Android`, `X-Plex-Platform-Version: 4.4.2`, `X-Plex-Device: EV6 head unit`, `X-Plex-Device-Name: EV6`, `X-Plex-Client-Identifier: <UUID made once, stored>`, `Accept: application/json`, plus `X-Plex-Token` once signed in.
- Quality presets (values from Plezy's preset list, resolution and bitrate set separately): `P720_4000` = `1280x720`, 4000 kbps, videoQuality 100; `P480_2500` = `720x480`, 2500 kbps, videoQuality 100.
- Stick layout: `HMGAPI/updates/plex-probe-0.1.0.zip` + `README.txt`; probe log written to `<stick>/PlexProbe/probe-YYYYMMDD-HHMMSS.txt`.

## Review Focus

1. A Plex token appearing anywhere in the log (inside a URL query, a header dump, an exception message) must be replaced by `<redacted>`. Test in Task 2.
2. No internet, TLS failure or server timeout during a step must record `FAIL <ExceptionClass>: <message>` for that step and leave the app usable for the next step, never crash. Test in Task 2 (`StepRunner`).
3. No USB stick plugged in: the log goes to the app's own files dir and the screen says where. Test in Task 2.
4. Link code expires (~10 min) before he enters it: the screen shows a new code instead of polling a dead one forever. Test in Task 3 (`Pin.isExpired`).
5. A server reachable only through Plex's relay: the probe still picks it and logs `relay`, so a slow stream is not blamed on the head unit. Test in Task 3 (`Connections.rank`).

---

### Task 1: Repo and a Gradle build that makes a verified API 19 APK with Media3

**Files:**
- Create: `<repo>/.gitignore` (`build/`, `.gradle/`, `local.properties`, `dist/`, `*.key`, `*.p12`, `*.jks`)
- Create: `probe/settings.gradle`, `probe/build.gradle`, `probe/gradle.properties`, `probe/app/build.gradle`, Gradle wrapper files
- Create: `probe/app/src/main/AndroidManifest.xml`, `probe/app/src/main/java/dev/amc2002/plexprobe/ProbeActivity.java` (empty screen with title "Plex Probe 0.1.0")
- Create: `probe/tools/check-apk.sh`

**Interfaces:**
- Produces: `probe/app/build/outputs/apk/release/app-release.apk` (or the debug APK; pick one and name it in `check-apk.sh`); `probe/tools/check-apk.sh <apk>` exits 0 when the APK passes.

- [ ] **Step 1:** `git init` the repo; add `.gitignore`. Write `local.properties` with `sdk.dir=<Android SDK>` (gitignored).
- [ ] **Step 2:** Get a Gradle wrapper: download the Gradle distribution matching the chosen AGP into `<local path>` (verify its SHA-256 against gradle.org's published checksum), run `gradle wrapper` once inside `probe/`. Choose the newest AGP 8.x that (a) runs on JDK 17 and (b) still accepts `minSdk 19`; set `compileSdk` to a platform installed or installable with `sdkmanager` (android-37.0 is present). Record the chosen AGP/Gradle versions in `probe/README.md`.
- [ ] **Step 3:** `app/build.gradle`: `minSdk 19`, `targetSdk 19`, `multiDexEnabled true`, Java 8 source/target, `implementation "androidx.media3:media3-exoplayer:1.4.1"`, `"androidx.media3:media3-exoplayer-hls:1.4.1"`, `"androidx.multidex:multidex:2.0.1"`, `compileOnly`+packaged `files("<SDK>/lib/hmgapi-client.jar")` (bundled, as build-mod.sh does), `testImplementation "junit:junit:4.13.2"`, `testImplementation "org.json:json:20240303"`. Release build: R8 shrinking on, signed with the debug keystore (throwaway probe), v1 signing on.
- [ ] **Step 4:** Write `check-apk.sh`: using build-tools 36.0.0, `aapt2 dump badging` must show `sdkVersion:'19'`, `targetSdkVersion:'19'`, `package: name='dev.amc2002.plexprobe'`; `apksigner verify --min-sdk-version 19` must pass; list `classes*.dex` count (print it).
- [ ] **Step 5:** Run `./gradlew :app:assembleRelease` then `sh tools/check-apk.sh <apk>`. Expected: build success, check prints `OK` and the dex count. If the dex count is >1, confirm the manifest application class is `androidx.multidex.MultiDexApplication`.
- [ ] **Step 6:** Commit: `git add -A && git commit -m "probe: Gradle build for API 19 with Media3 1.4.1"`.

### Task 2: Log, redaction, log target and the step runner (pure Java)

**Files:**
- Create: `probe/app/src/main/java/dev/amc2002/plexprobe/log/Redact.java`, `ProbeLog.java`, `LogTarget.java`, `StepRunner.java`
- Test: `probe/app/src/test/java/dev/amc2002/plexprobe/log/RedactTest.java`, `LogTargetTest.java`, `StepRunnerTest.java`

**Interfaces:**
- Produces: `static String Redact.text(String s)`; `ProbeLog(Writer w, Clock c)` with `void line(String step, String msg)` writing `HH:mm:ss.SSS [step] <Redact.text(msg)>\n` and flushing each line; `static File LogTarget.pick(List<String> usbFolders, File fallbackDir, String stamp)` returning `<first usb folder>/probe-<stamp>.txt` or `<fallbackDir>/probe-<stamp>.txt` when the list is empty or null; `interface Step { String run() throws Exception; }`; `StepRunner(ProbeLog log)` with `String run(String name, Step s)` returning `"PASS <result>"` or `"FAIL <ExceptionSimpleName>: <message>"` and logging the same line.

- [ ] **Step 1: Write the failing tests**

```java
// RedactTest
assertEquals("https://h/x?a=1&X-Plex-Token=<redacted>&b=2", Redact.text("https://h/x?a=1&X-Plex-Token=abcDEF123&b=2"));
assertEquals("X-Plex-Token: <redacted>", Redact.text("X-Plex-Token: abcDEF123"));
assertEquals("{\"authToken\":\"<redacted>\",\"id\":5}", Redact.text("{\"authToken\":\"abc\",\"id\":5}"));
assertEquals("x-plex-token=<redacted>", Redact.text("x-plex-token=abc")); // case-insensitive
assertEquals("no secrets", Redact.text("no secrets"));
// LogTargetTest
assertEquals(new File("/storage/usb0/PlexProbe/probe-20261201-090000.txt"), LogTarget.pick(Arrays.asList("/storage/usb0/PlexProbe"), new File("/f"), "20261201-090000"));
assertEquals(new File("/f/probe-s.txt"), LogTarget.pick(Collections.<String>emptyList(), new File("/f"), "s"));
assertEquals(new File("/f/probe-s.txt"), LogTarget.pick(null, new File("/f"), "s"));
// StepRunnerTest (ProbeLog over a StringWriter with a fixed Clock)
assertEquals("PASS 42", runner.run("2a", () -> "42"));
assertEquals("FAIL SSLHandshakeException: boom", runner.run("2b", () -> { throw new javax.net.ssl.SSLHandshakeException("boom"); }));
assertTrue(out.toString().contains("[2b] FAIL SSLHandshakeException: boom"));
assertEquals("FAIL IOException: url?X-Plex-Token=<redacted>", runner.run("3", () -> { throw new IOException("url?X-Plex-Token=secret"); }));
```

- [ ] **Step 2:** Run `./gradlew :app:testReleaseUnitTest`. Expected: FAIL (classes missing).
- [ ] **Step 3:** Implement the four classes with the signatures above (regex redaction for `X-Plex-Token` in query/header form and `"authToken":"..."`, case-insensitive).
- [ ] **Step 4:** Run the tests. Expected: PASS.
- [ ] **Step 5:** Commit `probe: log, redaction, step runner`.

### Task 3: Plex request building and parsing (pure Java)

**Files:**
- Create: `probe/app/src/main/java/dev/amc2002/plexprobe/plex/PlexHeaders.java`, `Pin.java`, `Server.java`, `Connection.java`, `Connections.java`, `Preset.java`, `Transcode.java`
- Test: `probe/app/src/test/java/dev/amc2002/plexprobe/plex/PinTest.java`, `ConnectionsTest.java`, `TranscodeTest.java`, `PlexHeadersTest.java`

**Interfaces:**
- Consumes: nothing from earlier tasks.
- Produces:
  - `static Map<String,String> PlexHeaders.build(String clientId, String tokenOrNull)` (Global Constraints header set; no `X-Plex-Token` key when token is null).
  - `Pin` fields `long id; String code; String authToken /*null until claimed*/; long expiresAtMillis`; `static Pin Pin.parse(JSONObject o)` reading `id`, `code`, `authToken`, `expiresAt` (ISO-8601 UTC); `boolean isExpired(long nowMillis)`. Endpoints used by Task 6: create `POST https://plex.tv/api/v2/pins` (no `strong`, so the code works at plex.tv/link), poll `GET https://plex.tv/api/v2/pins/{id}`.
  - `Connection` fields `String uri; boolean local; boolean relay; String protocol`; `Server` fields `String name; String clientIdentifier; String accessToken; boolean owned; List<Connection> connections`; `static List<Server> Connections.parseResources(JSONArray a)` keeping entries whose `provides` contains `server`; `static List<Connection> Connections.rank(List<Connection> c)` order: remote non-relay https, remote non-relay http, local, relay last. Resources endpoint for Task 6: `GET https://plex.tv/api/v2/resources?includeHttps=1&includeRelay=1`.
  - `enum Preset { P720_4000("1280x720",4000,100), P480_2500("720x480",2500,100); final String resolution; final int kbps; final int quality; }`
  - `static String Transcode.profileExtra(int kbps)` = `add-settings(DirectPlayStreamSelection=true)+add-limitation(scope=videoCodec&scopeName=*&type=upperBound&name=video.bitrate&value=<kbps>&replace=true)+add-transcode-target(type=videoProfile&context=streaming&protocol=hls&container=mpegts&videoCodec=h264&audioCodec=aac)`.
  - `static String Transcode.url(String base, String endpoint, String ratingKey, Preset p, String session, long offsetMs, Map<String,String> headers)` where endpoint is `/video/:/transcode/universal/start.m3u8` or `/video/:/transcode/universal/decision`; query params (all URL-encoded): `hasMDE=1`, `path=/library/metadata/<ratingKey>`, `mediaIndex=0`, `partIndex=0`, `protocol=hls`, `fastSeek=1`, `directPlay=0`, `directStream=0`, `directStreamAudio=0`, `subtitles=none`, `videoResolution=<p.resolution>`, `videoQuality=<p.quality>`, `session=<session>`, `offset=<offsetMs/1000>`, `X-Plex-Client-Profile-Extra=<profileExtra(p.kbps)>`, plus every header from `headers` as a query param (players cannot add headers to HLS segment requests).

- [ ] **Step 1: Write the failing tests**

```java
// PinTest
Pin p = Pin.parse(new JSONObject("{\"id\":7,\"code\":\"K7Q2\",\"authToken\":null,\"expiresAt\":\"2026-12-01T09:10:00Z\"}"));
assertEquals(7, p.id); assertEquals("K7Q2", p.code); assertNull(p.authToken);
assertFalse(p.isExpired(Instant.parse("2026-12-01T09:09:59Z").toEpochMilli()));
assertTrue(p.isExpired(Instant.parse("2026-12-01T09:10:00Z").toEpochMilli()));
assertEquals("tok", Pin.parse(new JSONObject("{\"id\":7,\"code\":\"K7Q2\",\"authToken\":\"tok\",\"expiresAt\":\"2026-12-01T09:10:00Z\"}")).authToken);
// ConnectionsTest: resources JSON with one server having local http, remote https, relay https, and one player (no "server" in provides)
List<Server> s = Connections.parseResources(arr);
assertEquals(1, s.size());
List<Connection> r = Connections.rank(s.get(0).connections);
assertFalse(r.get(0).local); assertFalse(r.get(0).relay); assertEquals("https", r.get(0).protocol);
assertTrue(r.get(r.size() - 1).relay);
// relay-only server (Review Focus 5)
assertEquals(1, Connections.rank(relayOnly).size()); assertTrue(Connections.rank(relayOnly).get(0).relay);
// TranscodeTest
String u = Transcode.url("https://1-2-3-4.abc.plex.direct:32400", "/video/:/transcode/universal/start.m3u8", "123", Preset.P480_2500, "sess", 90500, PlexHeaders.build("cid", "tok"));
assertTrue(u.startsWith("https://1-2-3-4.abc.plex.direct:32400/video/:/transcode/universal/start.m3u8?"));
assertTrue(u.contains("path=%2Flibrary%2Fmetadata%2F123"));
assertTrue(u.contains("videoResolution=720x480"));
assertTrue(u.contains("videoQuality=100"));
assertTrue(u.contains("offset=90"));
assertTrue(u.contains("directPlay=0"));
assertTrue(u.contains("value%3D2500"));
assertTrue(u.contains("X-Plex-Token=tok"));
// PlexHeadersTest
assertFalse(PlexHeaders.build("cid", null).containsKey("X-Plex-Token"));
assertEquals("EV6 Plex Probe", PlexHeaders.build("cid", null).get("X-Plex-Product"));
```

- [ ] **Step 2:** Run tests. Expected: FAIL.
- [ ] **Step 3:** Implement the classes (org.json for parsing; `java.net.URLEncoder` UTF-8; date parse with `SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'")` in UTC since `java.time` is not on API 19).
- [ ] **Step 4:** Run tests. Expected: PASS. (`Instant` is used only in tests, on the PC JVM.)
- [ ] **Step 5:** Commit `probe: Plex request building and parsing`.

### Task 4: HTTP with two TLS modes and a bundled CA set

**Files:**
- Create: `probe/app/src/main/java/dev/amc2002/plexprobe/net/PemCerts.java`, `Http.java`, `Tls12SocketFactory.java`
- Create: `probe/app/src/main/assets/cacert.pem` (from `https://curl.se/ca/cacert.pem`; record date and SHA-256 in `probe/README.md`)
- Test: `probe/app/src/test/java/dev/amc2002/plexprobe/net/PemCertsTest.java`

**Interfaces:**
- Produces: `static List<X509Certificate> PemCerts.load(InputStream in)`; `enum Http.Mode { SYSTEM, TLS12_BUNDLED }`; `static Http.Response Http.request(String method, String url, Map<String,String> headers, Http.Mode m)` with `int code; String body; long millis`, timeouts connect 10 s / read 20 s, no response cache; `static void Http.installDefault(Http.Mode m, Context c)` which sets `HttpsURLConnection.setDefaultSSLSocketFactory` (so Media3's `DefaultHttpDataSource` uses the same mode).

- [ ] **Step 1: Write the failing test**

```java
List<X509Certificate> certs = PemCerts.load(new FileInputStream("src/main/assets/cacert.pem"));
assertTrue(certs.size() > 100);
assertTrue(certs.stream().anyMatch(c -> c.getSubjectX500Principal().getName().contains("ISRG Root X1")));
```

- [ ] **Step 2:** Download `cacert.pem` into assets; run test. Expected: FAIL (no `PemCerts`).
- [ ] **Step 3:** Implement `PemCerts.load` (split BEGIN/END blocks, `CertificateFactory.getInstance("X.509")`), `Tls12SocketFactory` (wraps an `SSLContext` "TLSv1.2" initialised with a KeyStore built from `PemCerts.load(assets/cacert.pem)`, and calls `setEnabledProtocols(new String[]{"TLSv1.2"})` on every socket), and `Http` (plain `HttpURLConnection`, `setUseCaches(false)`; SYSTEM mode uses defaults).
- [ ] **Step 4:** Run test. Expected: PASS.
- [ ] **Step 5:** Commit `probe: HTTP with system and TLS 1.2 + bundled CA modes`.

### Task 5: Probe screen, device/storage/network steps (spec tests 1, 2, 7)

**Files:**
- Create: `probe/app/src/main/java/dev/amc2002/plexprobe/ProbeActivity.java` (replace Task 1's), `probe/app/src/main/java/dev/amc2002/plexprobe/steps/DeviceSteps.java`, `probe/app/src/main/java/dev/amc2002/plexprobe/util/Sizes.java`, `probe/app/src/main/res/layout/probe.xml`
- Test: `probe/app/src/test/java/dev/amc2002/plexprobe/util/SizesTest.java`

**Interfaces:**
- Consumes: `ProbeLog`, `LogTarget`, `StepRunner` (Task 2); `Http` (Task 4); `HmgApi` from `hmgapi-client.jar` (`HmgApi.connect()`, `api.usbFolders()`, `HmgApi.homeWifi()`).
- Produces: `static long Sizes.dirBytes(File dir)` (recursive, 0 for missing); `ProbeActivity` holds one `ProbeLog` opened at start via `LogTarget.pick(api.usbFolders(), getFilesDir(), stamp)` and shows the log path at the top; a vertical list of large buttons (min 96 px tall) numbered as below, each appending its PASS/FAIL line to an on-screen text area. Later tasks add buttons through `ProbeActivity.addStep(String label, Step s)`.

- [ ] **Step 1: Write the failing test**

```java
File d = tmp.newFolder(); Files.write(new File(d, "a").toPath(), new byte[1000]);
File sub = new File(d, "s"); sub.mkdir(); Files.write(new File(sub, "b").toPath(), new byte[24]);
assertEquals(1024, Sizes.dirBytes(d));
assertEquals(0, Sizes.dirBytes(new File(d, "missing")));
```

- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement `Sizes.dirBytes`. **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Implement buttons (each logs via `StepRunner`):
  - `1 Device`: `Build.MODEL`, `Build.DISPLAY`, `Build.VERSION.SDK_INT`, `Build.CPU_ABI`; `StatFs("/data")` free/total MB; `ActivityManager.MemoryInfo` avail/total MB (total via `/proc/meminfo` MemTotal on API 19), `getMemoryClass()`, `Runtime.maxMemory()`; H.264 decoders from `MediaCodecList` (name + max supported size if available). Never `Build.SERIAL`.
  - `2 Network`: `HmgApi.homeWifi()` JSON (state/rssi only); `GET https://plex.tv/` in SYSTEM mode, then in TLS12_BUNDLED mode; log HTTP code + ms, or FAIL line per mode.
  - `7 App data size`: `Sizes.dirBytes(new File(getApplicationInfo().dataDir))` and `getCacheDir()`; log both in KB. (He presses it before and after playback.)
- [ ] **Step 6:** Build + `check-apk.sh`. Expected: OK. Commit `probe: device, network and data-size steps`.

### Task 6: Sign-in by link code and server pick (spec tests 3, 8 part 1)

**Files:**
- Create: `probe/app/src/main/java/dev/amc2002/plexprobe/steps/SignInSteps.java`
- Modify: `ProbeActivity.java` (register steps)

**Interfaces:**
- Consumes: `Pin`, `PlexHeaders`, `Connections`, `Server`, `Connection` (Task 3); `Http` (Task 4); `StepRunner` (Task 2).
- Produces (stored in the probe's SharedPreferences `probe`): `clientId` (UUID, created once), `token`, `serverBase` (chosen connection URI), `serverToken` (the server's `accessToken`), `serverKind` (`local`/`remote`/`relay`). Read by Task 7.

- [ ] **Step 1:** `3 Sign in`: uses the TLS mode that passed in step 2 (prefer SYSTEM if both passed; store as `tlsMode` and call `Http.installDefault`). POST pin; show "Go to plex.tv/link and enter <CODE>" in 72 sp text; poll every 2 s; when `isExpired`, create a new pin and show the new code (Review Focus 4); on `authToken` store `token`, log `PASS signed in` (never the token).
- [ ] **Step 2:** `8a Servers`: GET resources with the token; for each owned server log name and each connection as `kind protocol host latency-ms`, where host is the URI's host for remote and relay connections and the literal `lan` for local ones (never a token); try connections in `Connections.rank` order with `GET <uri>/identity` (5 s timeout); store the first that answers as `serverBase` + `serverKind`; log the pick.
- [ ] **Step 3:** Build, `check-apk.sh`, run unit tests (all still PASS). Commit `probe: link-code sign-in and server pick`.

### Task 7: Playback steps: title pick, Media3, built-in player, transcode decision (spec tests 4, 5, 8 part 2)

**Files:**
- Create: `probe/app/src/main/java/dev/amc2002/plexprobe/play/PlaybackStats.java`, `CpuSample.java`, `TitlePickActivity.java`, `Media3Activity.java`, `MediaPlayerActivity.java`
- Modify: `AndroidManifest.xml` (activities, landscape, fullscreen), `ProbeActivity.java`
- Test: `probe/app/src/test/java/dev/amc2002/plexprobe/play/PlaybackStatsTest.java`, `CpuSampleTest.java`

**Interfaces:**
- Consumes: Task 3 `Transcode`, `Preset`, `PlexHeaders`; Task 6 prefs; Task 2 `ProbeLog`.
- Produces: `static CpuSample CpuSample.parse(String procSelfStat, String procStatCpuLine)` with fields `long procTicks` (utime+stime, fields 14+15) and `long totalTicks` (sum of the `cpu` line); `static double CpuSample.percent(CpuSample a, CpuSample b)` = `100.0 * (b.procTicks - a.procTicks) / (b.totalTicks - a.totalTicks)`; `PlaybackStats` with `void started(long ms)`, `void firstFrame(long ms)`, `void rebuffer()`, `void dropped(int n)`, `void error(String e)`, `String summary()` = `ttff=<ms> rebuffers=<n> dropped=<n> errors=<n>[: <first error>]` (ttff `-` when no frame).

- [ ] **Step 1: Write the failing tests**

```java
CpuSample a = CpuSample.parse("1 (x) S 0 0 0 0 0 0 0 0 0 0 100 50 0 0", "cpu  1000 0 1000 8000 0 0 0 0 0 0");
CpuSample b = CpuSample.parse("1 (x) S 0 0 0 0 0 0 0 0 0 0 200 100 0 0", "cpu  1500 0 1500 9000 0 0 0 0 0 0");
assertEquals(150, b.procTicks - a.procTicks); assertEquals(2000, b.totalTicks - a.totalTicks);
assertEquals(7.5, CpuSample.percent(a, b), 0.001);
PlaybackStats s = new PlaybackStats(); s.started(1000); s.firstFrame(3400); s.rebuffer(); s.dropped(3); s.dropped(2);
assertEquals("ttff=2400 rebuffers=1 dropped=5 errors=0", s.summary());
PlaybackStats e = new PlaybackStats(); e.started(0); e.error("Source error"); e.error("x");
assertEquals("ttff=- rebuffers=0 dropped=0 errors=2: Source error", e.summary());
```

- [ ] **Step 2:** Run. Expected: FAIL. **Step 3:** Implement. **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** `4a Pick title`: `TitlePickActivity` lists `GET <serverBase>/library/onDeck` items, then the first 50 of each movie section (`/library/sections` then `/library/sections/<key>/all?X-Plex-Container-Start=0&X-Plex-Container-Size=50`), each row `title  (videoResolution of Media[0], videoCodec)`; tap stores `ratingKey` + title in prefs. He should pick one 4K title if any exist (spec section 5).
- [ ] **Step 6:** `8b Decision`: for each preset, GET `Transcode.url(..., "/video/:/transcode/universal/decision", ...)`; log `generalDecisionCode`, `generalDecisionText` and the video stream `decision` from the response (JSON), plus `serverKind`.
- [ ] **Step 7:** `4b Media3 720p` and `4c Media3 480p`: `Media3Activity` plays `Transcode.url(start.m3u8, preset, new session UUID, offset 0)` in a `SurfaceView` with `HlsMediaSource`; `DefaultLoadControl` buffer min 15 s / max 30 s, no cache; listeners feed `PlaybackStats` (`onRenderedFirstFrame`, `STATE_BUFFERING` after first frame = rebuffer, `onDroppedVideoFrames`, `onPlayerError`); CPU sampled at first frame and 60 s later; after 60 s of playback stop, release, `GET <serverBase>/video/:/transcode/universal/stop?session=<session>`, log `media3 <preset> <summary> cpu=<pct>%`. Sets `FLAG_FULLSCREEN` and `FLAG_KEEP_SCREEN_ON`.
- [ ] **Step 8:** `5 Built-in player 720p`: `MediaPlayerActivity` uses `VideoView.setVideoURI` with the same URL; first frame via `MEDIA_INFO_VIDEO_RENDERING_START`; rebuffer via `MEDIA_INFO_BUFFERING_START`; errors via `OnErrorListener` (`what/extra`); same 60 s, stop, log `builtin P720_4000 <summary>`.
- [ ] **Step 9:** Every activity's `onPause` and `onDestroy` log `lifecycle <Activity> pause|destroy` (flushed), so step 6 (shift out of P) leaves evidence in the log.
- [ ] **Step 10:** Build, `check-apk.sh`, tests PASS. Commit `probe: playback steps and stats`.

### Task 8: Mod package, stick, README

**Files:**
- Create: `probe/mod/plex-probe/mod.json`, icons (`icon.png`, `icon_night.png`, `icon_disabled.png`, `icon_disabled_night.png`), `probe/tools/make_icons.py` (adapted from `hmgapi-eqengine-tile/tools/make_icons.py`; glyph = a play triangle inside a rounded screen outline), `probe/tools/build.sh` (adapted from `hmgapi-eqengine-tile/tools/build.sh`), `probe/tools/make_zip.py` (copy of the EQ tile's)

**Interfaces:**
- Consumes: Task 1 APK path; SDK `lib/hmgapi-engine.jar`; author key.
- Produces: `probe/dist/hmgapi-plex-probe-0.1.0/` (stick folder: `HMGAPI/updates/plex-probe-0.1.0.zip`, `README.txt`), copied to `<local path>`.

- [ ] **Step 1:** `mod.json`:

```json
{
  "id": "plex-probe", "name": "Plex Probe (test)", "version": "0.1.0", "hmgapi": ">=1.1.0",
  "authors": ["amc2002"], "license": "AGPL-3.0",
  "description": "Throwaway test for the EV6 Plex player: measures storage, network, Plex sign-in and video playback, and writes a report to the USB stick. Remove after the test.",
  "apps": [{ "apk": "app/PlexProbe.apk", "package": "dev.amc2002.plexprobe" }],
  "wifi": { "home": true },
  "not_while_driving": ["dev.amc2002.plexprobe"],
  "usb": ["PlexProbe"],
  "provides": { "launcher": [{ "id": "plexprobe", "title": "Plex Probe", "package": "dev.amc2002.plexprobe", "class": ".ProbeActivity",
    "icon": "icon.png", "icon_night": "icon_night.png", "icon_disabled": "icon_disabled.png", "icon_disabled_night": "icon_disabled_night.png" }] }
}
```

- [ ] **Step 2:** `build.sh <sdk> <key>`: (1) `gradlew :app:assembleRelease` + `check-apk.sh`; (2) copy the APK to `mod/plex-probe/app/PlexProbe.apk` in the work copy; (3) the EQ tile's steps: JSON + icon check, sign, pack, verify against the key UUID, engine `usb-scan` with `HMGAPI_PRODUCT=CVEV.USA.0000.V015.012.260507` must report `"status": "new"` and `"id": "plex-probe"`; (4) write README.txt (Step 3) with the zip's SHA-256 and the UUID; print `done: <stick>`.
- [ ] **Step 3:** README.txt text (plain, numbered): install (HMGAPI folder to stick root, HMG-API app > check USB updates > install "Plex Probe (test)", confirm author key UUID, restart if asked); before running: car in P (Utility mode), hotspot on, HMG-API Connect now with no time limit; leave the stick in; press buttons in order 1, 2, 7, 3 (enter code at plex.tv/link on the phone), 8a, 4a (pick a 4K title if there is one), 8b, 4b, 4c, 5, 7 again; step 6 = with the probe open, foot on brake, shift to R or D (car stationary), note whether the car closed the probe, shift back to P; then remove the stick and bring the `PlexProbe` folder's newest `probe-*.txt` back. Remove afterwards: HMG-API app > Mods > Plex Probe (test) > Uninstall. Note that the log has no password, token, VIN or location.
- [ ] **Step 4:** Run `sh probe/tools/build.sh "<SDK>" "<key>"`. Expected: all steps print, `done:` path. Copy the stick folder to `<local path>`.
- [ ] **Step 5:** Commit `probe: HMG-API mod package and stick` (stick output stays in gitignored `dist/`).
