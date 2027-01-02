# Following an Échange, on Android

Closed on 2027-01-02, task [#48](https://github.com/oberni-luna/ReCIT/issues/48),
PR [#263](https://github.com/oberni-luna/ReCIT/pull/263) onto `sprint/android-1-7`.
Until now Android could only send a request ([0072](0072-android-transaction-request.md)). This ports the rest of iOS's
Échanges, with the friend's tab of [0086](0086-a-friends-transactions-tab.md).

## What it does

- **The Profil** lists the Échanges under way, then « Tous les échanges »: those under way, then those that are over, the
  latest action first.
- **An Échange** shows its book, then its steps and messages in order. Pinned under them: the step my side can take
  (« Accepter », « Confirmer », « Terminer »), a message, and behind « Plus d'actions » refusing or cancelling, which
  asks first. Once it is over, only « Signalement » is left ([0123](0123-android-reporting.md)).
- **A message or an action shows at once.** A refusal puts the former state back and says so.
- **A friend's profile** gains « Échanges • N » between Listes and Présentation, with a dot while one is unread. Mine
  keeps three tabs.
- **After a request**, the snackbar offers « Voir », which opens the Échange.

## Technical surface

- `data/TransactionRepository.kt` and `data/transactions/`, where `TransactionStateMachine` is pure Kotlin. Screens in
  `ui/transactions/`, and `ui/network/UserTransactionsPage.kt`.
- **Room 3 → 4** by AutoMigration: two new tables, `transactions` and `transaction_messages`.
- Writes are optimistic ([ADR 0001](../adr/0001-swiftdata-reactive-optimistic.md)) and leave one after the other on one
  Échange. `TransactionWrites` keeps a sync from putting an older state back over one.
- A sync stops storing once its reader has signed out. Before the review, the next account could see the former one's
  Échanges.
- **Unread**: in inventaire.io's source, `read.<role> = true` means that this side has read. Android follows it, and
  opening an Échange marks it as read. iOS has the flag inverted.
- **A gift or a sale ends at « Confirmé »**, since the server accepts « Retourné » for a loan only.
- `CapsuleTabsLayout`: four tabs do not fit a 360 dp screen, so the words' padding shrinks from 12 to 4 dp, then the row
  scrolls. This holds for every `CapsuleTabs`.

## Differences from iOS

- iOS still offers « Terminer » on a gift or a sale, which the server refuses. It is to be fixed there.
- An Échange whose copy is not in the store still shows, from the server's snapshot of the book.

## Tests

`TransactionRepositoryTest` (17), `TransactionStateMachineTest` (7), `TransactionSectionsTest` (7),
`TransactionThreadTest` (4), `CapsuleTabsLayoutTest` (4), `AppDatabaseSchemaTest` (4). Build green, 877 tests at the end
of the task.

## Not done, not verified

- **No Échange was ever acted on for real.** Build and unit tests only in the task; nothing was seen on screen after the
  review fixes.
- **The migration was compared by schema**, not run on a device over an existing install.
- The account deletion screen does not count the Échanges under way.
- The end-to-end scenario showed the Profil's Échanges on 2027-01-02. With several under way, the Profil opened scrolled
  to its end: the account arrived after the list had settled on « À propos ». The account's item is now always there.
