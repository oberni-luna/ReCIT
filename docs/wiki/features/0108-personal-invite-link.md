# A personal invite link

Closed on 2026-12-21, task [#194](https://github.com/oberni-luna/ReCIT/issues/194), PR #199, sprint « Réseau ».
iOS and the link server; the Android port is [0119](0119-android-personal-invite-link.md).

« Inviter des ami·es » used to share my profile link. It now shares `link.exlibris.lunabee.ovh/invite/<me>`, a link
that has someone install the app and then ask me as a friend in one touch.

## What it does

- **Where it is shared.** The two « Inviter des ami·es » of [0106](0106-painted-empty-screens.md): Ami·es when empty,
  and « Pas encore sur inventaire.io ? » in « Ajouter des ami·es ». The share sheet's subject, « Rejoins-moi sur
  Ex-libris », is unchanged. A profile's « Partager » still sends `/users/<username>`, which opens no sheet.
  *Since [#205](https://github.com/oberni-luna/ReCIT/issues/205), « Pas encore sur inventaire.io ? » closes « Ajouter des
  ami·es lecteur·ices » in every state — at rest after « Demandes en cours » or the explanation, while searching after
  the results or « Aucun résultat » — and its row reads « Inviter un·e ami·e ».*
- **App installed.** The link pushes the inviter's profile on Réseau, as `/users/<username>` does
  ([0093](0093-network-deep-links.md)). Then the **Feuille d'invitation** rises over it: photo, « Olivier t'a invité·e
  sur Ex-libris », « Vous verrez chacun·e les livres de l'autre. », and « Ajouter à mes ami·es ». It is as tall as its
  content, with a grabber and no close button; a swipe down closes it and sends nothing.
  - It shows only when we are not friends and I have not asked already (`none`, or `otherRequested`).
  - « Ajouter à mes ami·es » closes the sheet and goes through `UserModel`, optimistic. With no relation it sends
    `request`, which the inviter accepts by hand. When the inviter had already asked me (`otherRequested`), it accepts
    their request (`InvitationAnswer.accept`): we are friends at once, the « accepted » SnackBar shows and their
    books sync. Nothing is accepted on the inviter's behalf.
  - My own link opens the Profil sheet. An unknown or invalid username follows `/users/`'s rules (Safari on
    inventaire.io).
  - Signed out, the link waits for sign-in or sign-up ([0097](0097-hidden-link-opening.md)). The sheet is then
    decided only once my relations have synced: before that, the store holds no relation and every inviter would
    look like a stranger.
  - Under a modal, the profile opens in the link sheet and the invitation over it.
- **App absent.** The download page of [0101](0101-app-download-page.md) with an invitation object: the inviter's
  round photo, their name as title, « t'a invité·e à utiliser Ex-libris », « Range ta bibliothèque, partage tes
  listes, prête tes livres à tes ami·es. », then two numbered steps, « Télécharge l'app » over the badges and
  « Touche à nouveau ce lien ». « ce lien » leads to `exlibris://invite/<username>`: Safari does not open the app on an
  `https` link of the domain it is showing, so the page needs a scheme. « Continuer sur inventaire.io → » goes to
  `inventaire.io/users/<username>`. The whole page is in tutoiement, its account note included.
- **Preview.** `og:title` « Olivier t'a invité·e à utiliser Ex-libris », `og:image` the static Ex-libris image of
  [0099](0099-link-previews.md).

## Technical surface

- `DeepLink.invite(username:)`: parsed from `https://link.exlibris.lunabee.ovh/invite/<u>` and from
  `exlibris://invite/<u>`, nothing else under `exlibris://`; `url` stays `https`; `inventairePath(of:)` turns
  `/invite/` into `/users/`. The scheme is declared in `ReCIT-iOS-Info.plist` (`CFBundleURLTypes`).
- `TabRouter.invitingUserId`: set when a link opens someone else's profile as an invitation, cleared by my own
  link and by a plain reader link. `consumeInvitation(from:relationsAreSynced:)` keeps it while
  `SyncStatusStore.hasCompletedFirstSync(.community)` is false, then decides and forgets.
- `InvitationSheet` and `invitationSheet(for:)`, applied once in `UserDetailView`. The presenter runs on
  `onAppear`, on `.onChange(of: router.invitingUserId, initial: true)` and on the community sync flag, so a link to
  the profile already on screen still shows the sheet. It acts only while its profile is on screen (`isOnScreen`, set
  by `onAppear` and `onDisappear`): a profile of the same reader on another tab's stack never takes the invitation.
- `UserRelation.isOpenToInvitation`.
- Link server (`scripts/deeplinks/`): `/invite/*` in the AASA and in nginx's app paths, the fallback `302` to
  `inventaire.io/users/<u>`; `paths.Invite`, an `Invitation` preview; `avatar.py`, the reader's photo at 192 × 192,
  cached under `<cache>/user/` and served at `/og/user/<key>.jpg`, sharing its cache code with `cover.py`; the
  stylesheet is named `landing.css?v=<hash>` so a deploy reaches browsers at once.
- Tests: `DeepLinkTests`, `TabRouterTests` (the invitation id, including waiting for relations), 112 Python tests.
- Figma: `V1 · Feuille d'invitation` (`1344:6297`) and `L5 · Invitation · iPhone` (`1344:6544`), see
  [figma-library](../design-system/figma-library.md).

## Not done

- No e2e step: it would send a real friend request on inventaire.io.
- If the relations never sync (offline after sign-in) and I leave the inviter's profile, the invitation stays
  pending and may show on a later visit to that profile.
- The AASA's new path can take up to 6 h to reach phones through Apple's CDN.
