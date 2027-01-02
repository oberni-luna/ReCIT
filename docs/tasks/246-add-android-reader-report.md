---
issue: 246
status: to-close
wiki: [[account-and-profile]], [[android]], [[0017-report-user-generated-content]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0017 « Signaler un membre ou un échange », the reader half; the Échange half comes with #48. The « … » of someone else's profile gains « Signalement »: it opens the mail app on a draft to `ex-libris@lunabee.com`, with the same subject and body as iOS. The app sends nothing. No mail app → a snackbar with the address. The draft is a pure type that already takes an optional Échange id.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Someone else's profile → « … » → « Signalement », friend or not. My own profile → no such line.
- The draft holds the address, the subject « Signalement : <name> », the reported reader and id, who reports, the app's version.
- No mail app → no crash, the address in a snackbar.
- Unit tests on the draft, with a name holding `&=+?#` and with an Échange id.

## Implementation

stacked on: wa/197-add-android-invite-link @ b50ca4ff

- Draft: `data/report/ReportMailDraft.kt` (pure, optional Échange id) and `ReportText.kt`. Menu line and mail app: `ui/common/ReportMail.kt` (`ReportMenuItem`, `Context.openReportMail`).
- Last line of the « … » of someone else's profile, friend or not. `ACTION_SENDTO`, no manifest `<queries>`; no mail app → snackbar with the address.
- Same words as iOS, « Membre signalé·e » included, though the glossary avoids « membre » for a reader: to change on both platforms together.
- Doubt: an emulator without a mail app may show the system's own message instead of the snackbar.
- Build: `:app:assembleDebug :app:testDebugUnitTest` green, 837 tests.

## Review

Round `validation`, 2027-01-02. Clean: no finding on any lens.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
