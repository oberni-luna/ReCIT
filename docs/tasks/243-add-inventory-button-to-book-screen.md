---
issue: 243
status: to-close
wiki: [[book-and-editions]], [[android]], [[0107-add-to-inventory-from-the-book-screen]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0107. The Fiche livre shows a full-width primary « Ajouter à l'inventaire » after the header and the summary when neither I nor anyone in the store has this edition. Same write as the « … » menu (`BookActions.addToInventory`), not optimistic: the button spins, then the copy and « Dans mon inventaire » appear. The snackbar reads « Ajouté à ton inventaire ». Another edition of the work held by a friend does not hide the button.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- An edition nobody I know has → the button, under the summary. I or a friend has it → no button.
- While the copies are still being read, the button does not flash.
- Tap → spinner, then the button goes and « Dans mon inventaire » shows. A failure keeps the button and says so.
- Unit test on the rule that shows it.

## Implementation

- Rule: `data/inventory/BookAdditionRule.kt`. Section: `ui/book/BookAddToInventorySection.kt`, tag `e2e.book.addToInventory.cta`.
- One add, `BookActions.addToInventory(editionUri, messenger, resources)`, for the « … » menu, a row's long press and the button. `InventoryRepository.addBook` ignores a second call while the first runs or when I already hold a copy.
- No flash: `EditionOwnership` carries the edition it was read for, and the button waits for my inventory's first sync, or its failure.
- e2e: `addToInventory()` waits for « Partager » before tapping the menu line, the button having the same text. Compiled, not run.
- Divergences from iOS: the server is not asked first whether I already hold a copy (0114), so a copy missing from Room can be duplicated; the menu still offers the add during a first sync; a copy whose owner is not in the store does not hide the button.
- Build: `:app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 829 tests.

## Review

- Round `validation`, one verifier, four lenses: two findings, fixed, re-verified clean.
- 🟠 correctness: after a successful add the button could show its label again before it went. `BookViewModel.copies` reads the copies again when an add ends.
- 🟡 style: `BookAdditionButton` has its own file.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
