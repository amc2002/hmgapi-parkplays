#!/bin/sh
# Checks tools/stick-readme.sh: the public stick README, and test notes only on request.
#   sh tools/stick-readme-test.sh      (one ok/FAIL line per check; exit 0 when all pass)
HERE=$(cd "$(dirname "$0")" && pwd)
FAILS=0
ok() { echo "ok   $1"; }
bad() { echo "FAIL $1"; FAILS=$((FAILS + 1)); }
check() { name=$1; shift; if "$@" >/dev/null 2>&1; then ok "$name"; else bad "$name"; fi; }
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
SHA=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef
UUID=e3264f78-8e52-846d-8ed6-28e59cd5f68a

sh "$HERE/stick-readme.sh" "$T/public.txt" parkplays 9.9.9 parkplays-9.9.9 "$SHA" "$UUID"
check "the public README is written" test -s "$T/public.txt"
check "...names the package, its SHA-256 and the Mod UUID" sh -c 'grep -q "HMGAPI/updates/parkplays-9.9.9.zip" "$1" && grep -q "$2" "$1" && grep -q "$3" "$1"' _ "$T/public.txt" "$SHA" "$UUID"
check "...has no test-round notes" sh -c '! grep -q "FOR THIS TEST" "$1"' _ "$T/public.txt"
check "...does not speak to the tester" sh -c '! grep -q -i -e "your other mods" -e "formerly" "$1"' _ "$T/public.txt"
check "...opens with the gotchas, before INSTALL" sh -c 'b=$(grep -n "^BEFORE YOU START" "$1" | cut -d: -f1); i=$(grep -n "^INSTALL" "$1" | cut -d: -f1); [ -n "$b" ] && [ -n "$i" ] && [ "$b" -lt "$i" ]' _ "$T/public.txt"
check "...says where to report problems" grep -q "github.com/amc2002/hmgapi-parkplays/issues" "$T/public.txt"
check "...describes the 0.12.0 quality rules (8 s), not the old 10 s" sh -c 'grep -q "8 seconds" "$1" && ! grep -q "10 seconds in one go" "$1"' _ "$T/public.txt"
check "...tells 0.13.0 users to uninstall first (new app key from 0.14.0)" grep -q "0.13.0 or earlier" "$T/public.txt"
check "...keeps every line at 78 characters or fewer" sh -c '! awk "length > 78" "$1" | grep -q .' _ "$T/public.txt"

printf 'FOR THIS TEST, PLEASE NOTE\n1. Something to check.\n' > "$T/notes.txt"
sh "$HERE/stick-readme.sh" "$T/test.txt" parkplays 9.9.9 parkplays-9.9.9 "$SHA" "$UUID" --test-notes "$T/notes.txt"
check "with --test-notes, the notes are added" grep -q "1. Something to check." "$T/test.txt"
check "...after the public text" sh -c 'n=$(grep -n "^FOR THIS TEST" "$1" | cut -d: -f1); i=$(grep -n "^INSTALL" "$1" | cut -d: -f1); [ "$n" -gt "$i" ]' _ "$T/test.txt"
printf 'x%.0s' $(seq 1 90) > "$T/long.txt"
check "notes longer than 78 characters are refused" sh -c '! sh "$1" "$2" parkplays 9.9.9 p "$3" "$4" --test-notes "$5"' _ "$HERE/stick-readme.sh" "$T/x.txt" "$SHA" "$UUID" "$T/long.txt"

if [ "$FAILS" -eq 0 ]; then echo "ALL OK"; exit 0; fi
echo "FAILED: $FAILS"; exit 1
