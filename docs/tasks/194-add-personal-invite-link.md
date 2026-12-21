---
issue: 194
status: to-close
wiki: [[features/0093-network-deep-links]], [[features/0097-hidden-link-opening]], [[features/0099-link-previews]], [[features/0101-app-download-page]], [[features/0018-reader-network]], [[features/0100-email-invitations]]
note: Un lien personnel qui fait installer l'app, puis demande l'invitant·e en ami·e. Android dans #197.
created: 2026-12-20
---

## Context / Decisions

- **Le lien** : `link.exlibris.lunabee.ovh/invite/<username>`. Le lien « Partager » d'un profil (`/users/<username>`) ne change pas et n'ouvre pas de feuille.
- **Où on le trouve** : les deux boutons « Inviter des ami·es » ajoutés par #193 (Ami·es vide, et « Pas encore sur inventaire.io ? » dans « Ajouter des ami·es ») partagent `/invite/<moi>` au lieu de `/users/<moi>`. Le sujet « Rejoins-moi sur Ex-libris » ne change pas.
- **App installée** : le lien pousse le profil de l'invitant·e sur Réseau, comme `/users/<username>`, puis présente la Feuille d'invitation par-dessus.
  - La feuille s'affiche seulement si on n'est pas ami·es et que je n'ai pas déjà demandé (statut `none` ou `otherRequested`).
  - Déjà ami·es, ou demande déjà envoyée : le profil seul.
  - Mon propre lien : la feuille Profil, comme `/users/<moi>`.
  - Pas connecté·e : le lien attend la connexion ou l'inscription (0097), puis la feuille.
  - Sous un modal : le profil dans le `LinkSheet` (0097), la feuille par-dessus.
  - Username inconnu ou invalide : les règles de `/users/<username>` (Safari sur inventaire.io).
- **La feuille** : photo et nom de l'invitant·e, titre « Olivier t'a invité·e sur Ex-libris », la ligne « Vous verrez chacun·e les livres de l'autre. », le bouton « Ajouter à mes ami·es ». On la ferme en la glissant vers le bas, sans bouton « Plus tard ».
  - Le bouton envoie `request` par le chemin existant de `UserModel` (optimiste) et ferme la feuille. Le profil derrière montre la demande envoyée.
  - Vérifié dans le code serveur d'inventaire.io (`solve_intent.ts`) : si l'invitant·e m'avait déjà demandé (`otherRequested`), `request` crée l'amitié tout de suite (`simultaneousRequest`). Sinon l'invitant·e accepte à la main.
  - Pas d'acceptation automatique, et aucune session de l'invitant·e côté serveur.
- **App absente** : la page de téléchargement de 0101, avec un objet « invitation » (maquette `L5`, revue par Olivier).
  - La photo de l'invitant·e, son nom en titre, puis « t'a invité·e à utiliser Ex-libris » en dessous.
  - Pas de ligne « Vous verrez chacun·e… » sur la page.
  - Le bloc de téléchargement perd son titre « Vos livres, et ceux qui circulent ». Sa phrase passe au tutoiement : « Range ta bibliothèque, partage tes listes, prête tes livres à tes ami·es. »
  - Puis un mode d'emploi en deux étapes, chacune numérotée dans une pastille :
    1. « Télécharge l'app », avec les deux badges dessous.
    2. « Touche à nouveau ce lien », où « ce lien » est souligné et mène à `exlibris://invite/<username>`.
  - Pourquoi un schéma : Safari n'ouvre pas l'app sur un lien `https` du domaine de la page affichée. « ce lien » vers `/invite/…` rechargerait la page.
  - « Continuer sur inventaire.io → » mène à `inventaire.io/users/<username>`.
  - Aperçu : `og:title` = « Olivier t'a invité·e à utiliser Ex-libris », `og:image` = l'image Ex-libris fixe de 0099.
  - nginx : `/invite` rejoint les chemins de l'app. Le repli `302` mène à `inventaire.io/users/<username>`.
  - AASA : nouveau chemin `/invite/*`, jusqu'à 6 h de CDN Apple après le déploiement.
