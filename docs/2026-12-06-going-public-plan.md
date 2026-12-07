# ParkPlays going public: implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or
> superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** ParkPlays 0.14.0 (server addresses masked in its log, signed with its own app key, built from source free of
personal details) ready to publish as the public repo `amc2002/hmgapi-parkplays`, with an early-adopter README whose
gotchas come first.

**Architecture:** All changes are made in the private repo (`<private repo>`) and must pass a
privacy check there. The public repo is then created from `git archive` of that tree as one fresh commit (Task 8), only
after the tester's short car check of the exact release package (Task 7) and his OK.

**Tech Stack:** Java 8 language level, Android Gradle Plugin 8.7.3 / Gradle 8.9 wrapper (`player/tools/gw.sh`), JUnit 4,
POSIX sh scripts run with Git Bash, Python 3, HMG-API mod SDK 1.1.0, `gh` CLI.

**Spec:** `docs/2026-12-06-going-public.md` (approved 2026-12-06).

## Global Constraints
- Public repo name `amc2002/hmgapi-parkplays`; one fresh first commit; the private repo stays as the archive.
- License AGPL-3.0: `LICENSE` = byte copy of `the LICENSE of amc2002/hmgapi-qipad-star` (md5 52c1c4edece978c7f18988b5098debe6).
- Version 0.14.0, versionCode 17 (build.gradle, BuildInfo.VERSION, mod.json, PlexHeadersTest).
- App key: `parkplays-app.jks`, PKCS12, alias `parkplays`, outside the repo. Its path and password reach the build only
  through `PARKPLAYS_KEYSTORE` and `PARKPLAYS_KEYSTORE_PASSWORD`; never read, printed or written to a file by the agent.
- Never committed: tokens, IP addresses (except the documentation examples `1-2-3-4`, `203-0-113-5`, `203.0.113.5`),
  plex.direct hosts other than those examples, logs, keys, session-link lines. Public commits end with the
  Co-Authored-By line only.
- The tester's first name never appears in a tracked file; "the tester" (or "the owner") replaces it. `amc2002` stays.
- Printable stick README: at most 78 characters per line.
- Never "Plex" in the app's name; "Works with Plex; not affiliated with Plex, Inc." stays.
- Creating the public repo, pushing to it and publishing a release need the tester's explicit OK at that moment.

## Review Focus
- Masking must not hit look-alikes: version strings (`0.13.0`), the head unit build (`CVEV.USA.0000.V015.012.260507`),
  timestamps (`22:31:36.670`), sizes (`1280x720`), bitrates: tested in Task 1.
- Masking must catch every address form in this app's own log lines: plex.direct hosts (IPv4 and IPv6 dash forms),
  `host/1.2.3.4` in exception text, `http://[2001:db8::1]:32400`, LAN addresses: tested in Task 1.
- A release build without the key settings must fail, never fall back to the debug key: checked in Task 2.
- The privacy check must catch Windows paths in both slash styles and a planted IP, and must not trip on the
  documentation examples: tested in Task 4.
- A stick built without `--test-notes` must not contain test-round text: checked in Task 5.

---

### Task 1: Mask server addresses in the log (0.14.0)

