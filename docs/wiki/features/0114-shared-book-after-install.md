# The App Clip's book, once the app is installed

Closed on 2026-12-31, task [#221](https://github.com/oberni-luna/ReCIT/issues/221), PR #230, sprint « Partage de
livre ». iOS only. Tested by the user on an iPhone with TestFlight.

Installing the app from the App Clip ([0113](0113-app-clip.md)) no longer loses the book: the app opens signed in, on
the same book, with « Partagé par ».

## What it does

- **First launch**: a waiting screen (cover, « Bienvenue, <nom> », progress) while my inventory is read, then the Fiche
  livre. 10 seconds at most: a failed or slow sync opens the book anyway.
- **No account in the App Clip**: welcome, sign in, then the book. Offline: the tabs, and the book at the next launch.
- The second launch is a normal one. A real link received meanwhile replaces the App Clip's book.
- **« Ajouter à l'inventaire » no longer makes a second copy.**
  - The button and the « … » entry appear only once my account and my inventory have been read.
  - Every add asks inventaire.io first. No answer, nothing added. Already mine, it says so and the button goes.
  - A second add of the same book while the first runs is ignored.

## Technical surface

- `AppClipArrivalModel` and `AppClipArrivalPhase` (`Arrival/`): waiting, opening, over, each with a limit. The book goes
  through `TabRouter`'s waiting link, like any other.
- `AppClipHandoff` in the App Group is emptied when the book is asked for, never before.
- `SyncStatusStore.hasMyInventorySyncEnded`: this session's sync has ended, well or not.
- `InventoryModel.addBook` returns a `BookAdditionOutcome`; `BookAdditionRule` says when the add is offered.

## Pitfalls

- **An App Group moves SwiftData's default store.** `ModelConfiguration.appStore` keeps it in the app's container;
  without it, an update starts on an empty store. #214 must never ship without this.
- After « Ce livre est déjà dans ton inventaire », the copy shows only once a sync brings it in.

## Known limits

- The Scanner still adds without asking inventaire.io.
- An app offloaded by iOS, not deleted, still holds the old account's data when the App Clip's session arrives.
