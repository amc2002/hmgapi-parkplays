# Plex Probe (phase 0 test mod)

Throwaway HMG-API mod that measures what the EV6 Plex player depends on. See `../docs/`.

## Build environment (pinned)
- Gradle 8.9 (wrapper, distribution SHA-256 d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab)
- Android Gradle Plugin 8.7.3, compileSdk 35, minSdk 19, targetSdk 19
- JDK 17 (`PROBE_JAVA_HOME`)
- AndroidX Media3 1.4.1 (last line supporting API 19), androidx.multidex 2.0.1
- HMG-API mod SDK 1.1.0 (`HMGAPI_SDK`): `lib/hmgapi-client.jar` bundled

## Build
    export JAVA_HOME=<jdk17>; ./gradlew :app:assembleRelease
    sh tools/check-apk.sh app/build/outputs/apk/release/app-release.apk

## Bundled CA set
`app/src/main/assets/cacert.pem` from https://curl.se/ca/cacert.pem, Mozilla data as of 2026-11-05, 118 certificates,
SHA-256 427c064216761a1e72a8b30f0d954d08cb6e4435a82091fb865afd20c8497285 (matched curl.se/ca/cacert.pem.sha256 on 2026-11-30).

## Mod, tests, stick
    sh tools/gw.sh :app:testReleaseUnitTest            # unit tests (PC)
    HMGAPI_SDK=<sdk> sh tools/test-mod.sh                # HMG-API engine plan/apply on a fake head unit
    sh tools/build.sh <sdk> <author key>                 # APK + signed mod + stick in dist/
Icons: `python tools/make_icons.py mod/plex-probe` (needs Pillow).
