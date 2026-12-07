#!/bin/sh
# Check a Plex Probe APK: API 19 / target 19, our package, v1-verifiable signature; print the dex count.
#   sh tools/check-apk.sh <apk>      (exit 0 and "OK" when it passes)
set -e
APK=${1:?usage: check-apk.sh <apk>}
SDK=${ANDROID_HOME:?set ANDROID_HOME to the Android SDK}
BT=$SDK/build-tools/36.0.0
fail() { echo "check-apk: $*" >&2; exit 1; }
[ -f "$APK" ] || fail "no such file: $APK"
B=$("$BT/aapt2" dump badging "$APK" 2>/dev/null) || fail "aapt2 could not read the APK"
echo "$B" | grep -q "package: name='dev.amc2002.plexprobe'" || fail "wrong package"
echo "$B" | grep -q "^minSdkVersion:'19'" || fail "minSdk is not 19"
echo "$B" | grep -q "^targetSdkVersion:'19'" || fail "targetSdk is not 19"
"$BT/apksigner.bat" verify --min-sdk-version 19 "$APK" >/dev/null 2>&1 || "$BT/apksigner" verify --min-sdk-version 19 "$APK" >/dev/null 2>&1 || fail "signature does not verify for API 19"
DEX=$(unzip -l "$APK" | grep -c 'classes[0-9]*\.dex$')
echo "dex files: $DEX"
echo "size: $(wc -c < "$APK") bytes"
echo OK
