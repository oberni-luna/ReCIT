---
issue: 248
status: to-close
wiki: [[network]], [[android]], [[0109-network-count]], [[0110-network-header-counts]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS #202, #203, #204 and #206; task files in `docs/tasks/`.
- Under Réseau's title, « 1 236 livres • 17 listes », same rule as iOS `NetworkCount`: each reader once, me not counted as a member, a stranger's list left out, no line when nothing to count.
- « Ami·es • N » and « Mes groupes • N » in the sections' headers; no number during the first sync.
- The « + » offers the actions of the segment on screen, as iOS #203.
- The section to find or invite a friend under Ami·es, as iOS #204; it reuses the invite share of #197.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- The count shows under the title on the three segments and follows an add, a delete, a new friend.
- Headers count the rows under them; not during the first sync.
- The « + » of each segment offers the entries iOS offers there.
- Unit tests on the count: friend in two groups once, me left out, member without a count, stranger's list, zero, before the sync.

## Implementation

stacked on: wa/197-add-android-invite-link @ b50ca4ff

- Count: `ui/network/NetworkCount.kt` (pure), shown through `RecitTopBar`'s new `subtitle`. Menus: `NetworkAddMenu.kt`. Headers: « Ami·es • N », « Mes groupes • N ».
- « Trouver un groupe » reads « Rejoindre un groupe » everywhere (`network_join_group`), as iOS #203.
- Keys removed from `values/`: `groups_find`, `groups_mine`, `network_add_friend`. #244 holds their English: whichever lands second deletes them from `values-en/`, or `TranslationsTest` fails.
- Divergences from iOS: groups are in memory, so at launch the count leaves their members out until they load, then jumps; the empty states are left to #250.
- Doubts to check on screen: the subtitle at the largest font size; the title moving when the count first arrives.
- Build: `:app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 836 tests.

## Review

Round `validation`, 2027-01-02. Two minor findings, both fixed.

- 🟡 [elegance] `NetworkViewModel.myUsername` rebuilt what `UserRepository.myUsername` exposes → it reads the repository's.
- 🟡 [style] One KDoc line not re-wrapped → re-wrapped.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