**Files:**
- Modify: `player/app/src/main/java/dev/amc2002/parkplay/log/Redact.java`
- Test: `player/app/src/test/java/dev/amc2002/parkplay/log/RedactTest.java`
- Modify: version files (Global Constraints), `CHANGELOG.md` (0.14.0 entry, this task's line)

**Interfaces:**
- Produces: `Redact.text(String) -> String` unchanged in signature; additionally replaces plex.direct hosts with
  `<server>.plex.direct` and IP addresses with `<ip>`. Every log line (DiagLog), error text (Errors) and on-screen error
  (NoInternetView, PlayerActivity banner) already passes through it.

- [ ] **Step 1: Write the failing tests** in `RedactTest`:
  - `plexDirectHostIsMasked`: `"[server] PLEX9 remote 198-51-100-7.0123456789abcdef0123456789abcdef.plex.direct HTTP 200"`
    -> `"[server] PLEX9 remote <server>.plex.direct HTTP 200"`
  - `ipv6PlexDirectHostIsMasked`: `"2001-db8-0-0-0-0-0-1.0123456789abcdef0123456789abcdef.plex.direct"` -> `"<server>.plex.direct"`
  - `ipv4InExceptionIsMasked`: `"failed to connect to <server>.plex.direct/198.51.100.7 (port 32400)"` ->
    `"failed to connect to <server>.plex.direct/<ip> (port 32400)"`
  - `ipv4UrlAndLanAreMasked`: `"http://192.168.1.20:32400/x"` -> `"http://<ip>:32400/x"`
  - `ipv6IsMasked`: `"http://[2001:db8::1]:32400"` -> `"http://[<ip>]:32400"`
  - `lookAlikesAreKept`: each of `"ParkPlays 0.13.0 started"`, `"CVEV.USA.0000.V015.012.260507"`,
    `"22:31:36.670 [load] 1470KB in 2958ms"`, `"1280x720 4000kbps"`, `"avc1.64001F"` is returned unchanged.
  - `tokenAndHostTogether`: `"https://198-51-100-7.0123456789abcdef0123456789abcdef.plex.direct:32400/x?X-Plex-Token=abc"`
    -> `"https://<server>.plex.direct:32400/x?X-Plex-Token=<redacted>"`
- [ ] **Step 2: Run** `sh player/tools/gw.sh testDebugUnitTest --tests 'dev.amc2002.parkplay.log.RedactTest'`;
  expected: the new tests FAIL, the old ones pass.
- [ ] **Step 3: Implement** in `Redact.text`: after the token patterns, a host pattern
  `(?i)[0-9a-z-]+\.[0-9a-f]{32}\.plex\.direct` -> `<server>.plex.direct`, an IPv4 pattern (four 1-3 digit groups, not
  next to another digit or dot-digit) -> `<ip>`, and an IPv6 pattern that requires `::` or at least three colons between
  hex groups (so `22:31:36` stays) -> `<ip>`.
- [ ] **Step 4: Run** the full suite `sh player/tools/gw.sh testDebugUnitTest`; expected: all pass (198 + new).
- [ ] **Step 5: Commit** `0.14.0: mask server addresses in the log`.

### Task 2: Sign release builds with the app key

**Files:**
- Modify: `player/app/build.gradle` (signingConfigs.release; buildTypes.release uses it)
- Modify: `player/tools/check-apk.sh` (signer check), `player/tools/build.sh` (passes the variables through; message)

**Interfaces:**
- Consumes: environment `PARKPLAYS_KEYSTORE` (path), `PARKPLAYS_KEYSTORE_PASSWORD` (store and key password; PKCS12).
- Produces: `check-apk.sh <apk>` fails unless the signer certificate's subject is `CN=ParkPlays`.

- [ ] **Step 1: Write the failing check:** in `check-apk.sh`, after the verify line, require `apksigner verify
  --print-certs` output to contain `CN=ParkPlays`; run `sh player/tools/build.sh <sdk> <author key>` with the current
  debug signing; expected: FAIL "signed with another key".
- [ ] **Step 2: Implement** `signingConfigs { release { storeFile, storePassword, keyAlias "parkplays", keyPassword } }`
  read from the two variables; when either is missing, a release task fails at execution with
  "release builds need PARKPLAYS_KEYSTORE and PARKPLAYS_KEYSTORE_PASSWORD" (debug builds and unit tests do not need
  them). No fall-back to `signingConfigs.debug`.
- [ ] **Step 3: Verify** without the variables: `build.sh` stops with that message. With them set by the tester in his
  own shell (the agent never sets or echoes the password): `build.sh` passes and `check-apk.sh` prints OK.
- [ ] **Step 4: Commit** `release builds are signed with the ParkPlays app key`.

### Task 3: Machine settings out of the repository

**Files:**
- Create: `player/tools/env.sh` (sourced by the tools), `player/tools/local.env.example`
- Modify: `player/tools/gw.sh`, `build.sh`, `check-apk.sh`, `test-mod.sh`, `player/app/build.gradle`; the same four
  scripts and `build.gradle` under `probe/` (retired: plain environment variables, no local file); `.gitignore`
  (`local.env`)

**Interfaces:**
- Produces: `env.sh` loads `player/tools/local.env` when it exists, then requires `JAVA_HOME` (JDK 17), `ANDROID_HOME`
  and `HMGAPI_SDK`, failing with a message naming the missing one. `build.gradle` reads `HMGAPI_SDK` with no default.

- [ ] **Step 1:** Write the tester's current values into `player/tools/local.env` (gitignored, not committed): the
  portable JDK, the Android SDK and the HMG-API SDK paths currently hard-coded as defaults.
- [ ] **Step 2:** Replace every default path under the tester's user folder with `env.sh`; `git grep -n -i "users/"`
  and `git grep -n -i "users\\\\"` in `player/` and `probe/` print nothing.
- [ ] **Step 3: Verify:** with `local.env` moved aside, `sh player/tools/gw.sh testDebugUnitTest` stops naming
  `JAVA_HOME`; with it back, the full suite passes and `build.sh` passes.
- [ ] **Step 4: Commit** `build settings come from the environment (local.env, not in the repo)`.

### Task 4: Privacy check and scrub

**Files:**
- Create: `tools/privacy-check.sh` (repository root), `tools/privacy-check-test.sh`
- Modify: every tracked file the check flags (the tester's first name in 3 Java comments, 1 test comment and the
  docs; paths in the two 2026-11-30 plans), `docs/maintaining.md` (how to run the check)

**Interfaces:**
- Produces: `sh tools/privacy-check.sh [dir]` (default: the repo) exits 0 and prints `privacy check: OK`, or exits 1
  listing `file:line: reason` for: the tester's first name or Windows user name (written split in the script, as
  `"aar""on"`), Windows user-folder paths in any slash style, IPv4 addresses other than `203.0.113.x`, plex.direct
  hosts other than `1-2-3-4` / `203-0-113-5`, session links, `X-Plex-Token=` followed by a value other than
  `<redacted>` or a placeholder, `-----BEGIN` key blocks. Binary files are skipped by name (images, jars).

