---
issue: 244
status: to-close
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

- Texts: `res/values-en/`, 932 keys in 15 files; about 60 sentences have no iOS equivalent and were translated here. `res/xml/locales_config.xml`, `localeFilters` fr and en, no language split in the Play bundle. French stays the default.
- Content: `data/ContentLanguage.kt` and `data/model/EntityDescription.kt`, used by every repository. The store is not migrated: an entity turns at its next fetch, a stored Wikipedia summary never does, as on iOS.
- Dates follow the phone, region included.
- `res/TranslationsTest` compares the keys and arguments of every `strings*.xml` of both folders: it fails when a later task forgets a language.
- A French phone sees one change: a work or author with neither French nor English description now shows the server's fallback instead of nothing, as on iOS.
- Another language: the texts are French, unless English is among the phone's languages; names and descriptions are asked in the phone's first language.
- e2e: the driver sets the app to French at each launch (`cmd locale`, Android 13+). Compiled, not run.
- Left: the « Unknown » title of a nameless work, hard-coded as on iOS. `:app:lintDebug` fails on `LocalContextGetResourceValueCall` in files not touched here.
- Build: `:app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 842 tests, also with the JVM in ja-JP.

## Review

- Round `validation`, one verifier, four lenses: one finding, fixed.
- 🔴 correctness: `android:defaultLocale="fr"` turned a French app to English at random on Android 15, after a change of appearance or font size, as soon as English was among the phone's languages. Reproduced, then gone without the attribute. Keys, arguments, plurals and wording: nothing to report.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
