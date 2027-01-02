---
issue: 250
status: todo
wiki: [[platform-and-design]], [[android]], [[0106-painted-empty-screens]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0106 with #232's buttons, as the code stands today. The nine paintings, the frame (oak in light, walnut in dark, 9-slice), the mat, the credits, the title, the sentence and the buttons; the table of 0106 says which screen gets what. Words come from the catalog's `empty_state.*`, in both languages.
- Images: same files as iOS, `ReCIT_iOS/Resources/AppAssets.xcassets/EmptyStates/`, in `drawable-nodpi`, re-encoded in WebP, 1600 px at most, to hold the app's size.
- A tap opens the painting in the existing Plein écran, with its caption, which fades once zoomed.
- Inviting uses the invite link of #197.
- A friend's empty étagère or list: named, read-only.
- What stays from 0021: books but no étagère keeps the « Ranger » card.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Each screen of the table, empty, shows its painting, credits, text and buttons, and each button does what it says.
- The pinned add bar is hidden while the étagère or the list is empty.
- Recherche: the painting leaves while the keyboard is up.
- Nothing flashes during a first sync.
- Dark mode: walnut frame. TalkBack reads the painting as one button.
- Unit tests: every painting has an image, title and year; the read-only sentence, with and without a name.

## Implementation

## Review

## Verification

## Feedback
