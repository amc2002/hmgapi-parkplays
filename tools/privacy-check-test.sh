#!/bin/sh
# Checks tools/privacy-check.sh: a clean folder passes; each planted personal detail fails, naming its file.
#   sh tools/privacy-check-test.sh      (prints one ok/FAIL line per check; exit 0 when all pass)
HERE=$(cd "$(dirname "$0")" && pwd)
CHECK=$HERE/privacy-check.sh
FAILS=0
ok() { echo "ok   $1"; }
bad() { echo "FAIL $1"; FAILS=$((FAILS + 1)); }
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT

clean() {
    rm -rf "$T/repo"; mkdir -p "$T/repo/docs"
    # documentation examples and look-alikes that must pass
    printf '%s\n' 'Server at 203.0.113.5, relay 198.51.100.7, LAN 192.168.100.20 and 10.0.0.2, loopback 127.0.0.1.' \
        'Host abc.plex.direct; fake id 1-2-3-4.0123456789abcdef0123456789abcdef.plex.direct.' \
        'Versions 0.13.0, AGP 8.7.3, build CVEV.USA.0000.V015.012.260507, 1280x720 at 4000kbps.' \
        'X-Plex-Token=<redacted> and X-Plex-Token=abcDEF123 in a test.' \
        'IPv6 examples 2001:db8::1 and fe80::1, a method reference Foo::add, a time 22:31:36.670.' > "$T/repo/docs/notes.md"
}

expect_pass() {
    if sh "$CHECK" "$T/repo" >/dev/null 2>&1; then ok "$1"; else bad "$1"; fi
}
# expect_fail <name> <file> <text>: plant <text> in <file>; the check must fail and name that file
expect_fail() {
    clean
    printf '%s\n' "$3" > "$T/repo/$2"
    OUT=$(sh "$CHECK" "$T/repo" 2>&1)
    if [ $? -ne 0 ] && printf '%s\n' "$OUT" | grep -q "$2"; then ok "$1"; else bad "$1"; fi
}

clean
expect_pass "a folder with only documentation examples passes"
# (each planted value is split in this source, like the name below, so the check never flags this file)
expect_fail "a Windows path with backslashes fails" a.md 'C:\Us''ers\someone\Desktop\x'
expect_fail "a Windows path with slashes fails" b.md 'C:/Us''ers/someone/Desktop/x'
expect_fail "a Git Bash path fails" c.sh '/c/Us''ers/someone/x'
expect_fail "a public IP address fails" d.txt 'connect to 198.18.''7.9 now'
expect_fail "another public IP address fails" e.txt 'remote 70.1.''2.3 port 32400'
expect_fail "an IP address ending a sentence fails" n.md 'Server at 70.1.''2.3.'
expect_fail "a public IP right after a LAN one fails" o.md 'LAN 192.168.1.1 70.1.''2.3'
expect_fail "a public IPv6 address fails" p.md 'remote 2600:17''00:ab''cd:12''34::5'
expect_fail "a plex.direct host with a real-looking id fails" f.md 'x 9-9-9-9.6c56be3f332f4c4c''9ebe63ccfc6eef94.plex.direct'
expect_fail "a session link line fails" g.md "Claude-""Session: https://example.invalid/x"
expect_fail "the tester's first name fails" h.java "// asked by Aar""on"
expect_fail "the Windows user name fails" i.md "adc""lo"
expect_fail "a private work folder name fails" l.md 'SDK at Desktop\scratch''pad\sdk'
expect_fail "the personal notes folder fails" m.md 'see personal/ev''6/mods/x.md'
expect_fail "a 20-character token fails" j.md 'X-Plex-Token=AbCdEfGhIj''KlMnOpQrSt'
expect_fail "a private key block fails" k.pem "-----BEG""IN PRIVATE KEY-----"
# in a git repository the commit messages are read too
clean
( cd "$T/repo" && git init -q && git add -A && git -c user.name=t -c user.email=t@example.invalid commit -q -m "clean commit" )
expect_pass "a git repository with a clean commit passes"
( cd "$T/repo" && printf 'x\n' > x.md && git add -A && git -c user.name=t -c user.email=t@example.invalid commit -q -m "add x

Claude-""Session: https://example.invalid/s" )
if sh "$CHECK" "$T/repo" >/dev/null 2>&1; then bad "a session link in a commit message fails"; else ok "a session link in a commit message fails"; fi
if sh "$CHECK" --files "$T/repo" >/dev/null 2>&1; then ok "--files reads the files only, not the commits"; else bad "--files reads the files only, not the commits"; fi
rm -rf "$T/repo/.git"
# binary files are not read, nor public certificate bundles (fingerprints look like IPv6)
clean; echo 'SHA1 Fingerprint=54:7A:''04:E6:''87:3E:''64:F9' > "$T/repo/cacert.pem"; expect_pass "a .pem bundle is skipped by the address rules"
clean; printf '\211PNG 70.1.''2.3' > "$T/repo/pic.png"; expect_pass "an image is skipped"

if [ "$FAILS" -eq 0 ]; then echo "ALL OK"; exit 0; fi
echo "FAILED: $FAILS"; exit 1
