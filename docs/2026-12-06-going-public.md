# ParkPlays: going public (design, approved by the tester 2026-12-06)

## Why
The tester has used ParkPlays across 15 car runs and judges it good enough for other people once car run 15 (0.13.0)
passes. It goes public for **early adopters**: Gen5W head-unit owners who already run, or are willing to run, HMG-API
and NEMESIS. They need to know, before installing, every condition and surprise the tester learned the hard way.

## Goals
- A public GitHub repository, **`amc2002/hmgapi-parkplays`** (the tester's name for it), with the app, its HMG-API mod,
  the build and test tools, and the docs.
- A README written for early adopters, with **every gotcha up front**, before screenshots, install steps or history.
- A first public release with the signed mod package and the steps to install it from a USB stick.
- Nothing personal that the tester did not clear goes public (see "What is public").

Non-goals: an announcement post (the tester announces it; a draft can be a follow-up); new features; renaming the
Android package (stays `dev.amc2002.parkplay`, never shown).

Anti-goals: anything personal leaking through old commits; a README that reads as the builder's notebook (dated
status lines, "the owner has Plex Pass", install = run the build script); claims about cars or software builds nobody
has tested.

## Approaches (the tester picked 1, 2026-12-06)
1. **New public repo with one clean first commit** (picked). The current files, after the privacy pass, in a fresh
   repository; the private `amc2002/hmg-parkplay` stays as the full-history archive. No old commit can leak anything.
2. Rewrite the private repo's 76 commits (names, paths, the Claude session link in every message), then make it
   public: more work, and anything missed goes public.
3. An orphan branch in the private repo, then make it public: GitHub can still serve old commits by their ids.

## What is public (tester's calls, 2026-12-06)
- **Public as they are:** `docs/car-tests.md` (all runs), the server's name (PLEX9) and the titles watched; the tester
  does not mind either.
