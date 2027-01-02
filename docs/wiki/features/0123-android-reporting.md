# Reporting a reader or an Échange, on Android

Closed on 2027-01-02, task [#246](https://github.com/oberni-luna/ReCIT/issues/246),
PR [#257](https://github.com/oberni-luna/ReCIT/pull/257) onto `sprint/android-1-7`.
The Android port of iOS [0017 « Signaler un membre ou un échange »](0017-report-user-generated-content.md), on
`Recit_Android/`. The Échange half landed with [0125](0125-android-transactions.md).

## What it does

- **« Signalement »** is the last line of the « … » on someone else's profile, friend or not. My own profile does not
  have it.
- **On an Échange**, it is the one line of the « … », whether the Échange is finished or not.
- It opens the mail app on a draft to `ex-libris@lunabee.com`. The draft holds the reported reader and their id, the
  Échange when there is one, who reports, and the app's version, under an invitation to describe the problem.
- **The app sends nothing.** inventaire.io has no endpoint for reports, and the reader writes and sends the mail.
- **Without a mail app**, the snackbar gives the address.

## Technical surface

- `data/report/ReportMailDraft.kt` is pure: subject, body and `mailto:` address, with an optional Échange id.
  `ReportText` stands for the string resources, so that the tests need no phone.
- The address is escaped by hand over `URLEncoder`, which writes a space as `+` and would show a plus in the mail.
- `ui/common/ReportMail.kt`: `ReportMenuItem` and `Context.openReportMail`, through `ACTION_SENDTO`. The manifest needs
  no `<queries>`.

## Tests

`ReportMailDraftTest` (8), with a name holding `&=+?#` and with an Échange id. Build green, 837 tests at the end of the
task.

## Not done, not verified

- **Build and unit tests only** in the task: no draft was opened in a mail app. An emulator without one may show the
  system's own message instead of the snackbar.
- The body says « Membre signalé·e », as on iOS, though the [glossary](../../conventions/glossary.md) avoids « membre »
  for a reader. It is to change on both platforms together.
- Blocking a reader does not exist, as on iOS. A group, a list or an étagère cannot be reported.
