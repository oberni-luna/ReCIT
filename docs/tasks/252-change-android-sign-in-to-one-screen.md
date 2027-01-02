---
issue: 252
status: to-close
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

- One screen, `ui/auth/AuthWallScreen.kt`, its form `AccountForm` (pure, tested) and `AccountFormViewModel`. `WelcomeScreen`, `SignInScreen`, `CreateAccountScreen` and `AuthComponents` are gone. `CapsuleTabs` gains an overload without a pager.
- No session code changed (ADR 0008).
- « Continuer » is held back only by a field known to be wrong, as on iOS; it used to wait for both live checks.
- Keys removed from `values/strings.xml`, to remove from #244's `values-en/` by whichever lands second: `welcome_footnote`, `login_subtitle`, `signup_subtitle`, `signup_button_create`, `signup_footnote`.
- e2e sign-in reads `e2e.welcome.signIn`, `e2e.login.submit`, `e2e.login.failure`. Compiled, not run.
- Divergences from iOS: gaps tighten with the keyboard up; no fade above « Continuer »; typed text survives a rotation, not the process's death.
- Not tested: the view model's wiring (delay, cancel, resend).
- Small phone, keyboard up: `AuthWallFold` drops the app's name and moves the tabs beside the back arrow under 400 dp of height. iOS has no such step.
- The covers drift slowly, as on iOS; the wall itself does not jump when the form opens. iOS also stops them in low-power mode, Android does not.
- Build: `:app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 834 tests.

## Review

Round `validation`, 2027-01-02. Three findings, all fixed.

- 🟠 [correctness] On a small phone, a refused password scrolled to its box and left its sentence hidden → `VeiledField` brings the box and its sentence into view together.
- 🟡 [correctness] TalkBack did not say a refused sign-in → the sentence is a live region.
- 🟡 [style] Two KDoc lines not re-wrapped → re-wrapped.

## Verification

On an emulator, signed out, no form sent:
- ✅ 360×640 dp, keyboard up: the fields and « Continuer » visible on both tabs (fixed after a first pass)
- ✅ The name typed stays from one tab to the other
- ✅ Back arrow light on the wall, in both modes (fixed after a first pass)
- ✅ A link opened signed out shows « Connecte-toi pour ouvrir ce lien. »
- ⚪ Not checked: signing in, a refused password, a password manager, text size 1.3 with the keyboard up

## Feedback