- **Schéma `exlibris://`** : l'app le déclare (`CFBundleURLTypes` dans `ReCIT-iOS-Info.plist`). `exlibris://invite/<username>` s'ouvre exactement comme `https://link.exlibris.lunabee.ovh/invite/<username>`, connecté·e ou non. Aucun autre chemin sous ce schéma.
- **Pas de presse-papiers ni d'install différée** sur iOS : les deux étapes de la page suffisent.
- **Maquettes Figma** (fichier `S7IvC6GvlcUFe5IgbtvQq6`, clair seul, 2026-12-20) :
  - `V1 · Feuille d'invitation · Profil de l'invitant·e` (`1344:6297`), page `Réseau`, section `Réseau · Lien d'invitation (proposition #194)` (`1344:6294`). Feuille à la hauteur de son contenu, grabber, photo 96, titre `Title/title50`, ligne `Content/content300` en `foreground/secondary`, `Button / Large` Primary. Profil derrière sans barre d'onglets (0088).
  - `L5 · Invitation · iPhone` (`1344:6544`), page `Social Preview et Web`, section `Lien d'invitation · page de téléchargement (proposition #194)` (`1344:6542`), avec sa spec (`1344:6584`). Clone de `L2` revu par Olivier : photo, nom, « t'a invité·e à utiliser Ex-libris », la phrase, puis le mode d'emploi en deux étapes (`1348:99`).
  - À reporter dans `docs/wiki/design-system/figma-library.md` à la clôture.
