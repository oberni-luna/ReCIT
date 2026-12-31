---
issue: 216
status: to-close
wiki: [[features/0092-entity-deep-links]], [[features/0097-hidden-link-opening]], [[features/0108-personal-invite-link]]
note: Recevoir un livre quand on a déjà l'app.
created: 2026-12-30
---

## Context / Decisions

- **Bloqué par** #215.
- **Maquettes** : Figma, page « Partage d'un livre » (`1369:944`, fichier `S7IvC6GvlcUFe5IgbtvQq6`) : `R1` (`1371:912`), `R2` (`1371:1034`), `R3` (`1371:1132`). Composant `Share / Sender Card` (`1369:907`).
- **Carte « Partagé par »** sous le titre de la Fiche livre ouverte par un lien avec `from` : photo, « Partagé par », nom.
  - Pas ami·es : « Ajouter à mes ami·es » sous le nom.
  - Demande déjà envoyée : « Demande envoyée ».
  - Ami·es : le nom seul.
  - La carte ne s'affiche que pour cette ouverture. La même Fiche livre ouverte ailleurs ne la montre pas.
- « Ajouter à mes ami·es » passe par `UserModel`, optimiste. Si la personne m'avait déjà demandé·e, le bouton accepte sa demande, comme la Feuille d'invitation (#194).
- Mon propre lien, un `from` inconnu ou le réseau coupé : pas de carte, la Fiche livre reste normale. Le livre n'attend jamais la carte.
- La carte attend la première synchronisation des relations, comme l'invitation : avant, tout le monde aurait l'air d'inconnu.
- Toucher le nom ouvre le Profil de l'expéditeur·ice.
- Le lien reçu déconnecté·e garde `from` jusqu'à la connexion, et sous une feuille il suit la feuille du lien (0097).
- **Hors périmètre** : l'emprunt, Android.

## Acceptance criteria

- [ ] Lien d'une personne qui n'est pas mon ami·e → Fiche livre avec « Partagé par <nom> » et « Ajouter à mes ami·es ».
- [ ] « Ajouter à mes ami·es » → la carte dit « Demande envoyée ».
- [ ] La personne m'avait déjà demandé·e → le bouton nous rend ami·es tout de suite.
- [ ] Lien d'un·e ami·e → le nom, sans bouton.
- [ ] Mon propre lien → Fiche livre sans carte.
- [ ] `from` inconnu d'inventaire.io → Fiche livre sans carte ni erreur.
- [ ] Le même livre ouvert depuis l'inventaire ensuite → pas de carte.
- [ ] Lien touché déconnecté·e, puis connexion → Fiche livre avec la carte.
- [ ] Un `from` falsifié n'accepte aucune amitié sans toucher le bouton.

## Implementation

stacked on: wa/215-add-sender-to-book-links @ bb801ed7

- `SenderCard` (`Features/Components/`) : la carte, avec des valeurs simples seulement. #218 la reprend dans l'App Clip.
- `SenderCardState` (`Model/DeepLink/`) : la règle pure. Pas de carte pour mon lien ou avant la synchronisation des relations.
- `BookSenderSection` charge l'expéditeur·ice par `getOrFetchUser(username:)`, une fois le livre à l'écran. Échec ou nom inconnu → pas de carte.
- `BookHeaderSection` : l'en-tête sort de `BookDetailView`, dont la longueur est figée dans la baseline SwiftLint.
- `NavigationDestination.book(anchor:senderUsername:)` : l'expéditeur·ice voyage avec l'ouverture, pas dans un état partagé. Le même livre ouvert ailleurs est une autre ouverture.
- `InvitationAnswer.befriend(_:)` : demander ou accepter. La Feuille d'invitation passe aussi par lui.
- Une œuvre reçue ouvre toujours la Fiche livre de sa meilleure édition, avec la carte.
- Build ✅. Tests ✅ : `ReCIT_iOSTests` complet, 1547 passés, en français.

## Review

Round `validation`, 2026-12-31, sur tout le diff : style ✓ · elegance ✓ · structure ✓ · correctness ✓. Un point corrigé, relecture propre.

- 🟡 `BookSenderSection` : la carte affichait l'objet rendu par le modèle. `BookSenderCardSection` lit maintenant la personne dans le magasin, par `@Query`. Même comportement.
- Build ✅. Tests ✅ : `ReCIT_iOSTests` complet, en français.

## Verification

Vu sur simulateur avec une API simulée et un magasin en mémoire, jamais contre inventaire.io :

- ✅ Pas ami·es → bouton, puis « Demande envoyée ». Demande reçue → ami·es au toucher. Ami·e → le nom seul, en sombre.
- ✅ Mon lien et `from` inconnu → pas de carte. Même livre depuis l'inventaire → pas de carte.
- ✅ Lien reçu déconnecté·e → la carte après la connexion, simulée. Lien sur une feuille → la carte aussi.
- ✅ Demande reçue et aucun toucher → aucune amitié acceptée.
- ⏭ Vrai compte, vrai lien universel, réseau coupé, iOS 18 : non vus.

## Feedback
