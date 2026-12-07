#!/bin/sh
# Check a Plex Player APK: API 19 / target 19, our package, v1-verifiable signature; print the dex count.
#   sh tools/check-apk.sh <apk>      (exit 0 and "OK" when it passes)
set -e
APK=${1:?usage: check-apk.sh <apk>}
. "$(dirname "$0")/env.sh"
need ANDROID_HOME
SDK=$ANDROID_HOME
BT=$SDK/build-tools/36.0.0
fail() { echo "check-apk: $*" >&2; exit 1; }
[ -f "$APK" ] || fail "no such file: $APK"
B=$("$BT/aapt2" dump badging "$APK" 2>/dev/null) || fail "aapt2 could not read the APK"
echo "$B" | grep -q "package: name='dev.amc2002.parkplay'" || fail "wrong package"
echo "$B" | grep -q "^minSdkVersion:'19'" || fail "minSdk is not 19"
echo "$B" | grep -q "^targetSdkVersion:'19'" || fail "targetSdk is not 19"
"$BT/apksigner.bat" verify --min-sdk-version 19 "$APK" >/dev/null 2>&1 || "$BT/apksigner" verify --min-sdk-version 19 "$APK" >/dev/null 2>&1 || fail "signature does not verify for API 19"
# 0.14.0: release builds carry the ParkPlays app key, never the debug key (updates must keep one signer)
CERTS=$("$BT/apksigner.bat" verify --print-certs "$APK" 2>/dev/null || "$BT/apksigner" verify --print-certs "$APK" 2>/dev/null)
echo "$CERTS" | grep -q "certificate DN: CN=ParkPlays\s*$" || fail "signed with another key, not the ParkPlays app key: $(echo "$CERTS" | grep 'DN:' | head -1)"
# Python's zipfile, not unzip: unzip is not on every Windows shell (missing 2026-12-02).
PY=python3; $PY -c "import sys" 2>/dev/null || PY=python
APKW=$APK; command -v cygpath >/dev/null 2>&1 && APKW=$(cygpath -w "$APK")
DEX=$($PY -c "import re,sys,zipfile; print(sum(1 for n in zipfile.ZipFile(sys.argv[1]).namelist() if re.fullmatch(r'classes[0-9]*\.dex', n)))" "$APKW")
echo "dex files: $DEX"
echo "size: $(wc -c < "$APK") bytes"
echo OK
