# One account screen, on the wall of covers, on Android

Closed on 2027-01-02, task [#252](https://github.com/oberni-luna/ReCIT/issues/252),
PR [#266](https://github.com/oberni-luna/ReCIT/pull/266) onto `sprint/android-1-7`.
The Android port of iOS [0115](0115-one-account-screen-on-the-wall.md), without the App Clip. The welcome, the sign-in and
the account creation are one screen over the wall of covers of [0044](0044-android-visual-review.md).

## What it does

- **Two doors**, « Rejoindre Ex-libris » and « Se connecter », then the form in two tabs, « Créer un compte » and « Se
  connecter ». « Continuer » is pinned above the keyboard. Back returns to the wall, which stays where it is.
- **The name and the password** already typed stay from one tab to the other. « Voir » and « Masquer » show and hide the
  password.
- **Errors** sit under their field, in coral. A refused sign-in is said under both fields, since inventaire.io does not
  say which one was wrong. Typing, or changing tab, clears it.
- **« Continuer »** is held back by an empty field or one known to be wrong, never by a live check still waiting.
- **Keyboard up**, the headline folds to the app's name. When less than 400 dp of height is left, the name leaves too
  and the tabs move beside the back arrow: iOS has no such step.
- « Mot de passe oublié ? » is still a sheet, and the line for a link waiting for the sign-in is still there.

## Technical surface

- `ui/auth/AuthWallScreen.kt` is the screen, `AuthWallFold` its fold. `AccountForm` is the state, pure Kotlin;
  `AccountFormViewModel` runs the live checks and sends.
- An answer to what was sent before a change is dropped, and a check cut short by a tab change is asked again.
- `VeiledField` scrolls a refused box and its sentence into view together. TalkBack says the sentence.
- `CapsuleTabs` gains an overload without a pager. `WelcomeScreen`, `SignInScreen`, `CreateAccountScreen` and
  `AuthComponents` are gone.
- **No session code changed** ([ADR 0008](../adr/0008-session-login-signup-keychain.md)).

## Tests

`AccountFormTest` (14), `AuthWallFoldTest` (2). Build green, 834 tests at the end of the task.

## Not done, not verified

- **Seen on an emulator**, signed out, before the review fixes: both tabs on a 360 × 640 dp screen with the keyboard up,
  the name kept from one tab to the other, the back arrow in light and dark, the line for a waiting link. Nothing was
  seen after those fixes.
- **Not checked**: signing in or creating an account, a refused password, a password manager, a text size of 1.3 with the
  keyboard up.
- The view model's delays and cancellations have no test.
- Typed text survives a rotation, not the death of the process. The covers keep drifting in low-power mode, where iOS
  stops them.
- The end-to-end scenario's sign-in step follows the new screen. It signed in and out on
  the merged sprint on 2027-01-02.
