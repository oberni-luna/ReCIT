# One account screen, on the wall of covers

Closed on 2027-01-01, task [#235](https://github.com/oberni-luna/ReCIT/issues/235). iOS only, the app and its App Clip.
Tested by the user on an iPhone.

The welcome and the account form are one screen. The wall of covers ([0013](0013-welcome-cover-wall.md)) stays where it
is, and what stands on it changes. It replaces the three pushed screens of
[0011](0011-ex-libris-pre-login-onboarding.md).

## What it does

- **Two doors**: « Rejoindre Ex-libris », the main one, then « Se connecter ». The app's name rises, the button becomes
  « Continuer », the form fades in.
- **Two tabs**: « Créer un compte » and « Se connecter », in the lens tabs of a reader's profile. The name and the
  password already typed stay from one to the other.
- **Keyboard up**: the headline folds to the app's name, so the fields and « Continuer » all fit. The keyboard stays
  still from one field to the next.
- **« Voir »** shows the password, « Masquer » hides it.
- **Errors** sit under the field they name, in coral. A refused sign-in is said under both fields: inventaire.io does not
  say which one was wrong. Typing, picking a tab or going back clears it, and the screen scrolls to it.
- **In the App Clip**: the same screen, welcome included. A bar at the top shows the book's cover and why an account is
  needed. Only its cross closes the sheet, not a swipe: a swipe lost what was typed.
- « Mot de passe oublié ? » is still a sheet in the app. The App Clip opens inventaire.io's page.

## Technical surface

- `AuthWallView` is the screen, `AuthFlowView` puts it in the app, `AppClipAccountSheet` in the App Clip, with an
  `AuthWallReason` (sentence, cover, close).
- `AccountFormModel` holds what is typed, the live checks and the failure, for both tabs. `AccountField` and
  `AccountTab` are plain values in `Model/Authentication/`.
- `VeiledField` is the box, `VeiledFieldInput` the `UITextField` inside it.
- New color `red/200`, for errors on the green: `foregroundError` has a contrast of 2.3:1 there.
- Removed: `WelcomeView`, `LoginView`, `CreateAccountView`, `AuthDestination`, `AuthLead`, `AuthActionsBar`,
  `AuthAlternative`, `AuthScreenCopy`. `AuthField` stays for « Mot de passe oublié ».
- The App Clip target compiles only the files listed in the project: a new file this screen uses must be added there.

## Pitfalls

- **Never take or give up the keyboard inside `updateUIView`.** UIKit then asks the views around for the next field,
  SwiftUI updates again, without end: the App Clip froze on an iPhone. `followFocus` waits for the update to end. The
  simulator never showed it.
- **Why a `UITextField`**: on the return key, a SwiftUI `TextField` drops the keyboard before the next field takes it.
- **A tab change cancels a live check.** A cancelled check is not an answer: it is asked again on the way back.
- iOS empties a hidden password at the first key after it is hidden again. `keepHiddenText` types it back in.
- The fold follows the keyboard, not the focus, which moves first.
- What stays on screen moves as one block (`geometryGroup`): its elements keep their distances.

## Known limits

- Not seen: iOS 18, a small iPhone, the largest text sizes, Reduce Motion, a real account created from this screen. e2e
  not run.
- In the App Clip, the bar says « ton inventaire » over a welcome that says « vous ».
- The App Clip now carries the wall and the tabs. Its size in Release was not measured again: the limit is 15 MB.
- Android kept the old screens; ported since in [0129](0129-android-one-account-screen.md), without the App Clip.
