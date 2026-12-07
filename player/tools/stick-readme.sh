#!/bin/sh
# Write the stick's README.txt (called by build.sh; tested by stick-readme-test.sh).
#   sh tools/stick-readme.sh <out> <mod id> <version> <package name> <sha256> <mod uuid> [--test-notes <file>]
# The text is for anyone installing ParkPlays. With --test-notes, that file's text follows it (a test round's
# checklist). Every line stays at 78 characters or fewer, so the sheet prints.
set -e
OUT=$1; ID=$2; VERSION=$3; PKG=$4; SHA=$5; UUID=$6
NOTES=
[ "${7:-}" = "--test-notes" ] && NOTES=${8:?--test-notes needs a file}
if [ -n "$NOTES" ]; then
    [ -f "$NOTES" ] || { echo "stick-readme: no such file: $NOTES" >&2; exit 1; }
    if awk 'length > 78 { bad = 1 } END { exit !bad }' "$NOTES"; then
        echo "stick-readme: $NOTES has lines over 78 characters" >&2; exit 1
    fi
fi

cat > "$OUT" <<EOF
ParkPlays for Plex ($ID $VERSION) - HMG-API mod
================================================
Plays your Plex library on the head unit while parked.
Works with Plex. Not affiliated with Plex, Inc.

Package: HMGAPI/updates/$PKG.zip  (do not unzip it)
SHA-256: $SHA
Author key (Mod UUID): $UUID

BEFORE YOU START
- Needs HMG-API 1.1.0 or newer, and NEMESIS for the Wi-Fi. Tested only on a
  2023 US Kia EV6, head unit software CVEV.USA.0000.V015.012.260507.
- Parked only: the car closes the app when it leaves P.
- Internet comes from your phone's hotspot, with the PHONE's own Wi-Fi OFF
  (with both on, video can freeze). The head unit joins the hotspot through
  NEMESIS Manager > WiFi, not HMG-API's Connect now.
- Joining Wi-Fi keeps wireless Android Auto off until the head unit
  restarts. Exit offers to bring it back: through Bounce Connection if it is
  installed (a few seconds), else HMG-API's Restart unit.
- Your Plex server needs remote access, and Plex requires Plex Pass or
  Remote Watch Pass for remote playback. The server converts every title to
  720p or 480p for this app, so it must be able to transcode.
- Data: 720p high is about 4 Mb/s, roughly 1.8 GB an hour on your phone.
- Dolby Vision profile 5 files can't be converted; the server says why.
- No subtitles or audio-track choice yet.
- The car's media screen may open over the app once, at the first sign-in.
Full list and details: https://github.com/amc2002/hmgapi-parkplays

INSTALL
1. Copy BOTH folders, HMGAPI and ParkPlays, to the top level of a USB stick
   (FAT32 or exFAT). The empty ParkPlays folder receives the diagnostics log.
2. Plug it in, open the HMG-API app, check for USB updates, and install
   "ParkPlays". Confirm the author key if asked (the Mod UUID above).
3. If the app asks to apply changes or to restart, do so.
4. A "ParkPlays" tile appears in the all-apps menu.
Updating from 0.13.0 or earlier: uninstall that first (HMG-API app > Mods >
ParkPlays > Uninstall); it was signed with another app key.

USE
- Car on, in P (Utility mode is fine), phone hotspot joined as above.
- Open ParkPlays. First time: a code appears; on your phone go to
  plex.tv/link and enter it. The app then finds your server and shows
  Continue Watching.
- Tap a title to play. Tap the picture to show the controls: Pause/Play,
  -10 s, +30 s, the seek bar, Quality (720p high / 720p standard /
  480p high / 480p standard), Sync, Back. Seeking and quality changes
  restart the stream at that point, so expect a few seconds of loading.
- "Quality" at the top of the home screen sets the default for new titles.
- LIBRARIES: under the top bar there is one button per movie or TV library.
  A library opens as a poster grid, 60 at a time; "Load more" at the bottom
  shows the next 60. Tap a show to see its seasons along the top and the
  episodes below. A cream dot marks episodes you have not finished; watched
  ones are dimmed, and ones you started have a bar.
- AUTOMATIC QUALITY: the player steps down once (720p -> 480p high ->
  480p standard) and shows "Quality lowered to ..." when the picture waits
  8 seconds in one go after it appeared (5 seconds after a first drop), when
  a start or seek waits 15 seconds, when 3 pieces of video in a row load
  slower than they play, or after 3 stalls within 2 minutes. It never steps
  back up by itself; use the Quality button for that.
- SYNC: tap "Sync" to line the picture up with the sound. Each tap moves
  50 ms, minus first: 0, -50 ... -300, then +300 ... +50, back to 0.
  Minus shows the picture later. It is remembered for every title.
- EXIT (top bar, and on the code screen) closes the app. SIGN OUT forgets
  your sign-in on the head unit and cancels it at plex.tv.
- STAY SIGNED IN (HMG-API app > Mods > ParkPlays): off at first. On: no new
  code after Exit or a restart (anything with root access to the head unit
  could read the saved sign-in).
- Leaving the app keeps the radio silent until something else plays.

PROBLEMS
Report them at https://github.com/amc2002/hmgapi-parkplays/issues and
attach ParkPlays/player-log.txt from the stick (leave the stick in for
10 seconds after closing the app). The log hides your Plex sign-in and your
server's address, but it lists what you played.

REMOVE
HMG-API app > Mods > ParkPlays > Uninstall.
EOF
if [ -n "$NOTES" ]; then
    printf '\n' >> "$OUT"
    cat "$NOTES" >> "$OUT"
fi
if awk 'length > 78 { bad = 1 } END { exit !bad }' "$OUT"; then
    echo "stick-readme: a line in the README is over 78 characters" >&2; exit 1
fi
