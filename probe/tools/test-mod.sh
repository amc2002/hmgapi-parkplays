#!/bin/sh
# Off-car test of the plex-probe mod with HMG-API's mod SDK (pattern: HMG-API mods/examples/hello/test.sh):
# HMG-API's engine plans and applies the mod (app, home Wi-Fi, driving restriction, USB folder, vehicle
# readings, launcher tile) on a fake head unit, then removes it again.
#   HMGAPI_SDK=<sdk> sh tools/test-mod.sh      (needs the APK built: tools/gw.sh :app:assembleRelease)
set -e
ROOT=$(cd "$(dirname "$0")/.." && pwd)
APK=$ROOT/app/build/outputs/apk/release/app-release.apk
[ -f "$APK" ] || { echo "test-mod: build the APK first"; exit 1; }
JAVA_HOME=${PROBE_JAVA_HOME:?set PROBE_JAVA_HOME to a JDK 17}; export JAVA_HOME
PATH="$JAVA_HOME/bin:$PATH"; export PATH
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
B=$T/plex-probe
cp -r "$ROOT/mod/plex-probe" "$B"
mkdir -p "$B/app" && cp "$APK" "$B/app/PlexProbe.apk"
R=$T/root
. "${HMGAPI_SDK:?set HMGAPI_SDK to the unpacked mod SDK}/test/lib.sh"
mkdir -p $R/system $R/data/hmgapi/settings
printf 'ro.board.platform=tcc803x\n' > $R/props.txt
install_mod "$B"
eng plan; check "plan" 0 $rc
case "$out" in *WARN*|*warn*|*unknown*|*Unknown*) echo "note: plan says: $out";; esac
eng apply; check "apply" 0 $rc
has "published as on" "1 of 1 mods on" "$out"
has "in the state the app reads" '"plex-probe"' "$(cat $R/data/hmgapi/public/state.json)"
case "$(uname -s)" in
    MINGW*|MSYS*|CYGWIN*)
        # HMG-API 1.1.0's engine fails "remove" on a Windows host for ANY mod (rename onto an existing
        # state/mods-net.txt; same with the eqengine-tile mod), so remove is only checked on Linux.
        echo "skip  remove (engine remove fails on Windows hosts for every mod; checked on Linux only)" ;;
    *)
        eng remove plex-probe; check "remove" 0 $rc
        eng apply; check "... and apply after it" 0 $rc
        check "gone from the mods folder" "" "$(ls $R/data/hmgapi/mods)" ;;
esac
exit $fail
