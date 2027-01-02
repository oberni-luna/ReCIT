# Adding a book to my inventory from the book screen

Closed on 2026-12-20, task [#196](https://github.com/oberni-luna/ReCIT/issues/196), PR #198. iOS only;
the Android port is [0117](0117-android-add-to-inventory-from-the-book-screen.md).

When neither I nor anyone I know has a book's edition, the Fiche livre shows a large primary button,
« Ajouter à l'inventaire ». It sits under the summary and authors card. Before this, the only way to add the
book from this screen was the « … » menu.

## What it does

- **When it shows.** Two conditions, both about this edition (not its work):
  - I have no copy of it.
  - The store holds no other copy of it, so « Dans la communauté » is absent.
  A friend who owns another edition of the same work does not hide the button.
- **Where.** In a section of its own, right after the header (`headerSection`) and before « Autres éditions ».
  No cell background: the button sits on the screen's ground.
- **The button.** It reuses the existing label `action.add_to_inventory`, « Ajouter à l'inventaire ». The
  « … » menu and the scanner use the same string. It spins while the request runs (`AsyncButton`).
- **The add is not optimistic.**
  - It calls `inventoryModel.postNewItem` with transaction `.inventorying` and visibility `[.friends]`, the same
    as the « … » menu.
  - When it succeeds, the copy is in the store, so the button goes away and « Dans mon inventaire » appears.
    A SnackBar says « Ajouté à ton inventaire ».
  - When it fails, an error SnackBar shows and the button stays.
- **Tutoiement.** `edition.added_to_inventory` now reads « Ajouté à ton inventaire », and the scanner shows the
  same text. `edition.error.add_failed` also changed to « ton », although no code uses it.

## Technical surface

- `Features/Book/BookInventoryAddition.swift`: the single add, a `@MainActor` struct holding
  `InventoryModel`, `UserModel`, `ModelContext` and `SnackBarAction`. The « … » menu (`BookActionsModifier`)
  and the button both call `add(_:)`. The menu's private `addToInventory(edition:)` is gone.
- `Features/Book/BookAddToInventorySection.swift`: the section with the primary `AsyncButton`.
  Accessibility identifier `e2e.book.addToInventory.cta`. The menu keeps `e2e.book.addToInventory`.
- `BookDetailView.othersItems(of:)`: the filter of other people's copies, extracted from `communitySection`.
  The community section and the button now read the same filter.

## Not done

- No e2e step uses `e2e.book.addToInventory.cta`. The scenario still adds through the « … » menu.
- No unit test: the condition is two store reads, and the add was moved without being changed.
