---
issue: 252
status: todo
wiki: [[account-and-profile]], [[android]], [[0115-one-account-screen-on-the-wall]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0115 without the App Clip. One screen on the wall of covers, which stays still: « Rejoindre Ex-libris » and « Se connecter », then the form in two tabs, « Créer un compte » | « Se connecter », with « Continuer » pinned above the keyboard. Plain capsule tabs, no lens. Typed name and password stay from one tab to the other. « Voir » / « Masquer ». Errors under their field, in coral; a refused sign-in under both fields. « Mot de passe oublié ? » stays a sheet. The line « Connecte-toi pour ouvrir ce lien » stays.
ADR 0008 holds: nothing about the session, the cookies or the public calls changes. Only the screens do.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Each door opens its tab; back returns to the wall. The covers do not move.
- Keyboard up: the headline folds, both tabs' fields and « Continuer » stay visible on a small phone.
- Switching tabs keeps the name and the password. Typing clears an error.
- Live checks of name and address work as before, and are asked again after a tab change.
- A `429` says to wait. Password managers still fill the fields.
- The `e2e.*` tags of sign-in keep working, or the scenario is updated.
- Unit tests on the form's state: checks, failures by field, tab change, double tap on « Continuer ».

## Implementation

## Review

## Verification

## Feedback
