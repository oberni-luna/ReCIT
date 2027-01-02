# Ex-libris in English, and content in the phone's language, on Android

Closed on 2027-01-02, task [#244](https://github.com/oberni-luna/ReCIT/issues/244),
PR [#258](https://github.com/oberni-luna/ReCIT/pull/258) onto `sprint/android-1-7`.
On `Recit_Android/`. The content half is the Android port of iOS [0063](0063-content-in-the-phones-language.md).

The Android app existed only in French. It now has its own texts in English, and asks inventaire.io for names, titles
and descriptions in the phone's language.

## What it does

- **Texts** in French and English, plurals included. The English is iOS's wherever the same sentence exists there.
  French stays the default: a phone in another language reads French, unless English is also among its languages.
- **Android 13 and later** offer the two languages in the app's own settings.
- **Content**: labels, descriptions, Wikipedia summaries and search results are asked for in the phone's first
  language, whatever the app's texts are in. A label missing in it falls back to French, English, `mul`, then the
  entity's original language. A description falls back to French, then English.
- **Dates and numbers** follow the app's language, region included.
- A French phone sees one change: a work or an author without a French or an English description now shows the one the
  server sends, instead of nothing.

## Technical surface

- `res/values-en/` mirrors `res/values/`, file for file. `res/xml/locales_config.xml` declares the two languages.
- `app/build.gradle.kts`: `localeFilters` keeps fr and en, since Android otherwise picked among the eighty languages of
  the libraries. The Play bundle is not split by language.
- `data/ContentLanguage.kt` is the language of the content, read from the phone's list. `data/TextLocale.kt` is the
  language of the texts, which `ui/common/Formatting.kt` uses.
- `data/model/EntityLabel.kt` and the new `data/model/EntityDescription.kt` hold the fallbacks.
- **No `android:defaultLocale`.** With `fr` there, Android 15 turned a French app to English at random after a change of
  appearance or font size, as soon as English was among the phone's languages. This was reproduced, and it stopped
  once the attribute was removed.

## Tests

`TranslationsTest` (2) compares the keys and the arguments of both folders, and fails when a later task forgets a
language. `ContentLanguageTest` (4), `ContentLanguageRequestsTest` (3), `EntityDescriptionTest` (4), `EntityLabelTest`
(9), `TextLocaleTest` (2), `FormattingTest` (4). Build green, 842 tests at the end of the task.

## Not done, not verified

- **The store is not migrated.** An entity changes language at its next fetch, and a stored Wikipedia summary never
  does, as on iOS.
- About sixty sentences have no iOS equivalent and were translated for this task.
- The « Unknown » title of a nameless work is hard-coded, as on iOS.
- `:app:lintDebug` failed on `LocalContextGetResourceValueCall`, in files this task did not touch.
- The end-to-end scenario sets the app to French at each launch, on Android 13 and later. It ran on the
  merged sprint on 2027-01-02, in French throughout.
- The English screens were not reviewed on screen in the task.
