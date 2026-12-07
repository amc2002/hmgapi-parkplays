# ParkPlays (Gen5W head unit, HMG-API mod)

The app and its HMG-API mod. What it is, the gotchas and how to install: `../README.md`; version history:
`../CHANGELOG.md`; design, plans, car test record and maintenance: `../docs/`.

## Build environment (pinned, same as probe/)
- Gradle 8.9 wrapper, AGP 8.7.3, compileSdk 35, minSdk 19, targetSdk 19, JDK 17
- AndroidX Media3 1.4.1 (last line with API 19), androidx.multidex 2.0.1
- HMG-API mod SDK 1.1.0 (`HMGAPI_SDK`): `lib/hmgapi-client.jar` bundled
- `app/src/main/assets/cacert.pem`: curl.se bundle, Mozilla data 2026-11-05, SHA-256 427c0642...8497285 (as in probe/)
- Machine paths (`PARKPLAYS_JDK`, `ANDROID_HOME`, `HMGAPI_SDK`) in `tools/local.env` (copy `tools/local.env.example`;
  not committed). Release builds also need the app key: `PARKPLAYS_KEYSTORE` and `PARKPLAYS_KEYSTORE_PASSWORD`.

## Build and test
    sh tools/gw.sh testDebugUnitTest
    sh tools/stick-readme-test.sh

## Mod and stick
    sh tools/build.sh <sdk> <author key> [--test-notes tools/test-notes.txt]   # APK + signed mod + stick in dist/
    sh tools/test-mod.sh                                                        # engine plan/apply on a fake head unit
