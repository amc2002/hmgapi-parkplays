#!/bin/sh
# Privacy check before anything is published: no personal detail in the files.
#   sh tools/privacy-check.sh [--files] [dir]   (default: this repository; git-tracked files, or every file outside git)
# In a git repository it also reads every commit's author and message, which go public with the repository; --files
# reads the files only (for the private archive, whose history is never published).
# Prints "file:line: reason" for each hit and exits 1, or prints "privacy check: OK".
# Personal words are written split in this file ("a""b") so the check never flags itself.
COMMITS=1
[ "${1:-}" = "--files" ] && { COMMITS=0; shift; }
DIR=${1:-$(cd "$(dirname "$0")/.." && pwd)}
cd "$DIR" || exit 2
LIST=$(mktemp); HITS=$(mktemp); ADDR=$(mktemp); trap 'rm -f "$LIST" "$HITS" "$ADDR"' EXIT
if [ -e .git ]; then git ls-files > "$LIST"; else find . -type f | sed 's|^\./||' > "$LIST"; fi
# binary files are not read
grep -v -i -E '\.(png|jpe?g|gif|webp|ico|jar|zip|apk|pdf|keystore|jks|p12)$' "$LIST" > "$LIST.t" && mv "$LIST.t" "$LIST"
# the address rules skip certificate bundles (.pem: public data whose fingerprints look like IPv6)
grep -v -i -E '\.pem$' "$LIST" > "$ADDR"

U="Us""ers"
rule() { # rule <reason> <grep options and pattern...>
    reason=$1; shift
    tr '\n' '\0' < "$LIST" | xargs -0 grep -n -I -H "$@" -- 2>/dev/null | sed "s|\$| <- $reason|" >> "$HITS"
}
rule "a person's name" -i -E "aar""on|adc""lo"
rule "a user folder path" -E "[A-Za-z]:[\\\\/]$U[\\\\/]|/[a-z]/$U/"
rule "a private folder name" -i -E "scratch""pad|personal[\\\\/]ev""6|one""drive"
rule "a session link" -F "Claude-""Session"
rule "a Plex token" -E "X-Plex-Token[=:][[:space:]]*[A-Za-z0-9_-]{20,}"
rule "a private key" -E -e "-----BEG""IN [A-Z ]*PRIVATE KEY"
# a plex.direct host with a server's 32-hex id (the documented fake id is allowed)
tr '\n' '\0' < "$LIST" | xargs -0 grep -n -I -H -E "[0-9a-z-]+\.[0-9a-f]{32}\.plex\.direct" -- 2>/dev/null |
    grep -v "0123456789abcdef0123456789abcdef" | sed 's|$| <- a plex.direct host|' >> "$HITS"
# IPv4 addresses outside the documentation, private and loopback ranges
# (the match consumes no neighbour, so an address after another one or before a full stop is still found)
tr '\n' '\0' < "$ADDR" | xargs -0 grep -n -I -H -o -E "([0-9]{1,3}\.){3}[0-9]{1,3}" -- 2>/dev/null |
    awk -F: '{
        ip = $0; sub(/^[^:]*:[^:]*:/, "", ip); gsub(/[^0-9.]/, "", ip)
        n = split(ip, o, ".")
        if (n != 4 || o[1] > 255 || o[2] > 255 || o[3] > 255 || o[4] > 255) next
        if (o[1] == 10 || o[1] == 127 || o[1] == 0) next
        if (o[1] == 192 && o[2] == 168) next
        if (o[1] == 172 && o[2] >= 16 && o[2] <= 31) next
        if (o[1] == 192 && o[2] == 0 && o[3] == 2) next
        if (o[1] == 198 && o[2] == 51 && o[3] == 100) next
        if (o[1] == 203 && o[2] == 0 && o[3] == 113) next
        if (ip == "1.2.3.4") next
        print $1 ":" $2 ": " ip " <- an IP address"
    }' >> "$HITS"
# IPv6 addresses (three or more colons, so times like 22:31:36 stay), outside the documentation range 2001:db8::/32,
# link-local fe80:: and loopback ::1
tr '\n' '\0' < "$ADDR" | xargs -0 grep -n -I -H -o -E "[0-9A-Fa-f]{1,4}(:[0-9A-Fa-f]{0,4}){3,7}" -- 2>/dev/null |
    awk '{
        ip = $0; sub(/^[^:]*:[^:]*:/, "", ip); low = tolower(ip)
        if (low ~ /^2001:db8:/ || low ~ /^fe80:/ || low ~ /^0*:0*:0*:0*:0*:0*:0*:0*1$/) next
        f = $0; sub(/:.*/, "", f); l = $0; sub(/^[^:]*:/, "", l); sub(/:.*/, "", l)
        print f ":" l ": " ip " <- an IPv6 address"
    }' >> "$HITS"
# in a git repository, the commit authors and messages go public too
if [ -e .git ] && [ "$COMMITS" = 1 ]; then
    git log --format='%an %ae%n%B' 2>/dev/null |
        grep -n -i -E "aar""on|adc""lo|Claude-""Session|scratch""pad|one""drive" |
        sed 's|^|commit messages:|; s|$| <- in a commit message or author|' >> "$HITS"
fi

if [ -s "$HITS" ]; then
    sort -u "$HITS"
    echo "privacy check: $(sort -u "$HITS" | wc -l | tr -d ' ') hit(s)" >&2
    exit 1
fi
echo "privacy check: OK"