- **Hors périmètre** : Android (#197), acceptation automatique, étape e2e (elle enverrait une vraie demande d'ami sur inventaire.io).
- **Attention** : la copie de travail principale a du travail non commité sur la page de téléchargement (`page.py`, `site.py`, `server.py`, `download.py`, `landing.css`, branche locale `feat/download-page`). Le faire atterrir ou le rebaser avant de toucher ces fichiers.

## Acceptance criteria

- [ ] `DeepLink(url:)` lit `https://link.exlibris.lunabee.ovh/invite/<username>` avec les règles de username de `/users/`, et `DeepLink.invite(username:).url` redonne ce lien. Tests dans `DeepLinkTests`.
- [ ] `DeepLink(url:)` lit `exlibris://invite/<username>` comme le lien `https`, et refuse tout autre chemin sous `exlibris://`. Tests dans `DeepLinkTests`.
- [ ] Avec l'app installée, toucher « ce lien » sur la page `/invite/X` dans Safari → l'app s'ouvre sur le profil de X et la Feuille d'invitation.
- [ ] « Inviter des ami·es » (Ami·es vide, et « Ajouter des ami·es » pendant une recherche) partage `link.exlibris.lunabee.ovh/invite/<moi>`.
- [ ] Connecté·e, sans relation avec X : ouvrir `/invite/X` → profil de X sur Réseau, et par-dessus la Feuille d'invitation avec la photo, le nom, « X t'a invité·e sur Ex-libris », la ligne et « Ajouter à mes ami·es ».
- [ ] « Ajouter à mes ami·es » → la feuille se ferme, le profil de X montre la demande envoyée, X reçoit la demande.
- [ ] X m'a déjà demandé : « Ajouter à mes ami·es » → nous sommes ami·es tout de suite.
- [ ] Déjà ami·es, ou demande déjà envoyée : `/invite/X` → profil de X, pas de feuille.
- [ ] `/invite/<moi>` → la feuille Profil.
- [ ] Déconnecté·e : `/invite/X` → après inscription ou connexion, profil de X puis la feuille.
- [ ] Glisser la feuille vers le bas la ferme sans rien envoyer.
- [ ] Sans l'app, `https://link.exlibris.lunabee.ovh/invite/X` → page de téléchargement : photo de X, « X » en titre, « t'a invité·e à utiliser Ex-libris », la phrase « Range ta bibliothèque, partage tes listes, prête tes livres à tes ami·es. », les étapes « 1 Télécharge l'app » (avec les badges) et « 2 Touche à nouveau ce lien » (« ce lien » cliquable), « Continuer sur inventaire.io → » vers `inventaire.io/users/X`. Tests Python dans `scripts/deeplinks/preview/tests/`.
- [ ] Aperçu du lien dans une messagerie : titre « X t'a invité·e à utiliser Ex-libris », image Ex-libris.
- [ ] X inconnu : la page générique, et l'app ouvre `inventaire.io/users/X` dans Safari.
- [ ] Chaque nouvelle chaîne existe en fr et en en dans `Localizable.xcstrings`.

## Implementation

**iOS**
- `Model/DeepLink/DeepLink.swift`: `case invite(username:)` and `scheme = "exlibris"`. `init?(url:)` reads `https://link.exlibris.lunabee.ovh/invite/<u>` and `exlibris://invite/<u>`, nothing else under `exlibris://`. `url` stays https. `inventairePath(of:)` turns `/invite/` into `/users/` for `webURL` and for the fallback of a refused URL.
- `ReCIT-iOS-Info.plist`: `CFBundleURLTypes` declares `exlibris`.
- `Features/MainNavigation/DeepLinkHandling.swift`: `.user` and `.invite` share `openLinkedUser(username:isInvitation:)`.
- `Features/MainNavigation/TabRouter.swift`: `invitingUserId`, set by `open(linkedUser:myUserId:isModalUp:isInvitation:)` for someone else, cleared for me and by a plain reader link; `consumeInvitation(from:)` clears it and says whether to show the sheet.
- `Model/UserData/UserRelation+Invitation.swift`: `isOpenToInvitation` (`.none`, `.requestReceived`).
- `Features/Community/Invitation/InvitationSheet.swift`: photo (`AvatarThumbnail`, 96 pt), title, line, « Ajouter à mes ami·es »; `.none` → `requestRelation`, `.requestReceived` → `InvitationAnswer.accept`; height fitted to the content, grabber, no close button.
- `Features/Community/Invitation/View+invitationSheet.swift`: `invitationSheet(for:)`, applied once in `UserDetailView`. The link sheet reads the same `TabRouter`.
- `ReaderSearchView`, `FriendsSegmentView`: the two « Inviter des ami·es » share `.invite(username:)`.
- `Localizable.xcstrings`: `invitation.title %@`, `invitation.message`, `invitation.add`, fr + en.
- Tests: `DeepLinkTests` (parse, refuse 19 URLs, url round-trip, webURL, fallback), `TabRouterTests` (7 tests on the invitation id).

**Link server** (`scripts/deeplinks/`)
- `apple-app-site-association`: `/invite/*`.
- `preview/app/paths.py`: `Invite`, its `app_url` `exlibris://invite/<u>`, `inventaire_path`.
- `preview/app/tags.py`, `previews.py`: `Invitation` preview, og:title « X t’a invité·e à utiliser Ex-libris », og:image static.
- `preview/app/avatar.py` (new): the reader's photo, 192×192, cached under `<cache>/user/`, served at `/og/user/<key>.jpg`; shares `mark_used`, `write_jpeg`, `least_recently_used` with `cover.py`.
- `preview/app/page.py`, `assets/landing.css`: the invitation page, photo, name, « t’a invité·e à utiliser Ex-libris », pitch, two steps, « ce lien » → `exlibris://invite/<u>`, « Continuer sur inventaire.io → » to `/users/<u>`. Other pages unchanged byte for byte (30 pages diffed).
- `site.py`, `server.py`: `/og/user/` route, `Avatars`.
- `link.exlibris.lunabee.ovh.conf`: `invite` in the app paths; `$exlibris_inventaire_uri` sends the fallback of `/invite/x` to `inventaire.io/users/x`. Checked with `nginx -t` and a stopped service in an `nginx:stable` container.
- `deploy.sh`: checks one `/invite/<reader>` page for `exlibris://invite`.

**Proof**
- `xcodebuild test` ReCIT_iOSTests on iPhone 17: all green but `RequestPacerTests/runsInOrder`, a timing test this task does not touch, green when rerun alone. DeepLinkTests and TabRouterTests: 54 cases passed.
- Link server: `Ran 112 tests` `OK` in `python:3.13-slim`.
- To record at close: the `/og/user/` route and `<cache>/user/` in 0099/0101; Figma V1 `1344:6297` and L5 `1344:6544` in figma-library.md.

## Review

### Round validation — 2026-12-21

- 🟠 `DeepLinkHandling.swift:116` — [correctness] un lien `/invite/X` en attente s'ouvrait dès `myUser` connu, avant la synchro des relations : feuille montrée à un·e ami·e, `request` envoyé au lieu de `accept` → fixed : `consumeInvitation(from:relationsAreSynced:)` attend `hasCompletedFirstSync(.community)`, deux tests `TabRouterTests`.
- 🟡 `View+invitationSheet.swift:27` — [correctness] invitation consommée seulement à `onAppear` : rien quand le profil de X est déjà affiché → fixed : `.onChange(of: router.invitingUserId, initial: true)` et sur la synchro.
- 🟡 `View+invitationSheet.swift:29` — [correctness] (round 2) un profil de X sur un autre onglet pouvait prendre l'invitation → fixed : `isOnScreen` posé par `onAppear` / `onDisappear`.
- 🟡 `InvitationSheet.swift:98` — [style] `#Preview` sans `UserModel` → fixed, plus un aperçu « Demande reçue » (`User.mock(relation:)`).
- 🟡 `page.py:181` — [style] tu et vous mêlés sur la page d'invitation → fixed : « Ton compte inventaire.io fonctionne dans l'app. », autres pages identiques.
- 🟡 `0108-personal-invite-link.md` — [correctness] (round 3) chemin `accept` et garde `isOnScreen` absents de la doc → fixed.
- Autofix : 3 rounds, build ✅, TabRouterTests + DeepLinkTests 55/55, serveur 112 OK. LENSES style ✓ · elegance ✓ · structure ✓ · correctness ✓.
- Accepté : relations jamais synchronisées (hors ligne) et profil quitté → l'invitation reste en attente, peut s'afficher à une visite ultérieure du profil de X.
- Le serveur de liens a changé (`page.py`) : redéployer après fusion.

## Verification

manual validation — not run by agent

round 2: manual validation — not run by agent (live /invite/OlivierB seen rendered in a browser after the deploy)

## Feedback

### Round 2 — 2026-12-21

- **Asked:** « la page web est pas jolie. l'avatar du user devrait croppé en cercle comme sur l'App ; on a plusieurs fois les numéros 1. et 2. »
- **Triage:** defect. The page and `landing.css` on the server were right; the browser still held the stylesheet of the previous deploy (`max-age` 24 h), so the invitation's rules (round photo, numbered steps without the list's own numbers) were missing.
- **Changes:** the page names its stylesheet as `landing.css?v=<first 12 hex of its sha256>` (`PageURLs.stylesheet`, built once in `Site`), so every deploy that changes the CSS reaches browsers at once; the server ignores the query. Tests updated, 112 OK. Link server redeployed (page cache purged by `deploy.sh`).
- **Review:** deferred → `/wa-validate`.
- **Verify:** manual validation — not run by agent.
- **Rule captured:** none.
- **Hunks:** inline — `scripts/deeplinks/preview/app/page.py`, `app/site.py`, `tests/test_page.py`, `tests/test_site.py`.
