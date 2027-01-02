---
issue: 244
status: todo
wiki: [[android]], [[0063-content-in-the-phones-language]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

The Android app is French only. Two halves.
- Texts: `values-en/` for every existing strings file, plurals included. The English comes from iOS's `Localizable.xcstrings` whenever the same sentence exists there. French stays the default language (`values/`).
- Content: port of iOS 0063. Every hard-coded `fr` (labels, descriptions, summaries, search `lang`) becomes the phone's preferred language, with the same fallbacks as iOS. The store is not migrated: an entity changes at its next fetch.
- Dates, numbers and month names follow the phone's locale instead of `Locale.FRENCH`. `SortName` keeps French on purpose, it folds names.
- Texts hard-coded in Kotlin move to resources.
- Declare the app's languages (`localeConfig`) so Android 13+ offers them per app.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Phone in English → every screen's text is in English, dates too. Phone in French → nothing changes. Any other language → French, as today.
- Search and entity requests carry the phone's language; a label missing in it falls back as on iOS.
- No user-facing French literal left in Kotlin.
- Unit tests: the preferred content language, label and description fallbacks, date formats in both locales; a test that `values` and `values-en` hold the same keys.

## Implementation

## Review

## Verification

## Feedback
