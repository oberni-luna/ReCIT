---
issue: 196
status: todo
wiki: [[features/0080-a-private-note-on-my-copy]], [[features/0090-where-to-find-a-book]]
note: « Quand un livre n'est ni dans mon inventaire, ni chez aucun de mes amis, je voudrais un CTA "Ajouter à mon inventaire" en dessous de la card de la description + auteurs. »
created: 2026-12-20
---

## Context / Decisions

> Quand un livre n'est ni dans mon inventaire, ni chez aucun de mes amis, je voudrais un CTA "Ajouter à mon inventaire" en dessous de la card de la description + auteurs.

**Périmètre.** iOS seulement. Le port Android fera une autre tâche.

**Quand le bouton s'affiche.** On regarde cette édition, pas l'œuvre. Il faut deux conditions :
- je n'ai pas d'exemplaire de l'édition (`iOwn(edition) == nil`) ;
- aucun autre exemplaire n'est dans le store, donc la section « Dans la communauté » est absente (`othersItems.isEmpty` dans `BookDetailView.communitySection`).

Dès qu'un·e ami·e a cette édition, la communauté s'affiche et le bouton disparaît. Le menu « … » propose toujours l'ajout dans ce cas.

**Où.** Sur la Fiche livre (`BookDetailView`), juste sous la carte résumé + auteur·ices (`headerSection`), avant « Autres éditions ». Une section à elle, sans fond de cellule.

**Le bouton.**
- Grand bouton principal (`.buttonStyle(.primary())`), qui tourne pendant l'envoi (`AsyncButton`).
- Libellé : la clé existante `action.add_to_inventory`, « Ajouter à l'inventaire ». On ne la change pas : c'est plus court, et le menu « … » et le scanner la gardent.
- L'ajout est le même que celui du menu « … » (`BookActionsModifier.addToInventory`) : `inventoryModel.postNewItem`, transaction `.inventorying`, visibilité `[.friends]`. Le code est partagé, pas copié : on sort cette logique de `BookActionsModifier`, où elle est `private`, et le bouton et le menu l'appellent tous les deux.
- Pas optimiste : on attend la réponse du serveur, comme le menu aujourd'hui.

**Après le toucher.**
- Si l'ajout réussit :
  - le bouton disparaît et « Dans mon inventaire » apparaît, puisque l'écran lit le store (ADR 0001) ;
  - une SnackBar dit « Ajouté à ton inventaire ». La clé `edition.added_to_inventory` passe au tutoiement : elle disait « Ajouté à votre inventaire ».
- Si l'ajout échoue :
  - une SnackBar d'erreur s'affiche (`SnackBarView.error`) et le bouton reste ;
  - `edition.error.add_failed` passe aussi au tutoiement s'il est encore affiché quelque part.

**Code.**
- Nouvelle vue `Features/Book/BookAddToInventorySection.swift`.
- L'ajout partagé va où le brief de `/wa-code` le placera (par exemple sur `InventoryModel` ou dans `Features/Book/`), sans rien dupliquer.
- Identifiant `e2e.book.addToInventory.cta`. L'identifiant du menu, `e2e.book.addToInventory`, ne change pas.

## Acceptance criteria

- [ ] Fiche livre d'une édition que je n'ai pas et qu'aucun·e ami·e n'a : « Ajouter à l'inventaire » s'affiche en grand bouton principal sous la carte résumé + auteur·ices, avant « Autres éditions ».
- [ ] Même édition, déjà dans mon inventaire : pas de bouton, « Dans mon inventaire » s'affiche.
- [ ] Édition qu'un·e ami·e a, et pas moi : pas de bouton. « Dans la communauté » s'affiche, et le menu « … » propose toujours « Ajouter à l'inventaire ».
- [ ] Toucher le bouton : il tourne pendant l'envoi. En cas de succès, il disparaît, « Dans mon inventaire » apparaît et la SnackBar dit « Ajouté à ton inventaire ».
- [ ] Échec réseau : une SnackBar d'erreur s'affiche et le bouton reste.
- [ ] L'ajout par le menu « … » marche comme avant, avec la même SnackBar.

## Implementation

## Review

## Verification

## Feedback
