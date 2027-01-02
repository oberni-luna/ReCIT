# A personal invite link, on Android

Closed on 2027-01-02, task [#197](https://github.com/oberni-luna/ReCIT/issues/197),
PR [#256](https://github.com/oberni-luna/ReCIT/pull/256) onto `sprint/android-1-7`.
The Android port of iOS [0108](0108-personal-invite-link.md), on `Recit_Android/`, with the entry iOS gained in
[#205](https://github.com/oberni-luna/ReCIT/issues/205).

## What it does

- **Sharing it.** « Ajouter des ami·es » ends, in every state, on « Pas encore sur inventaire.io ? » with « Inviter
  un·e ami·e ». It opens the share sheet on `link.exlibris.lunabee.ovh/invite/<me>`, with the subject « Rejoins-moi sur
  Ex-libris ». The entry is absent while my username is unknown.
- **Opening it.** The link opens the reader's profile on Réseau, then the Feuille d'invitation over it: their photo,
  « X t'a invité·e sur Ex-libris », « Chacun·e verra les livres de l'autre. » and « Ajouter à mes ami·es ». Swiping the
  sheet down sends nothing.
- **When the sheet shows**: only if we are not friends and I have not already asked. If they had asked me, the button
  accepts their request.
- My own link opens the Profil. Signed out, the link waits for the sign-in.
- `/users/<username>` still opens the profile alone.

## Technical surface

- `DeepLink.Invite` is read from `https://link.exlibris.lunabee.ovh/invite/<u>` and `exlibris://invite/<u>`. Nothing
  else is accepted under `exlibris://`. On inventaire.io the page is `/users/<u>`.
- The manifest adds `/invite/` to the App Link prefixes, and the `exlibris` scheme in an intent filter of its own,
  without `autoVerify`.
- `TabRouter` keeps the invitation until the relations have synced. `ui/network/InvitationSheet.kt` is the sheet.
- `RelationActions.befriend` asks or accepts. `inviteLinkSharing` in `ui/common/ShareLink.kt` shares the link;
  [0126](0126-android-network-counts-and-menus.md) and [0127](0127-android-painted-empty-screens.md) use it too.
- `MainActivity` keeps a link waiting only when `DeepLink.parse` reads it. Before the review, an unreadable invitation
  asked for a sign-in for nothing and could replace a valid waiting link.
- **No Play Install Referrer**: the two steps of the download page ([0101](0101-app-download-page.md)) carry the
  invitation, as on iOS.

## Tests

Parsing, the inventaire.io path and the rule that decides the sheet, in `DeepLinkTest` and `TabRouterTest`. Build
green, 829 tests at the end of the task.

## Not done, not verified

- **The sheet can be late on a cold start.** It waits for a sync of the relations completed since launch, which comes
  after the étagères and the inventory. It does not show while that sync fails.
- **Build and unit tests only** in the task. Nothing was seen on screen after the review fix, and no friend request was
  sent. One case to look at: a link opened while the Profil is up, where the sheet must rise above the link's dialog.
- Email invitations ([0100](0100-email-invitations.md)) are left out of Android on purpose.
