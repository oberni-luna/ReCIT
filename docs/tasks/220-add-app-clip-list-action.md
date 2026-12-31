---
issue: 220
status: to-close
wiki: [[features/0060-list-cover-flow]], [[features/0016-create-a-list-or-shelf-from-a-book]], [[features/0074-a-lists-visibility-in-its-form]]
note: La seconde action de l'App Clip.
created: 2026-12-30
---

## Context / Decisions

- **Bloqué par** #219.
- **Maquettes** : Figma, page « Partage d'un livre » (`1369:944`, fichier `S7IvC6GvlcUFe5IgbtvQq6`) : `C4` (`1371:250`), `C5` (`1371:370`).
- **« Ajouter à une liste »** s'affiche seulement si l'édition a une seule œuvre : une liste contient des œuvres.
- Sans session : l'écran de compte de #219, avec « Pour ajouter « … » à une liste. » et les boutons « Créer mon compte » et « Se connecter ». La feuille des listes s'ouvre ensuite.
- **Feuille** : « Nouvelle liste », puis mes listes d'œuvres par nom. Une liste qui contient déjà l'œuvre est grisée.
- **Aucune liste** : la feuille s'ouvre directement sur le nom de la nouvelle liste.
- Une liste créée ici prend la visibilité par défaut du formulaire de l'app.
- Liste créée mais ajout refusé : la liste reste, un nouvel essai ne la recrée pas.
- Confirmation « Dans « <liste> » ». L'autre action reste disponible, sous la bannière App Store. La demande d'ami·e suit la règle de #219.
- **Hors périmètre** : commenter, choisir la visibilité, les listes d'auteur·ices.

## Acceptance criteria

- [ ] Compte avec des listes → la feuille les montre, un toucher ajoute l'œuvre à la bonne liste.
- [ ] Compte neuf → un nom, « Créer et ajouter le livre » → la liste existe avec le livre.
- [ ] Liste qui contient déjà l'œuvre → grisée.
- [ ] Édition de plusieurs œuvres → pas de bouton « Ajouter à une liste ».
- [ ] Réseau coupé après la création de la liste, puis nouvel essai → une seule liste.
- [ ] Après une action réussie, inventaire ou liste → la bannière App Store, l'autre bouton en dessous.
- [ ] Après les deux → la bannière seule, une seule demande d'ami·e.
- [ ] La confirmation disparaît au bout de 5 secondes.
- [ ] Feuille fermée sans choisir → rien n'est ajouté.

## Implementation

stacked on: wa/219-add-app-clip-inventory-action @ 6a2887a6

- `AppClipRecommendationService` : trouve ma liste d'œuvres « Recommandations » ou « Recommendations », la crée s'il n'y en a pas, puis ajoute l'œuvre.
- Toutes les listes sont lues avant d'en créer une. Lecture incomplète → échec, rien n'est créé.
- `AppClipActionModel` : une action attend la fin de la précédente, même lancée depuis un autre lien. Deux ouvertures rapprochées ne créent ni deux listes, ni deux exemplaires.
- `AppClipProgress` : les actions faites, par ouverture du lien. La demande d'ami·e part avec la première seulement.
- `AppClipActionButtons` : la première action en bouton principal, l'autre sans fond.
- `AppClipStoreBannerSpace` : la place de la bannière App Store, mesurée.
- `APIServicing+Lists` : les requêtes des listes, partagées avec `ListModel`.
- `ListVisibility.newList` : la visibilité d'une nouvelle liste, « Moi seul·e », partagée avec le formulaire de l'app.
- `FailureBanner` : la carte d'erreur de « Nouveau livre », commune à l'app et à l'App Clip.

## Review

Round `validation`, 2026-12-31, sur tout le diff : style ✓ · elegance ✓ · structure ✓ · correctness ✓. Tout est corrigé, sauf la limite acceptée de #219. La relecture a trouvé une ligne de documentation, corrigée.

