#!/bin/sh
# Build, sign and check the ParkPlays HMG-API mod, and write a stick folder.
#   sh tools/build.sh <sdk dir> <key file> [--test-notes <file>]
# <sdk dir> = unpacked hmgapi-mod-sdk-<version> (holds lib/hmgapi-engine.jar). <key file> = the author key,
# kept OUTSIDE this repository (its .pub must sit beside it). Needs JDK 17 (tools/gw.sh finds it) and Python 3.
# Checks: the APK (tools/check-apk.sh, GET_TASKS present), the signed package verifies against the key's UUID, and
# HMG-API's own engine reads the stick as an installable mod. Prints progress, then the UUID and the stick folder.
# The stick README is for anyone installing (tools/stick-readme.sh); --test-notes adds a test round's checklist
# (tools/test-notes.txt).
set -e
SDK=${1:?usage: build.sh <sdk dir> <key file>}
KEY=${2:?usage: build.sh <sdk dir> <key file>}
NOTES=
if [ "${3:-}" = "--test-notes" ]; then NOTES=${4:?--test-notes needs a file}; fi
ROOT=$(cd "$(dirname "$0")/.." && pwd)
ID=parkplays
APK_OUT=$ROOT/app/build/outputs/apk/release/app-release.apk
. "$ROOT/tools/env.sh"
need ANDROID_HOME
BT=$ANDROID_HOME/build-tools/36.0.0
np() { if command -v cygpath >/dev/null 2>&1; then cygpath -w "$1"; else printf '%s\n' "$1"; fi; }
die() { echo "build.sh: $*" >&2; exit 1; }
# the app key (0.14.0): set by the person building, in their own shell; never written to any file here
[ -n "${PARKPLAYS_KEYSTORE:-}" ] && [ -n "${PARKPLAYS_KEYSTORE_PASSWORD:-}" ] || die "set PARKPLAYS_KEYSTORE and PARKPLAYS_KEYSTORE_PASSWORD (the ParkPlays app key) first"
[ -f "$PARKPLAYS_KEYSTORE" ] || die "PARKPLAYS_KEYSTORE is not a file"

JAR=$SDK/lib/hmgapi-engine.jar
[ -f "$JAR" ] || die "no lib/hmgapi-engine.jar under $SDK"
[ -f "$KEY" ] && [ -f "$KEY.pub" ] || die "key or key.pub missing: $KEY"
case "$(cd "$(dirname "$KEY")" && pwd)/" in "$(cd "$ROOT/.." && pwd)"/*) die "the signing key must be kept outside the repository";; esac
use_jdk
PY=python3; $PY -c "import sys" 2>/dev/null || PY=python
VERSION=$($PY -c "import json,sys; print(json.load(open(sys.argv[1]))['version'])" "$(np "$ROOT/mod/$ID/mod.json")")

WORK=$ROOT/dist/.work
# The package file and stick folder carry the app's name (HMG-API reads the mod id from inside the zip)
PKG=parkplays-$VERSION
STICK=$ROOT/dist/$PKG
rm -rf "$WORK" "$STICK"; mkdir -p "$WORK" "$STICK/HMGAPI/updates" "$STICK/ParkPlays"
: > "$STICK/ParkPlays/.keep"

echo "1/6 build the app and check it"
HMGAPI_SDK=$(np "$SDK") sh "$ROOT/tools/gw.sh" -q :app:assembleRelease
sh "$ROOT/tools/check-apk.sh" "$APK_OUT"
"$BT/aapt2" dump permissions "$APK_OUT" | grep -q "android.permission.GET_TASKS" || die "APK lacks GET_TASKS (every close crashes on this head unit)"

echo "2/6 mod.json is valid JSON, names its pictures, app, service and folder"
$PY - "$(np "$ROOT/mod/$ID/mod.json")" "$(np "$ROOT/mod/$ID")" <<'EOF'
import json, os, sys
m = json.load(open(sys.argv[1], encoding="utf-8"))
for e in m["provides"]["launcher"]:
    for k in ("icon", "icon_night", "icon_disabled", "icon_disabled_night"):
        f = os.path.join(sys.argv[2], e[k])
        assert os.path.isfile(f) and os.path.getsize(f) < 256 * 1024, f
assert m["apps"][0]["apk"] == "app/ParkPlay.apk", m["apps"]
assert m["apps"][0]["package"] in m["not_while_driving"], "app must be closed while driving"
assert any(s["script"] == "svc/export.sh" for s in m["services"]), "export service missing"
assert "ParkPlays" in m["usb"]
EOF
java -cp "$(np "$JAR")" hmgapi.engine.ScriptCheck "$(np "$SDK/unit-commands.txt")" "$(np "$ROOT/mod/$ID")" >/dev/null || die "a script uses a command the head unit lacks"

echo "3/6 put the app in the mod and sign"
cp -r "$ROOT/mod/$ID" "$WORK/$ID"
mkdir -p "$WORK/$ID/app"
cp "$APK_OUT" "$WORK/$ID/app/ParkPlay.apk"
java -cp "$(np "$JAR")" hmgapi.engine.Signing sign "$(np "$WORK/$ID")" "$(np "$KEY")" >/dev/null

echo "4/6 pack and verify the package against the key's UUID"
$PY "$(np "$ROOT/tools/make_zip.py")" "$(np "$WORK/$ID")" "$(np "$WORK/$ID-$VERSION.zip")"
$PY -m zipfile -e "$(np "$WORK/$ID-$VERSION.zip")" "$(np "$WORK/check")"
UUID=$(java -cp "$(np "$JAR")" hmgapi.engine.Signing uuid "$(np "$KEY.pub")" | tr -d '\r')
RESULT=$(java -cp "$(np "$JAR")" hmgapi.engine.Signing verify "$(np "$WORK/check")" "$UUID") || die "did not verify: $RESULT"
cp "$WORK/$ID-$VERSION.zip" "$STICK/HMGAPI/updates/$PKG.zip"

echo "5/6 HMG-API's engine reads the stick as an installable mod"
mkdir -p "$WORK/root"
SCAN=$(HMGAPI_HOST=1 HMGAPI_ROOT="$(np "$WORK/root")" HMGAPI_USB_DIRS="$(np "$STICK")" \
    HMGAPI_PRODUCT=CVEV.USA.0000.V015.012.260507 java -cp "$(np "$JAR")" hmgapi.engine.Engine usb-scan 2>&1)
printf '%s\n' "$SCAN" | grep -q '"status": "new"' || die "engine did not read it as new: $SCAN"
printf '%s\n' "$SCAN" | grep -q "\"id\": \"$ID\"" || die "engine did not name $ID: $SCAN"

echo "6/6 README"
SHA=$($PY -c "import hashlib,sys; print(hashlib.sha256(open(sys.argv[1],'rb').read()).hexdigest())" "$(np "$STICK/HMGAPI/updates/$PKG.zip")")
if [ -n "$NOTES" ]; then
    sh "$ROOT/tools/stick-readme.sh" "$STICK/README.txt" "$ID" "$VERSION" "$PKG" "$SHA" "$UUID" --test-notes "$NOTES"
else
    sh "$ROOT/tools/stick-readme.sh" "$STICK/README.txt" "$ID" "$VERSION" "$PKG" "$SHA" "$UUID"
fi
rm -rf "$WORK"
echo "UUID $UUID"
echo "done: $STICK"
