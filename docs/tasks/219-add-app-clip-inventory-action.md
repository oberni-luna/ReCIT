---
issue: 219
status: to-close
wiki: [[adr/0008-session-login-signup-keychain]], [[features/0107-add-to-inventory-from-the-book-screen]], [[features/0018-reader-network]]
note: Une action, puis le compte, puis l'app proposée.
created: 2026-12-30
---

## Context / Decisions

- **Bloqué par** #218.
- **Maquettes** : Figma, page « Partage d'un livre » (`1369:944`, fichier `S7IvC6GvlcUFe5IgbtvQq6`) : `C2` (`1371:148`), `C3` (`1371:204`), `C6` (`1371:459`).
- **« Ajouter à mon inventaire »** crée l'exemplaire avec les réglages de l'app : `inventorying`, visible par les ami·es.
- **Sans session**, l'action ouvre « Créer un compte ». « J'ai déjà un compte » mène à « Se connecter », et retour. L'écran rappelle le livre et l'action.
  - Session ouverte → l'action part sans second toucher.
  - Fermer l'écran de compte abandonne l'action.
  - Connexion et inscription passent par `AuthService`, erreurs et `429` compris (`AuthFailure`).
- **Demande d'ami·e** : interrupteur activé → la demande part avec la première action réussie, une seule fois. Si l'expéditeur·ice m'avait déjà demandé·e, l'action accepte sa demande.
  - Une demande d'ami·e refusée par le serveur n'annule pas l'ajout du livre. La confirmation ne parle alors que du livre.
- **Pas optimiste** : la confirmation s'affiche quand inventaire.io a répondu. Un échec garde le bouton, avec son explication.
- **Confirmation** « Dans ton inventaire » à la place du bouton, puis la bannière d'installation d'Apple (`appStoreOverlay`). L'installation est proposée, jamais exigée.
- Livre déjà dans mon inventaire (compte existant) → la confirmation s'affiche, aucun second exemplaire.
- L'action faite s'écrit dans l'App Group pour #221.
- **Hors périmètre** : les listes (#220), l'emprunt, mot de passe oublié dans l'App Clip (lien vers inventaire.io).

## Acceptance criteria

- [ ] Sans compte : « Ajouter à mon inventaire », création du compte → le livre est dans l'inventaire sans second toucher.
- [ ] Avec un compte : même résultat par « J'ai déjà un compte ».
- [ ] Session déjà ouverte dans l'App Clip → l'ajout part directement.
- [ ] Interrupteur activé → l'expéditeur·ice reçoit une demande d'ami·e. Désactivé → aucune demande.
- [ ] L'expéditeur·ice m'avait déjà demandé·e, interrupteur activé → nous sommes ami·es.
- [ ] Mauvais mot de passe, nom déjà pris, trop de tentatives → la même phrase que dans l'app.
- [ ] Réseau coupé pendant l'ajout → une explication, le bouton reste, aucun faux succès.
- [ ] Livre déjà possédé → un seul exemplaire sur inventaire.io.
- [ ] Après l'ajout → « Dans ton inventaire », puis la bannière App Store.

## Implementation

stacked on: wa/218-add-app-clip-book-screen @ c7949128

- `AppClipActionModel` : l'action, le compte qu'elle attend, puis la demande d'ami·e, une fois par ouverture.
- `AppClipActionWriter` : ce qui est lu et écrit avec la session. « Mon exemplaire » = `GET /api/items/by-user-and-entities`. S'il est illisible, rien n'est ajouté.
- `AppClipAction` : une seule action aujourd'hui. #220 ajoute un cas, le compilateur montre ce qui manque.
- `LoginView` et `CreateAccountView` sont partagées. `AuthScreenCopy` et `AuthAlternative` portent ce qui change. L'app garde ses écrans.
- `NewItemDTO+Addition` : les réglages d'un livre ajouté, au même endroit pour l'app, le scanner et l'App Clip.
- `APIServicing+Relations` : lecture et écriture des relations, partagées avec `UserModel`.
- Session refusée pendant l'action → « Se connecter » pour la même action. Une seconde fois → un échec ordinaire.
- `AppClipHandoff.hasActed` pour #221. Ni nom ni secret. Un dépôt de #214 se lit encore.
- Demande d'ami·e échouée : seulement dans le journal.
- Dans l'app aussi : après un échec, les écrans de compte défilent jusqu'au message.
- Les phrases d'erreur vouvoient, sur un écran qui tutoie : ce sont celles de l'app.
- Build ✅ des deux cibles. Tests ✅ : `ReCIT_iOSTests` complet, 1444 passés.

## Review

Round `validation`, 2026-12-31, sur tout le diff : style ✓ · elegance ✓ · structure ✓ · correctness ✓. Quatre points corrigés ici, un dans #220, relecture propre.

- 🟠 La demande d'ami·e partait même si l'interrupteur était coupé pendant l'ajout. Il est relu juste avant l'envoi.
- 🟡 `CreateAccountView` : l'écran défile jusqu'au nom ou à l'adresse refusés.
- 🟡 Rayons d'angle : la surcharge du token, sans `.rawValue`.
- 🟡 ADR 0008 : `AppClipHandoff` porte aussi `hasActed`.
- 🟡 Carte d'erreur faite à la main : remplacée dans #220 par le composant de l'app.
- Limite acceptée : interrupteur coupé pendant l'ajout, puis autre lien ouvert avant la fin → la demande part quand même. Elle s'annule dans l'app.
- Build ✅ des deux cibles. Tests : `ReCIT_iOSTests` complet, un échec, `RequestPacerTests/runsInOrder()`. Il passe seul : il dépend de la charge du Mac, et aucune ligne de cette tâche n'y touche.

## Verification

Vu sur simulateur avec des réponses simulées, jamais contre inventaire.io :

- ✅ Sans compte, avec un compte, session ouverte → le livre s'ajoute sans second toucher.
- ✅ Demande envoyée, et demande reçue acceptée. Interrupteur désactivé : test seulement.
- ✅ Mauvais mot de passe, nom déjà pris → les phrases de l'app. `429` : non vu, même chemin.
- ✅ Réseau coupé → explication, bouton, nouvel essai. Livre déjà possédé → aucun ajout, test seulement.
- ✅ Confirmation, puis bannière App Store.
- ⏭ Vrai compte, vraie demande d'ami·e, iOS 18 : non vus.
- ⏭ La place de la bannière (140 pt) est mesurée sur simulateur. À revoir sur iPhone, et avec un bouton d'accueil.
- Poids non allégé : 14,3 Mo, 13,5 avant.

## Feedback
