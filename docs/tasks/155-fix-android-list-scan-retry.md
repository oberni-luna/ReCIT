---
issue: 155
status: todo
wiki: [[lists]], [[android]], [[0078-book-row-names-three-authors]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Two small gaps.
- Port of iOS #146 (`docs/tasks/146-*`): a lookup that failed or timed out in the list scanner says « Introuvable pour l'instant » with a round « Réessayer », instead of « introuvable » for good.
- Port of iOS 0078: a book row names three authors at most, then « et N autres ». The row may take two lines, no longer one cut by an ellipsis.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- No network while scanning into a list → « Introuvable pour l'instant » and « Réessayer », which looks the same barcode up again. A barcode inventaire.io does not know keeps its message.
- 3 authors → three names. 4 → « A, B, C et 1 autre ». 101 → « … et 98 autres ».
- Unit tests: the scan session's states, the authors' line at 0, 1, 3, 4 and 101.

## Implementation

## Review

## Verification

## Feedback