- 🟡 Un second lien ouvert pendant un ajout pouvait créer deux listes « Recommandations ». Une action attend maintenant la fin de la précédente.
- 🟡 `ListVisibility` passe dans `Model/UserData/`. `ListRowText`, reste de la feuille des listes, est supprimé.
- 🟡 `FailureBanner` : la carte d'erreur de « Nouveau livre » sert aussi à l'App Clip, avec son icône. Pas encore vue à l'écran.
- 🟡 Tests : `#require` à la place d'indices qui faisaient tomber toute la suite.
- 🟡 Bibliothèque Figma et fiche 0049 : le nouveau nom du composant.
- Build ✅ des deux cibles. Tests ✅ : `ReCIT_iOSTests` complet, 1662 passés, en français.

## Verification

Vu sur simulateur avec un serveur simulé, jamais contre inventaire.io :

- ✅ Listes par nom, avec leur nombre. Une touche ajoute le livre à cette liste seulement.
- ✅ Aucune liste → « Nouvelle liste » directement.
- ✅ Liste qui contient déjà le livre → grisée, « Déjà dans la liste » lu par VoiceOver.
- ✅ Édition de deux œuvres → pas d'action.
- ✅ Réseau coupé après la création, puis nouvel essai → une seule liste.
- ✅ Feuille fermée sans choisir → rien n'est envoyé.
- ✅ Sans compte, et session refusée → le compte, puis la feuille des listes.
- ⏭ Vrai compte, vraie liste, iOS 18 : non vus.
- Poids non allégé : 14 804 Ko, 14 312 avant.

## Feedback

### 2026-12-30, sur iPhone

- La confirmation disparaît seule au bout de 5 secondes. → fait
- Les boutons disparaissent après une première action : la suite, c'est installer l'app. → fait
- Rouvrir le même lien après une action repart de zéro.
- iOS propose d'enregistrer le mot de passe juste après une connexion. Les 5 secondes courent derrière cette fenêtre.
- Vu sur simulateur, clair et sombre. Build ✅ des deux cibles. Tests ✅ : 1639 passés.

### 2026-12-30, second retour sur iPhone

- L'autre bouton revient après une première action, sous la bannière App Store. → fait, remplace « les boutons disparaissent »
- Bannière en position surélevée (`bottomRaised`). Mesuré : les deux boutons tiennent en dessous, sur iPhone 17 et 17e.
- `AppClipStoreBannerSpace` : la place de la bannière, mesurée. Apple ne la donne pas.
- Le texte du bouton cesse de grandir à `xxxLarge` sous la bannière, comme celui d'Apple. Au-delà, elle le couvrirait.
- Après les deux actions, la bannière reste où elle est. Fermée à la main, elle ne revient pas.
- Vu sur simulateur, iOS 26, 27 et 18. Build ✅ des deux cibles. Tests ✅ : 1645 passés.

### 2026-12-30, troisième retour sur iPhone

- Le bouton restant n'a plus de fond : une échappatoire, l'app passe devant. → fait
- Avant toute action, « Ajouter à mon inventaire » reste le bouton principal.
- Le bouton sans fond ne répond que sur son texte. C'est le style partagé de l'app, non changé ici.
- Vu sur simulateur. Build ✅ des deux cibles. Tests ✅ : 1645 passés.

### 2026-12-30, quatrième retour sur iPhone

- « Ajouter aux recommandations » remplace « Ajouter à une liste » : un toucher, sans feuille ni choix de liste. → fait, remplace la feuille des listes et ses critères
- Le livre va dans ma liste d'œuvres « Recommandations » (ou « Recommendations »), sans tenir compte de la casse. Aucune → elle est créée, privée (confirmé par Olivier).
- Œuvre déjà dedans : même confirmation, rien n'est écrit. Listes illisibles : échec, jamais de création à l'aveugle. Un nouvel essai relit les listes, donc une seule liste.
- Ordre : recommandations en bouton principal, inventaire dessous, sans fond. Édition de plusieurs œuvres : inventaire seul, en bouton principal.
- Confirmations : « « <titre> » enregistré dans tes recommandations », « « <titre> » bien ajouté à ton inventaire ».
- Marge `.large` au-dessus de la couverture, dans l'App Clip seulement.
- Vu sur simulateur, clair et sombre, réponses simulées. Build ✅ des deux cibles. Tests ✅ : 1651 passés.
- ⏭ Connexion puis reprise de l'action : tests seulement. iOS 18 et petit iPhone non revus.
