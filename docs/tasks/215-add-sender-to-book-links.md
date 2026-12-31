---
issue: 215
status: to-close
wiki: [[features/0096-share-links]], [[features/0092-entity-deep-links]]
note: Le lien partagé ne dit pas qui l'envoie.
created: 2026-12-30
---

## Context / Decisions

- **Lien** : `https://link.exlibris.lunabee.ovh/entity/<uri>?from=<username>&item=<id>`. Source : [doc « partage d'un livre par lien et App Clip »](https://claude.ai/artifact/1KvFjXW5DwyBWy1otHhFTD).
- `DeepLink.entity` porte `from` et `item`, facultatifs. L'aller-retour `url` / `init?(url:)` reste vrai.
- `from` et `item` passent les mêmes expressions strictes que `/users/` et `/items/`. Un paramètre invalide est ignoré, le livre s'ouvre quand même.
- `from` n'est pas une preuve : n'importe qui peut l'écrire. Il préremplit une demande d'ami·e, il n'en accepte jamais une.
- **Fiche livre** : « Partager » ajoute toujours `from`. Il ajoute `item` seulement si l'exemplaire est à moi, à prêter, et visible par d'autres.
  - `item` part dès ce sprint, même si l'emprunt vient après : les liens déjà envoyés le porteront.
- **Livre d'une liste** : « Partager » envoie le livre (`/entity/<œuvre>`), plus `/lists/<id>/element/<id>`. Les anciens liens de ce type s'ouvrent toujours.
  - Une liste d'auteur·ices garde son lien actuel.
- Les liens vers inventaire.io (`webURL`) ne portent pas ces paramètres.
- Rien à changer côté serveur : nginx et l'aperçu lisent le chemin seul.
- **Hors périmètre** : lire `from` à l'arrivée (#216), les liens d'auteur·ice, Android.

## Acceptance criteria

- [ ] Fiche livre, « Partager » → le lien contient `from=<mon nom>`.
- [ ] Mon exemplaire à prêter et visible par les ami·es → le lien contient aussi `item`.
- [ ] Mon exemplaire seulement inventorié, ou visible par moi seul·e → pas d'`item`.
- [ ] Fiche livre d'un exemplaire d'ami·e → pas d'`item`.
- [ ] Livre choisi dans une liste, « Partager » → un lien `/entity/`, pas `/lists/`.
- [ ] L'app 1.13.2 ouvre le nouveau lien sur le bon livre.
- [ ] `from=a%26autocreate=true` ou `item=zzz` → le livre s'ouvre, le paramètre est ignoré.
- [ ] Le lien s'affiche avec le même aperçu qu'avant dans Messages.
- [ ] `DeepLinkTests` couvre l'aller-retour et les paramètres refusés.

## Implementation

- `DeepLink.entity(uri:from:item:)` : `from` et `item` facultatifs, lus et écrits avec les expressions strictes existantes. Un paramètre invalide est écarté seul. D'un paramètre répété, seul le premier compte.
- `DeepLink.book(uri:sentBy:copy:)` (`DeepLink+Book.swift`) : le seul endroit qui construit le lien d'un livre. Fiche livre, Œuvre et liste passent par lui.
- `InventoryItem.isBorrowable(from:)` : exemplaire à moi, à prêter, avec une visibilité non vide.
- `EntityListItem.shareLink(in:sentBy:)` : une liste d'œuvres envoie `/entity/`, une liste d'auteur·ices garde son lien. La ligne « Partager » s'affiche dans les mêmes cas qu'avant.
- La page Œuvre envoie `from`, jamais `item`.
- Mon utilisateur·ice pas encore connu·e → lien sans `from`, le bouton reste.
- Limite : une visibilité `group:<id>` est perdue au décodage de l'exemplaire. Un exemplaire visible par un seul groupe n'a donc pas d'`item`.
- Limite : la bannière App Store de la page de téléchargement passe un lien sans paramètres. L'app ouverte par elle ne reçoit pas `from`.
- Build ✅. Tests ✅ : `ReCIT_iOSTests` complet, 1524 passés, en français. Sur un simulateur en anglais, `WorkEditionResolverTests.resolvesTheFrenchEdition` échoue, sans lien avec cette tâche.

## Review

Round `validation`, 2026-12-31, sur tout le diff : style ✓ · elegance ✓ · structure ✓ · correctness ✓. Un point corrigé, relecture propre.

- 🟡 `BookActions` : avec deux exemplaires du même livre, `item` pouvait manquer dans le lien. `Edition.borrowableCopy(from:)` prend le premier exemplaire à prêter, par identifiant.
- Écarté : retirer le type sur `@Environment`. SwiftLint l'exige, `CLAUDE.md` dit l'inverse.
- Build ✅. Tests ✅ : `ReCIT_iOSTests` complet, en français.

## Verification

- ✅ `DeepLinkTests` et `BookShareLinkTests` : aller-retour, paramètres refusés, règle de l'exemplaire, lien d'une liste.
- ✅ Aperçu du lien : le serveur répond les mêmes balises `og:` avec et sans les paramètres. Pas regardé dans Messages.
- ⏭ Tout ce qui demande un compte connecté : non vu à l'écran, prouvé par les tests seuls.
- ⏭ App 1.13.2 : non lancée. Son code lit le chemin seul et ignore les paramètres.

## Feedback
