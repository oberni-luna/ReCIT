# A book in an App Clip, without installing the app

Closed on 2026-12-31, tasks [#214](https://github.com/oberni-luna/ReCIT/issues/214) (PR #223),
[#218](https://github.com/oberni-luna/ReCIT/issues/218) (PR #227),
[#219](https://github.com/oberni-luna/ReCIT/issues/219) (PR #228) and
[#220](https://github.com/oberni-luna/ReCIT/issues/220) (PR #231), sprint « Partage de
livre ». iOS only.

On an iPhone without Ex-libris, a book link opens an App Clip: the book, readable at once, and who sent it.

## What it does

- **The book**: cover, title, « Partagé par » card, summary, authors. No account needed. A work opens its best edition,
  as in the app. A book without a title is « Sans titre ».
- **The card** has a switch, « Demander en ami·e », on and visible before any action. Looking at the book sends nothing.
- **No book to show**: « Réessayer » when the network failed, « Voir sur inventaire.io » always. An author's or a
  list's link gets the second alone.
- **« Ajouter à mon inventaire »** creates the copy with the app's own settings. An account is asked only then: create
  one or sign in, and the add goes on without a second touch. Closing the account sheet drops it.
  - A book I already own is confirmed, never added twice. If inventaire.io cannot say, nothing is added.
  - The friend request leaves once, with the first action that succeeds. The switch is read just before.
  - Then a confirmation for 5 seconds and Apple's App Store banner.
- **« Ajouter aux recommandations »** puts the work in my list « Recommandations » (or « Recommendations »), created,
  private, if I have none. It is the main button, the inventory one sits under it without a background. A book of
  several works has the inventory button alone.
  - After one action, the other stays available under the App Store banner. Opening the link again starts afresh.

## Technical surface

- Target `ReCIT_Clip` (`ReCIT_iOS/Clip/`), bundle `studio.lunabee.nouveau-recit.Clip`. It compiles the app's own files:
  the rules and the drawings are shared, not copied. Same version and build number as the app.
- `AppClipModel` holds the screen's state, `AppClipBookReader` the public reads, without cookie nor SwiftData.
  `Model/AppClip/` holds the values, tested by the app's test target.
- Its session has a keychain key of its own, handed to the app at install: [ADR 0008](../adr/0008-session-login-signup-keychain.md).
- Signing out of the app, or deleting the account, signs the App Clip out too (`AppClipSignOut`). Never the reverse.
- Images only the app uses live in `Resources/AppAssets.xcassets`, to keep the App Clip under 15 MB (12.7 MB before
  thinning in build 30).
- Server (`scripts/deeplinks/`): `appclips` in the association file, the App Clip card in a book page's banner tag.
- `AppClipActionModel` runs an action, the account it waits for, then the friend request. `AppClipActionWriter` reads
  and writes with the session. The account screen is the app's, `AuthWallView` ([0115](0115-one-account-screen-on-the-wall.md)).
- An action waits for the one before, even from another link: never two lists, never two copies.
- `AppClipRecommendationService` reads every list before it creates one. `APIServicing+Lists` is shared with
  `ListModel`, `FailureBanner` with « Nouveau livre ».
- `AppClipStoreBannerSpace` measures the room of Apple's banner: Apple does not give it.

## Pitfalls

- **An App Clip's keychain entry is deleted and added again, never updated**: `SecItemUpdate` drops the tag iOS uses to
  hand it to the app.
- The handoff only works from an archived build (TestFlight), never from a plain Xcode run.

## Known limits

- **The server part is not deployed.** Run `scripts/deeplinks/deploy.sh` once the App Clip is published: before, the
  page would announce a card that does not exist. The App Clip experience is still to fill in App Store Connect.
- « Voir sur inventaire.io » is cut at the largest text size: one line for every large button (#176).
- The switch turned off during an add, then another link opened before it ends: the request still leaves.
- The Figma mockups of the list action and of the confirmation predate the two buttons above.
