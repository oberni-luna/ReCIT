---
issue: 218
status: to-close
wiki: [[features/0101-app-download-page]], [[features/0092-entity-deep-links]], [[features/0099-link-previews]]
note: Sans l'app, on arrive sur la Page de téléchargement, pas dans un App Clip.
created: 2026-12-30
---

## Context / Decisions

- **Bloqué par** #214, #215.
- **Maquettes** : Figma, page « Partage d'un livre » (`1369:944`, fichier `S7IvC6GvlcUFe5IgbtvQq6`) : `C0` (`1371:4`), `C1` (`1371:58`, sombre `1371:568`), `C7` (`1371:537`). Image App Store Connect (`1371:2405`), spec (`1371:2411`).
- **Fiche livre allégée** : couverture, titre, carte « Partagé par », résumé, auteur·ice. Lisible sans compte.
  - Lecture par les requêtes publiques d'inventaire.io, sans SwiftData.
  - Une œuvre ouvre sa meilleure édition, comme dans l'app.
- **Carte « Partagé par »** : l'interrupteur « Demander en ami·e » est activé, visible avant toute action. Rien ne part tant qu'aucune action n'est faite. `from` absent ou inconnu → pas de carte.
- **Boutons** « Ajouter à mon inventaire » et « Ajouter à une liste » : branchés par #219 et #220. Ils n'apparaissent pas avant.
- **Erreur** : « Ce livre ne s'ouvre pas », « Réessayer », « Voir sur inventaire.io ». Un lien d'auteur·ice, que l'App Clip ne sait pas montrer, donne « Voir sur inventaire.io » seul.
- **Serveur** (`scripts/deeplinks/`)
  - `apple-app-site-association` gagne `appclips` avec `VH79XGK7M2.studio.lunabee.nouveau-recit.Clip`.
  - `page.py` ajoute `app-clip-bundle-id` et `app-clip-display=card` à la balise `apple-itunes-app`, sur les pages d'un livre `/entity/` seulement.
- **App Store Connect** : « Un livre pour toi », « Garde-le dans ton inventaire ou dans une liste. », action « Ouvrir », image 1800 × 1200 sans texte.
- L'App Clip tutoie. Ses chaînes existent en français et en anglais.
- Le déploiement du serveur attend que l'App Clip soit publié : avant, la balise annoncerait une carte qui n'existe pas.
- **Actions d'Olivier** : remplir l'expérience App Clip dans App Store Connect, valider le déploiement.
- **Hors périmètre** : se connecter, agir, l'emprunt, Android.

## Acceptance criteria

- [ ] iPhone sans l'app, lien dans Messages d'un contact → la carte iOS, puis la bonne Fiche livre, sans demande de compte.
- [ ] Le même lien ouvert dans Safari → la Page de téléchargement avec la carte App Clip.
- [ ] iPhone avec l'app → l'app s'ouvre, pas l'App Clip.
- [ ] Lien avec `from` → photo et nom de l'expéditeur·ice, interrupteur activé.
- [ ] Lien sans `from`, ou `from` inconnu → le livre, sans carte.
- [ ] Mode avion → « Ce livre ne s'ouvre pas ». Réseau revenu, « Réessayer » → le livre.
- [ ] Livre inconnu → « Voir sur inventaire.io » ouvre la page.
- [ ] Pages d'un livre : la balise contient l'App Clip. Pages d'une liste ou d'un profil : balise inchangée.
- [ ] Clair, sombre et grande taille de texte lisibles.
- [ ] L'App Clip pèse moins de 15 Mo dans le rapport App Thinning.

## Implementation

stacked on: wa/216-show-who-shared-a-book @ 2a3bb5fe
merged in: wa/214-prove-app-clip-session-handoff

- `AppClipModel` : l'état de l'écran. Une réponse arrivée après un autre lien est jetée.
- `AppClipBookReader` : les lectures publiques, sans cookie ni SwiftData. Le livre s'affiche d'abord ; résumé, auteur·ice et expéditeur·ice arrivent ensuite.
- `Model/AppClip/` : les valeurs de l'App Clip, testées par la cible de l'app.
- Les règles de l'app sont partagées, pas copiées : `LinkedEntityType`, `EditionTitle`, `APIServicing.extract`, `APIServicing.user(named:)`, `UserDTO.avatarURL`.
- Les dessins aussi : `EntityHeaderView`, `EntitySummaryText`, `EntityAuthorLabel`, `SenderCard`, `EmptyStateView` (seconde action).
- `EntityModel` : meilleure édition et résumés passent dans deux extensions, la longueur du fichier étant figée par la baseline.
- Toutes les images passent par `URLSession.cookieless`, dans l'app aussi : aucune n'a besoin de la session.
- Nuke, déjà dans le projet, est lié à l'App Clip.
- Écrans provisoires de #214 supprimés. `AppClipHandoff` et `AuthModel` inchangés.
- Serveur : `appclips` dans l'AASA, balise sur les pages d'un livre. Rien n'est déployé.
- Build ✅ des deux cibles. Tests ✅ : `ReCIT_iOSTests` complet, 115 tests Python.

## Review

Round `validation`, 2026-12-31, sur tout le diff : style ✓ · elegance ✓ · structure ✓ · correctness ✓. Trois points corrigés, un écarté, relecture propre.

- 🟡 Un livre sans titre s'affichait « Unknown ». Il s'affiche « Sans titre » ou « Untitled » (`AppClipBook.displayTitle`).
- 🟡 `appClip.viewOnInventaire` passe dans `AccessibilityID`.
- 🟡 `PaintedEmptyStateButtonLabel` : le libellé du bouton devient une vue à part.
- Écarté : « Voir sur inventaire.io » coupé à la plus grande taille de texte. #176 a décidé une seule ligne pour tous les gros boutons.
- Build ✅ des deux cibles. Tests ✅ : `ReCIT_iOSTests` complet, en français.

## Verification

App Clip lancé sur simulateur, livres lus sur la vraie API publique, expéditeur·ice simulé·e :

- ✅ ISBN et œuvre → le bon livre, sans demande de compte. `from` → la carte, interrupteur activé.
- ✅ `from` inconnu → le livre, sans carte. Échec puis « Réessayer » → le livre (échec simulé).
- ✅ Livre inconnu, auteur·ice, liste → « Voir sur inventaire.io » seul. Clair, sombre, grande taille.
- ⏭ Carte iOS dans Messages et Safari, app installée : demandent un App Clip publié et un iPhone.
- ⏭ App Thinning : demande une archive signée. L'app non allégée pèse 13,5 Mo, 11,4 avant.
- ⏭ Fiche livre de l'app après le partage des dessins : demande un compte.
- À savoir : « Voir sur inventaire.io » est coupé à la plus grande taille de texte.
- À savoir : la carte de Safari reçoit l'adresse sans `from`. À vérifier sur iPhone.

## Feedback
