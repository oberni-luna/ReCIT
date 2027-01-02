---
issue: 245
status: to-close
wiki: [[book-and-editions]], [[android]], [[0111-sender-of-a-shared-book]], [[0112-book-qr-code]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0111 and 0112.
- The link of a book is `/entity/<uri>?from=<username>&item=<id>`, built in one place. `from` on every book I share; `item` from the Fiche livre only, my first copy to lend and visible to others. A bad parameter is dropped alone. Links to inventaire.io never carry them.
- A list of works shares the selected book, no longer the list's element. A list of authors keeps its link. Old links still open.
- The « Partagé par » card, under the title, for that opening only: photo, name; « Ajouter à mes ami·es » then « Demande envoyée »; friends → the name alone, a tap opens the profile. My own link, unknown name, no network → no card. It waits for the relations' first sync.
- « Montrer le QR code » under « Partager » in the « … » of the Fiche livre: a sheet with the title and the code of that same link, always dark on white. Not in a row's long press.
- The code is drawn with `com.google.zxing:core` (pure Java, no Google services): Android has no built-in encoder.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Sharing from the Fiche livre, the Œuvre and a list of works gives a link with `from=<me>`; from the Fiche livre with a copy to lend, `item=` too.
- Opening such a link shows the card; the same book opened from the inventory does not.
- The QR code, read back in a unit test, holds exactly the shared link. Dark mode: still dark on white.
- Unit tests: building and parsing (bad `from`, bad `item`, both), the card's states, the copy chosen for `item`.

## Implementation

stacked on: wa/243-add-inventory-button-to-book-screen @ 91d16e13, wa/197-add-android-invite-link @ b50ca4ff

- `DeepLink.entity(uri, sender, copyId)` is the one builder of a book's link. Card: `data/user/SenderCardState.kt`, `ui/book/BookSender*.kt`. Copy to lend: `data/inventory/BorrowableCopy.kt`. QR code: `ui/book/qrcode/`.
- New library, `com.google.zxing:core` 3.5.4: it only encodes, the scanner stays on ML Kit.
- The list's selected book shares `/entity/…?from=`; an author keeps `/lists/…/element/…`.
- A malformed query no longer stops a link from opening, whatever its type.
- Divergences from iOS: the card waits for a relations sync completed since launch, no card while it fails; the QR sheet has neither title bar nor close button.
- Doubts to check on screen: the QR sheet above the link dialog; a release build (R8) with ZXing.
- Build: `:app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 862 tests.

## Review

Round `validation`, 2027-01-02. Three minor findings, all fixed.

- 🟡 [correctness] Two fast taps on « Ajouter à mes ami·es » could send the friend request twice → `UserRepository.requestRelation` ignores a request already under way.
- 🟡 [correctness] A relations sync that had completed was forgotten once a later one failed, so the card did not show → `SyncStatus` keeps the domains completed since launch, tested.
- 🟡 [style] Two imports out of order in `BookScreen.kt` → moved.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
