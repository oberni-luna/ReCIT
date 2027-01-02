# Adding a book to my inventory from the book screen, on Android

Closed on 2027-01-02, task [#243](https://github.com/oberni-luna/ReCIT/issues/243),
PR [#255](https://github.com/oberni-luna/ReCIT/pull/255) onto `sprint/android-1-7`.
The Android port of iOS [0107](0107-add-to-inventory-from-the-book-screen.md), on `Recit_Android/`.

When neither I nor anyone in the store has an edition, the Fiche livre shows a full-width « Ajouter à l'inventaire ».
Before, the only way to add the book from this screen was the « … » menu.

## What it does

- **Where**: under the summary and the authors, before the other editions.
- **When**: I have no copy of this edition and the store holds nobody else's. A friend's copy of another edition of
  the same work does not hide the button.
- **No flash**: the button waits until the copies of this very edition have been read, and until my inventory's first
  sync has ended, whether it landed or failed.
- **The add is not optimistic.** The button spins, then goes away as « Dans mon inventaire » appears, and the snackbar
  says « Ajouté à ton inventaire ». A failure is said in the snackbar and leaves the button.
- The « … » menu and a row's long press make the same add. While one is running, the button spins too.

## Technical surface

- `data/inventory/BookAdditionRule.kt` decides between the cases of `BookAdditionButton` (`Absent`, `Offered`,
  `Running`), in pure Kotlin.
- `ui/book/BookAddToInventorySection.kt` draws the button, tagged `e2e.book.addToInventory.cta`.
- `BookActions.addToInventory` is the one add behind the three ways in. `InventoryRepository.addBook` ignores a second
  call while the first one runs, or when Room already holds a copy of mine.
- `BookViewModel` reads the copies again when an add ends. Without that, the button showed its label again for a moment
  after a successful add.

## Differences from iOS

- inventaire.io is not asked first whether I already hold a copy, as iOS does since
  [0114](0114-shared-book-after-install.md). A copy missing from Room can therefore be duplicated.
- The « … » menu still offers the add during a first sync.
- A copy whose owner is not in the store does not hide the button.

## Tests

`BookAdditionRuleTest` (9). Build green, 829 tests at the end of the task.

## Not done, not verified

- **Build and unit tests only** in the task. Nothing was seen on screen after the review fix, and no copy was added on
  inventaire.io.
- The end-to-end scenario waits for « Partager » before it taps the menu's line, because the button has the same words.
  That change compiles; the scenario has not been run since.
