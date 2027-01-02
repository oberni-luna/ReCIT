# A book's QR code

Closed on 2026-12-31, task [#217](https://github.com/oberni-luna/ReCIT/issues/217), PR #225, sprint « Partage de
livre ». iOS only; the Android port is [0122](0122-android-book-sender-and-qr-code.md).

« Montrer le QR code », under « Partager » in the Fiche livre's « … », opens a sheet with the book's title and a code.
Someone facing me scans it with their camera, with or without Ex-libris.

## What it does

- The code holds exactly the link of « Partager », sender included ([0111](0111-sender-of-a-shared-book.md)). No link,
  no menu entry. It is not in a book row's long press.
- Always dark on white, in dark mode and with smart colour inversion too: many readers refuse an inverted code.
- The sheet takes the height of its content, then scrolls at large text sizes. VoiceOver reads the code as an image
  named after the book.

## Technical surface

- `QRCode` (`Model/Utils/`): text to an image of one pixel per module, quiet zone included, with CoreImage. No package.
- `Features/Book/QRCode/`: `BookQRCodeButton`, `BookQRCode`, `BookQRCodeSheet`, `QRCodeView`. The code is drawn at the
  touch, not each time the menu appears.
- Ink and paper are `ShelfPalette.labelInk` and `labelPaper`, the same in light and dark.

## Not done

- Sharing the image, a code for a list or a profile.
