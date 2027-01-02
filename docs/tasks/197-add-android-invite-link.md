---
issue: 197
status: to-close
wiki: [[network]], [[android]], [[0108-personal-invite-link]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0108 and of #205's entry.
- `DeepLink.Invite(username)`: parsed from `https://link.exlibris.lunabee.ovh/invite/<u>` and `exlibris://invite/<u>`, nothing else under `exlibris://`. `url` stays https. On inventaire.io the path is `/users/<u>`.
- Manifest: `/invite/` joins the App Link prefixes; `exlibris` scheme, host `invite`, in an intent-filter of its own without `autoVerify`.
- No Play Install Referrer: the download page's two steps carry the invitation, as on iOS. Adding it would be a library and a server change for one tap saved.
- The link opens the profile, then the Feuille d'invitation, only when the relation is none or otherRequested, decided once the relations have synced. My own link opens the Profil.
- « Ajouter à mes ami·es » goes through the existing relation write (ask, or accept when they had asked).
- « Ajouter des ami·es lecteur·ices » ends, in every state, on « Pas encore sur inventaire.io ? » with « Inviter un·e ami·e »: the share sheet with my invite link and the subject « Rejoins-moi sur Ex-libris ». Absent while my user is unknown.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- `/invite/<u>` and `exlibris://invite/<u>` open the profile of <u> with the sheet over it: photo, « <u> t'a invité·e sur Ex-libris », « Vous verrez chacun·e les livres de l'autre. », « Ajouter à mes ami·es ».
- Already friends, or already asked → the profile alone. Swiping the sheet down sends nothing.
- Signed out → the link waits for sign-in, and the sheet for the relations' sync.
- `/users/<u>` opens no sheet. `exlibris://` with anything but `invite` is refused.
- « Ajouter des ami·es » shows « Inviter un·e ami·e » at rest, with results and without.
- Unit tests: parsing of both forms, the inventaire.io path, the rule deciding the sheet.

## Implementation

- `DeepLink.Invite` (https and `exlibris://invite/`), manifest prefix and scheme, `TabRouter` keeps the invitation until the relations have synced. Sheet: `ui/network/InvitationSheet.kt`.
- Reused by later tasks: `RelationActions.befriend(user, onAccepted)` and `inviteLinkSharing(username)` in `ShareLink.kt`.
- Wording: iOS's current sentence, « Chacun·e verra les livres de l'autre. », not the older one quoted in the criteria.
- Divergences from iOS: the sheet waits for a community sync completed in this launch (Android does not persist that marker), which comes after the étagères and the inventory, so it can be late on a cold start; no sheet while that sync fails. The screen's title stays « Ajouter des ami·es ».
- Doubt to check on screen: a link opened while the Profil is up, the sheet must rise above the link dialog.
- Build: `:app:assembleDebug :app:testDebugUnitTest` green, 829 tests.

## Review

- Round `validation`, one verifier, four lenses: one finding, fixed, re-verified clean.
- 🟡 correctness: an unreadable `exlibris://invite/…` was queued as a waiting link, so the welcome screen asked to sign in for nothing and a valid waiting link was lost. `MainActivity.receive` queues only what `DeepLink.parse` reads.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
