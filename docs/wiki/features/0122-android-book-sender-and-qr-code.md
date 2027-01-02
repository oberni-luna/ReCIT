# Who shared a book, and its QR code, on Android

Closed on 2027-01-02, task [#245](https://github.com/oberni-luna/ReCIT/issues/245),
PR [#261](https://github.com/oberni-luna/ReCIT/pull/261) onto `sprint/android-1-7`.
The Android port of iOS [0111](0111-sender-of-a-shared-book.md) and [0112](0112-book-qr-code.md), on `Recit_Android/`.

## What it does

- **The link of a book says who sends it**: `/entity/<uri>?from=<username>`. From the Fiche livre, `&item=<id>` names my
  copy when I have one to lend that others can see. A bad parameter is dropped alone, and links to inventaire.io never
  carry them.
- **A Liste of works** shares the selected book, no longer the list's element. A Liste of authors keeps its link, and
  old links still open.
- **« Partagé par »** sits under the title of a book opened by such a link, for that opening only: photo and name, and a
  tap opens the profile. Under it, « Ajouter à mes ami·es », then « Demande envoyée ». A friend shows the name alone.
- **No card** for my own link, an unknown name, or without a network.
- **« Montrer le QR code »**, under « Partager » in the « … » of the Fiche livre, opens a sheet with the title and that
  same link as a code. It is always dark on white, since many readers refuse an inverted code. A row's long press does
  not have it.

The `from` of a link proves nothing: anyone can write it. It never changes a relation by itself.

## Technical surface

- `DeepLink.entity(uri, sender, copyId)` is the one builder of a book's link. `borrowableCopy` picks the copy: the
  first by id, to lend, seen by someone other than me.
- `data/user/SenderCardState.kt` decides the card, `ui/book/BookSenderSection.kt` and `BookSenderViewModel.kt` show it.
  `ui/lists/ListElementLink.kt` is the link of a list's element.
- `ui/book/qrcode/`: `QrCode`, `QrCodeView`, `BookQrCodeSheet`. New library, `com.google.zxing:core` 3.5.4, which only
  encodes: the Scanner stays on ML Kit.
- From the review: `UserRepository.requestRelation` ignores a request already under way, so two fast taps send one.
  `SyncStatus` remembers the domains synced since launch, so a later failure does not hide the card.

## Tests

`QrCodeTest` (5) reads the code back and finds the exact link. `SenderCardStateTest` (4), `BorrowableCopyTest` (5),
`ListElementLinkTest` (3), `SyncStatusTest` (3), and the building and parsing in `DeepLinkTest`. Build green, 862 tests
at the end of the task.

## Not done, not verified

- The card waits for a sync of the relations completed since launch, and does not show while that sync fails.
- The QR sheet has neither a title bar nor a close button, unlike iOS.
- **Build and unit tests only** in the task: no code was scanned with a phone, nothing was seen on screen after the
  review fixes, no friend request was sent. To look at: the sheet above the link's dialog, and ZXing in a release build.
