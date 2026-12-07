#!/bin/sh
# Build, sign and check the plex-probe HMG-API mod, and write a stick folder.
#   sh tools/build.sh <sdk dir> <key file>
# <sdk dir> = unpacked hmgapi-mod-sdk-<version> (holds lib/hmgapi-engine.jar). <key file> = the author key,
# kept OUTSIDE this repository (its .pub must sit beside it). Needs JDK 17 (tools/gw.sh finds it) and Python 3.
# Checks: the APK (tools/check-apk.sh), the signed package verifies against the key's UUID, and HMG-API's own
# engine reads the stick as an installable mod. Prints progress, then the UUID and the stick folder.
# Adapted from hmgapi-eqengine-tile/tools/build.sh.
set -e
SDK=${1:?usage: build.sh <sdk dir> <key file>}
KEY=${2:?usage: build.sh <sdk dir> <key file>}
ROOT=$(cd "$(dirname "$0")/.." && pwd)
ID=plex-probe
APK_OUT=$ROOT/app/build/outputs/apk/release/app-release.apk
np() { if command -v cygpath >/dev/null 2>&1; then cygpath -w "$1"; else printf '%s\n' "$1"; fi; }
die() { echo "build.sh: $*" >&2; exit 1; }

JAR=$SDK/lib/hmgapi-engine.jar
[ -f "$JAR" ] || die "no lib/hmgapi-engine.jar under $SDK"
[ -f "$KEY" ] && [ -f "$KEY.pub" ] || die "key or key.pub missing: $KEY"
case "$(cd "$(dirname "$KEY")" && pwd)/" in "$(cd "$ROOT/.." && pwd)"/*) die "the signing key must be kept outside the repository";; esac
JAVA_HOME=${PROBE_JAVA_HOME:?set PROBE_JAVA_HOME to a JDK 17}; export JAVA_HOME
PATH="$JAVA_HOME/bin:$PATH"; export PATH
PY=python3; $PY -c "import sys" 2>/dev/null || PY=python
VERSION=$($PY -c "import json,sys; print(json.load(open(sys.argv[1]))['version'])" "$(np "$ROOT/mod/$ID/mod.json")")

WORK=$ROOT/dist/.work
STICK=$ROOT/dist/hmgapi-$ID-$VERSION
rm -rf "$WORK" "$STICK"; mkdir -p "$WORK" "$STICK/HMGAPI/updates" "$STICK/PlexProbe"
: > "$STICK/PlexProbe/.keep"

echo "1/6 build the app and check it"
HMGAPI_SDK=$(np "$SDK") sh "$ROOT/tools/gw.sh" -q :app:assembleRelease
sh "$ROOT/tools/check-apk.sh" "$APK_OUT"

echo "2/6 mod.json is valid JSON, names its pictures, and its app path"
$PY - "$(np "$ROOT/mod/$ID/mod.json")" "$(np "$ROOT/mod/$ID")" <<'EOF'
import json, os, sys
m = json.load(open(sys.argv[1], encoding="utf-8"))
for e in m["provides"]["launcher"]:
    for k in ("icon", "icon_night", "icon_disabled", "icon_disabled_night"):
        f = os.path.join(sys.argv[2], e[k])
        assert os.path.isfile(f) and os.path.getsize(f) < 256 * 1024, f
assert m["apps"][0]["apk"] == "app/PlexProbe.apk", m["apps"]
assert m["apps"][0]["package"] in m["not_while_driving"], "app must be closed while driving"
assert any(s["script"] == "svc/export.sh" for s in m["services"]), "export service missing"
assert "PlexProbe" in m["usb"]
EOF

echo "3/6 put the app in the mod and sign"
cp -r "$ROOT/mod/$ID" "$WORK/$ID"
mkdir -p "$WORK/$ID/app"
cp "$APK_OUT" "$WORK/$ID/app/PlexProbe.apk"
java -cp "$(np "$JAR")" hmgapi.engine.Signing sign "$(np "$WORK/$ID")" "$(np "$KEY")" >/dev/null

echo "4/6 pack and verify the package against the key's UUID"
$PY "$(np "$ROOT/tools/make_zip.py")" "$(np "$WORK/$ID")" "$(np "$WORK/$ID-$VERSION.zip")"
$PY -m zipfile -e "$(np "$WORK/$ID-$VERSION.zip")" "$(np "$WORK/check")"
UUID=$(java -cp "$(np "$JAR")" hmgapi.engine.Signing uuid "$(np "$KEY.pub")" | tr -d '\r')
RESULT=$(java -cp "$(np "$JAR")" hmgapi.engine.Signing verify "$(np "$WORK/check")" "$UUID") || die "did not verify: $RESULT"
cp "$WORK/$ID-$VERSION.zip" "$STICK/HMGAPI/updates/$ID-$VERSION.zip"

echo "5/6 HMG-API's engine reads the stick as an installable mod"
mkdir -p "$WORK/root"
SCAN=$(HMGAPI_HOST=1 HMGAPI_ROOT="$(np "$WORK/root")" HMGAPI_USB_DIRS="$(np "$STICK")" \
    HMGAPI_PRODUCT=CVEV.USA.0000.V015.012.260507 java -cp "$(np "$JAR")" hmgapi.engine.Engine usb-scan 2>&1)
printf '%s\n' "$SCAN" | grep -q '"status": "new"' || die "engine did not read it as new: $SCAN"
printf '%s\n' "$SCAN" | grep -q "\"id\": \"$ID\"" || die "engine did not name $ID: $SCAN"

echo "6/6 README"
SHA=$($PY -c "import hashlib,sys; print(hashlib.sha256(open(sys.argv[1],'rb').read()).hexdigest())" "$(np "$STICK/HMGAPI/updates/$ID-$VERSION.zip")")
cat > "$STICK/README.txt" <<EOF
Plex Probe (test) ($ID $VERSION) - HMG-API mod
==============================================
A throwaway test for the EV6 Plex player. It measures the head unit's storage and memory,
the internet connection, Plex sign-in, and video playback, and writes a report to this
USB stick. The report has no password, Plex token, VIN or location in it.

Package: HMGAPI/updates/$ID-$VERSION.zip  (do not unzip it)
SHA-256: $SHA
Author key (Mod UUID): $UUID   (the same key as Qi Pad Star Button and EQ Engine tile)

INSTALL
1. Copy BOTH folders, HMGAPI and PlexProbe, to the top level of a USB stick
   (FAT32 or exFAT). The empty PlexProbe folder is where the report appears.
2. Plug it in, open the HMG-API app, check for USB updates, and install
   "Plex Probe (test)". If it asks to confirm the author key, it should be the
   Mod UUID above.
3. If the app asks to apply changes or to restart, do so.
4. A "Plex Probe" tile appears in the all-apps menu.

BEFORE RUNNING
- Car on, in P (Utility mode is fine). Phone hotspot on.
- Connect the head unit to the hotspot with NEMESIS's Wi-Fi (NEMESIS Manager > WiFi).
  Do NOT use HMG-API's Connect now: it did not work on this car (run 1).
- Leave the USB stick plugged in. The report is kept on the head unit and copied to
  the stick's PlexProbe folder every 10 seconds (the top line of the screen says so).

RUN (open the Plex Probe tile; press the buttons in this order, one at a time,
waiting for each result line before the next). Sign-in, server and title from the
last run are remembered, so 3 and 4a are only needed if a step says so.
 1 Device       -> lists every decoder, one line each (the key test this time)
 2 Network
 8a Servers
 5b Playlist fetch  -> asks the server for the stream with no player involved
 4e Media3 720p safe decoders -> plays about 60 seconds, then closes by itself
 4b Media3 720p -> the run-1 way, for comparison (expected to fail again)
 5 Built-in player 720p
 If 4e played: 4d Media3 720p 10 min safe, then 7 App data size
 If a button says "busy", the previous step is still running: wait for its
 "done:" line. If you leave a playing screen early, that test is recorded as
 interrupted; just press its button again.
 Optional, step 6 (the car closes it): with Plex Probe open, foot on the brake and
 the car standing still, shift to R or D. Note whether the car closed Plex Probe.
 Shift back to P.

AFTER
Wait 10 seconds after the last step, then remove the USB stick and bring back
every probe-*.txt from its PlexProbe folder (crash reports are named probe-crash-*.txt).

REMOVE
HMG-API app > Mods > Plex Probe (test) > Uninstall.
EOF
rm -rf "$WORK"
echo "UUID $UUID"
echo "done: $STICK"