- **New screenshots:** the tester's photos `<tester's photos>/20261206_205201.jpg` (Home: Continue
  Watching and the top bar) and `20261206_205226.jpg` (the Music Films library) replace `ParkPlay-continue.jpg` and
  `ParkPlay-shows.jpg`. The tester will send a new sign-in (code) screen and a new Exit screen; until then the current
  `ParkPlay-code.jpg` stays and the Exit question has no picture.
- **Builder's calls (correctable):**
  - The tester's first name is replaced by "the tester" (or "the owner" where it reads better) in every file; his
    public Qi pad repo never names him either. The GitHub handle `amc2002` stays (it is the repo owner).
  - Windows paths under the tester's user folder (12 files: build scripts' JDK and SDK defaults, two plans) become
    settings the builder supplies (environment variables with a clear error when missing) or neutral examples.
  - The design and plan docs go public too (scrubbed as above): they explain why the app works as it does, and the
    tester cleared the more personal car-test log.
  - `probe/` (the retired phase 0 mod) stays, marked retired: the research and design docs cite its findings.
- Never public, as now: tokens, the server's public IP address and its plex.direct host (never committed; checked in
  all history 2026-12-06), logs, the signing key.

## The README (order matters)
1. Name, one line on what it is, the "Works with Plex; not affiliated with Plex, Inc." line, and the goal line.
2. **"Before you install"**: every gotcha, short, each with what to do about it. Inventory to verify and phrase
   (sources: current README "Using it in the car" and "Known limits", car-tests.md, CHANGELOG):
   - Needs HMG-API 1.1.0 or newer (mod.json) and NEMESIS (for the Wi-Fi). Tested only on a 2023 US Kia EV6, head
     unit software CVEV.USA.0000.V015.012.260507; software 260903 has no HMG-API map yet (HMG-API tracker #448).
   - Parked only: the car closes it when it leaves P.
   - Internet from a phone hotspot, **with the phone's own Wi-Fi off** (car runs 7-8); the head unit joins it through
     NEMESIS Manager > WiFi, not HMG-API's Connect now (car run 1; HMG-API fixes merged for 2.0, not released).
   - Joining Wi-Fi keeps wireless Android Auto off until a restart: Exit offers Bounce Connection (a few seconds) if it
     is installed, else HMG-API's Restart unit.
   - Plex: the server needs remote access, and remote playback needs Plex Pass or Remote Watch Pass (Plex, since
     2025-04-29). ParkPlays plays every title as a 720p or 480p H.264 conversion made by the server (every car run
     so far), so the server must be able to transcode.
   - Data: 720p high is about 4 Mb/s, roughly 1.8 GB per hour on the phone's plan (480p standard about 0.7 GB).
   - Dolby Vision profile 5 files cannot be converted (the server says why).
   - The car's media screen may open over the app once, at the first sign-in after installing.
   - Sound and picture may be slightly out of step on this head unit: Sync shifts it (runs 10-12 settled at -50 to
     -150 ms).
   - (Check each at release time: e.g. whether HMG-API's Home Wi-Fi fixes have shipped, which changes the Wi-Fi line.)
   - No subtitles or audio-track choice yet.
   - Stay signed in (off at first) keeps the sign-in on the head unit; anything with root there could read it.
   - The diagnostics log copied to a USB stick's `ParkPlays/` folder lists what was played (Plex tokens are removed).
3. Screenshots.
4. Install: download the release's package, the USB stick layout, the author key's Mod UUID to confirm, uninstall.
5. Using it (controls, Quality, Sync, Exit, Sign out, Stay signed in).
6. How it handles this head unit, what is tested (a short summary pointing to car-tests.md), build from source,
   repository layout, rules, credits, license.
- Dated status tables and "next steps" written for the builder move out of the README (to maintaining.md or gone).

## License
AGPL-3.0, as `mod.json` already declares and as the tester's public Qi pad repo uses: a `LICENSE` file with the full
text, and the README's License section says so.

## Release
- Version: the version after 0.13.0 (car run 15) that adds the log masking and the app key, built from the public
  source and car-checked as above. Because the app key changes, it installs fresh over nothing: the tester uninstalls
  his test build first, as for 0.13.0.
- GitHub release `v<version>` in the public repo: the signed `parkplays-<version>.zip` (the HMG-API package) and its
  SHA-256, the author key's Mod UUID, and the stick layout (`HMGAPI/updates/<zip>`, optional empty `ParkPlays/`).
- Repo description and topics from the private repo's description (Gen5W, HMG-API mod, tested on a Kia EV6, Works with
  Plex, not affiliated).

## Process and safety
- Prepare in a staging folder from `git archive` of the private master (tracked files only), apply the scrub, and
  run a **privacy check script** (like the Qi pad repo's test.sh check): the tester's first name, his Windows user
  folder, IP address patterns, plex.direct hosts, the server's id, session links, token-looking strings. It fails
  on any hit and stays in the public repo for every later change.
- Builds and tests pass from the staging folder (unit tests, build.sh, test-mod.sh) before anything is pushed.
- Creating the public repo, pushing and publishing the release happen only after car run 15 passes and with the
  tester's OK. Public commits carry the Co-Authored-By line only, no session link.
- Afterwards the public repo is where work continues; the private repo gets a README note pointing to it and stays
  as the archive (builder's call).

## Builder check (2026-12-06): the tester's decisions
- **A dedicated app signing key** replaces the debug key that signed every build so far. The tester creates it with
  keytool (`parkplays-app.jks`, alias `parkplays`, RSA 2048, 100 years, kept outside the repository next to the author
  key, its password never in any file of the repo); `app/build.gradle` signs release builds with it from settings
  supplied outside the repository, and refuses to build a release without them (no silent fall-back to the debug key).
- **The public release is built from the cleaned public source** with that key, and gets one short car check of
  exactly that package before it is published: install (after uninstalling the test build), sign in, play, Exit.
- **Server addresses are masked in the diagnostics log** (a new version; logic test-first): plex.direct hosts and IP
  addresses become a fixed placeholder that keeps the line readable, as Plex tokens already are. GitHub Issues is on,
  and the README invites `player-log.txt` with bug reports.

## Builder check (2026-12-06): calls made
- **The privacy script holds no private value.** It checks generic patterns: any IPv4 address or plex.direct host
  other than the documented examples (`1-2-3-4`, `203-0-113-5`), any user folder path (Windows user-folder paths in either slash style),
  session links, token-looking strings; personal words are written split (`"aar""on"`), as the Qi pad repo's
  test.sh does, so the script never matches or spells them whole. No server id is needed in it.
- **The stick README is written for the public.** `build.sh` writes the public install and use text; the per-run test
  notes ("FOR THIS TEST, PLEASE NOTE") move to a separate file built only when asked for (a test-notes option), so
  the tester's runs keep their checklist. "The same key as your other mods" and "formerly Plex Player" go.

## Left to the builder
README wording and layout within the order above; the exact scrub replacements; the privacy script's form; how the
staging folder becomes the new repo; the release text.
