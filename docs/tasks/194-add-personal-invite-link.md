---
issue: 194
status: todo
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

## Review

## Verification

## Feedback
