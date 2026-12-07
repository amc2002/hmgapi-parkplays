# Stay signed in, Exit, and a real Sign out (design, approved 2026-12-02)

## Why
Every car run so far ended with a tap on **Sign out**, because it looked like the only way to leave the app, so
every start asked for a new plex.tv/link code. The tester wants to choose whether the sign-in is kept on the head unit,
on the mod's HMG-API page, with a note that keeping it is a slight security risk.

A check of the account's devices on plex.tv (2026-12-02, after run 10's sign-out) showed "EV6 Plex Player" still
listed as an authorized device: today's Sign out only deletes the token on the head unit and tells plex.tv nothing.

## Goals
- An HMG-API setting **Stay signed in**, off by default, with the security note in its description.
- An **Exit** button, so leaving the app is not the same as signing out.
- **Sign out** that also cancels the token on plex.tv, and says in the log whether that worked.

Non-goals: encrypting the saved token (anything with root on the unit could read it anyway; the setting is the
answer), changing the link-code sign-in itself.

## Approaches
- **A. HMG-API `settings.json` toggle, read with `HmgApi.connect().settings()` (chosen).** The tester asked for it on
  the HMG-API screen; `hmgapi-client.jar` (already a dependency, unused) lets an ordinary app read its own mod's
  settings (HMG-API `docs/mod-reference.md`, "Talking to HMG-API from your app or service").
- B. A switch inside the app: rejected, the tester asked for the HMG-API screen.
- C. The root export service copies the setting to a file the app reads: rejected, A needs no root.

## Behavior
- `settings.json` (new in the mod): key `stay_signed_in`, `toggle`, default `false`, title "Stay signed in".
  Description (shown on the HMG-API page): "Keeps your Plex sign-in saved on the head unit, so you don't need a new
  code each time. A slight security risk: anything with root access to the head unit could read it. When this is off,
  Sign out and Exit delete the sign-in, and it is never saved."
- **Off:** the account and server tokens are kept in memory only, never written to storage. The sign-in lasts while
  the app runs (Maps and back is fine) and ends at Exit, Sign out, or when the app is closed by the system.
- **On:** saved as today. Exit keeps it.
- Read at every app start (Home). HMG-API not reachable, or the setting missing: treated as **off** (the safe side),
  logged.
- Switching **on -> off**: at the next start a saved sign-in moves into memory and is deleted from storage (no new code
  needed until the app closes). **off -> on**: at the next start the sign-in in memory, if any, is saved.
- **Sign out** (both modes): `DELETE https://plex.tv/api/v2/users/signout` with the account token (python-plexapi's
  `MyPlexAccount.signout`, documented there as invalidating the token), then `GET https://plex.tv/api/v2/user` with the
  same token: 401 = cancelled. Log both statuses. Then forget the sign-in locally. If there is no network, forget it
  locally and log "not cancelled on plex.tv (offline)".
- **Exit** (top bar, next to Sign out): closes the app. With the setting off it first does the full Sign out above
  (my call: otherwise an Exit would leave a token that works on plex.tv but that no one on the car can cancel).
- Version 0.11.0.

## Left to the builder
Where the in-memory store lives (one process-wide holder behind `Settings`), button order and wording in the top bar,
log wording beyond the statuses above.

## Known limit
If the system closes the app with the setting off (no Exit), the token is gone from the car but still valid on
plex.tv. It was never saved, so nothing on the unit can read it later. The account's device list on plex.tv can still
remove "EV6 Plex Player".

## Car test (run 11)
1. Setting off (default). Sign in, play, go to Maps and back: no new code.
2. Exit, open the app again: asks for a code. Log shows the sign-out statuses (expect 401 on the check).
3. Setting on. Sign in, Exit, open again: no code. Restart the head unit, open: no code.
4. Sign out: log shows the plex.tv statuses; the next start asks for a code.
5. Setting on -> off with a saved sign-in: next start keeps working without a code; after Exit, a code.

## Sign-in screen (added 2026-12-03, approved: "fold it into 0.11.0")
The code screen was two lines of text and "looks REALLY basic". New layout on the 1920x720 screen, same dark style
and cream accent (no Plex logo or colours: the app is not Plex's):
- Top: the app's own launcher icon (the mod's `icon_night.png`, made for dark backgrounds) and "Plex Player".
- Left: "Sign in with your phone" and three numbered steps: 1 Open plex.tv/link (the address in the accent colour),
  2 Enter the code on the right, 3 This screen continues by itself.
- Right: the code, one character per rounded tile; under it a spinner and "Waiting for you...". Before the code
  arrives the right side says "Connecting to Plex..."; after it, "Finding your Plex server...", both with the spinner.
- Bottom: one line with the Stay signed in setting: on -> "you won't need a code next time"; off -> where to change it.
Not included: a QR code (would need a library, and plex.tv/link pre-filling the code is unverified).