- [ ] **Step 1: Write the failing test** `tools/privacy-check-test.sh`: copies a clean fixture to a temp dir, expects
  OK; then plants one file per pattern (user-folder paths in each slash style, `198.51.100.7`, a plex.direct host
  with a 32-hex id, a session-link line, the split first name joined) and expects exit 1 naming that file each time;
  the documentation examples alone pass.
- [ ] **Step 2: Run** it; expected FAIL (no script yet).
- [ ] **Step 3: Implement** `tools/privacy-check.sh` (grep -E over `git ls-files` output, or over all files when the
  directory is not a git tree).
- [ ] **Step 4: Run** the test (PASS), then `sh tools/privacy-check.sh` on the repo: it lists the real hits.
- [ ] **Step 5: Scrub** each hit (the tester's first name -> "the tester"; old plan paths -> `<repo>`, `<author key>`,
  `<HMG-API SDK>`, `<JDK 17>`); run until `privacy check: OK`; run the unit tests (still pass).
- [ ] **Step 6: Commit** `privacy check, and the tree scrubbed of personal details`.

### Task 5: Public stick README, test notes on request

**Files:**
- Modify: `player/tools/build.sh` (README text; `--test-notes <file>` option)
- Create: `player/tools/test-notes.txt` (the current run's "FOR THIS TEST, PLEASE NOTE" list, moved out of build.sh)

**Interfaces:**
- Produces: `build.sh <sdk> <author key> [--test-notes <file>]`; the stick README holds install (incl. step 0 for
  0.12.1 or earlier), use, gotchas in short, where to report problems and send `ParkPlays/player-log.txt`, removal;
  with `--test-notes`, the file's text follows under its own heading.

- [ ] **Step 1: Write the failing check** at the end of `build.sh` (its own self-check, like the existing 78-column
  check): without `--test-notes` the README must not contain `FOR THIS TEST`, `your other mods` or `formerly Plex
  Player`; with it, it must contain the file's first line. Run build.sh; expected FAIL.
- [ ] **Step 2: Implement** the README text and the option; keep every line at most 78 characters.
- [ ] **Step 3: Verify** both ways (with and without `--test-notes player/tools/test-notes.txt`): checks pass.
- [ ] **Step 4: Commit** `stick README for the public; test notes only on request`.

### Task 6: Public README, license, screenshots, docs

**Files:**
- Modify: `README.md` (rewritten in the spec's order), `CHANGELOG.md` (0.14.0 complete), `docs/maintaining.md`
  (status/next steps move here; env, key, privacy check, release steps), `docs/car-tests.md` (row 16 pending)
- Create: `LICENSE` (Global Constraints copy)
- Replace: `docs/images/ParkPlay-continue.jpg` and `ParkPlay-shows.jpg` by `docs/images/ParkPlays-home.jpg` and
  `docs/images/ParkPlays-library.jpg`, made from the tester's photos
  `<tester's photos>/20261206_205201.jpg` and `20261206_205226.jpg`, scaled to 1600 px
  wide, JPEG quality 85 (Pillow); `ParkPlay-code.jpg` stays until the tester sends the new sign-in screen.

- [ ] **Step 1:** README per the spec's order; "Before you install" carries every item of the spec's inventory, each
  re-checked against its source at writing time (state the HMG-API Home Wi-Fi status as found then). Install text
  points to the GitHub release; issues invite `player-log.txt` (server addresses are masked from 0.14.0).
- [ ] **Step 2:** LICENSE, images, CHANGELOG, maintaining.md as listed; README's License section says AGPL-3.0.
- [ ] **Step 3: Verify:** `sh tools/privacy-check.sh` OK; every relative link in README.md resolves to a tracked file;
  `grep -c "Plex Pass" README.md` >= 1 and the README has no dated "Status" table.
- [ ] **Step 4: Commit** `README for early adopters; AGPL-3.0 LICENSE; new screenshots`.

### Task 7: Release build and the tester's car check

- [ ] **Step 1:** The tester sets `PARKPLAYS_KEYSTORE` and `PARKPLAYS_KEYSTORE_PASSWORD` in his own shell and runs
  `sh player/tools/build.sh <HMG-API SDK> <author key>` (no test notes). Agent checks: build OK, `check-apk.sh` OK
  (signer `CN=ParkPlays`), privacy check OK, unit tests pass, `test-mod.sh` OK. Record the zip's SHA-256.
- [ ] **Step 2:** Stick on F: replaces 0.13.0; the tester uninstalls 0.13.0 first (different app key), installs
  0.14.0, signs in, plays one title, uses Exit. Agent reads `ParkPlays/player-log.txt`: no crash, and no IP address or
  plex.direct host in it (`grep -E` for both prints nothing).
- [ ] **Step 3:** Row 16 in car-tests.md; archive the log next to runs 1-15; commit `car run 16 (0.14.0)`; push the
  private repo with the tester's OK.

### Task 8: Publish (only with the tester's OK)

- [ ] **Step 1:** `git archive` the private master into a new folder `<public repo folder>`;
  `git init`; one commit `ParkPlays 0.14.0` (Co-Authored-By line only); run `sh tools/privacy-check.sh` there: OK.
- [ ] **Step 2 (OK needed):** `gh repo create amc2002/hmgapi-parkplays --public` with the private repo's description;
  push; Issues on; topics.
- [ ] **Step 3 (OK needed):** release `v0.14.0`: the signed zip from Task 7 (same SHA-256), the stick layout, the Mod
  UUID, the gotchas link. Download the asset back and compare its SHA-256.
- [ ] **Step 4:** Private repo README gets a line pointing to the public repo; memory notes updated.
