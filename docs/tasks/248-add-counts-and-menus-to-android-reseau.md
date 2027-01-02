---
issue: 248
status: todo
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

## Review

## Verification

## Feedback
