#!/system/bin/sh
# Plex Probe report export. hmgapid runs it as root once Android is up and restarts it if it stops.
# The app always writes its report to its own folder on the head unit; every 10 s this copies any new or
# changed probe-*.txt to the stick's PlexProbe folder (hmgapid usb lists that folder only when it exists).
SRC=/data/data/dev.amc2002.plexprobe/files
echo "export started, mod $HMGAPI_MOD"
while true; do
    for d in $(hmgapid usb); do
        for f in "$SRC"/probe-*.txt; do
            [ -f "$f" ] || continue
            n=${f##*/}
            if ! cmp -s "$f" "$d/$n"; then
                cp "$f" "$d/$n" && sync && echo "copied $n to $d"
            fi
        done
    done
    sleep 10
done
