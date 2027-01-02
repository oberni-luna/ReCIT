---
issue: 48
status: to-close
wiki: [[network]], [[android]], [[0086-a-friends-transactions-tab]], [[0072-android-transaction-request]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Android only sends a request (0072). This ports the rest: iOS `AppModels/Transaction`, `Model/Transaction`, `Features/Transactions`, 0086, and the Échange half of 0017.
- Sync and storage in Room: Échanges, their messages and actions, upserted by id, never deleted and reinserted (ADR 0001). A Room migration; the existing data survives. Signing out empties them.
- The state machine is pure Kotlin, same transitions and roles as iOS.
- Writes (message, accept, decline, confirm, return, cancel, mark as read) are optimistic through `OptimisticRunner`.
- Screens: « Toutes les transactions » from the Profil as on iOS, the Échange with its messages and actions, the « Échanges • N » tab of a friend's profile between Listes and Présentation, absent from mine.
- After a request is sent, the Échange is stored and its screen can be opened.
- The unread rule: check the `read` flags against inventaire.io's source before porting. iOS may have it inverted (0086); do the right thing here and say so in NOTES, leave iOS alone.
- « Signalement » in the Échange's « … », finished or not.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Profil → the Échanges, « En cours » then « Terminés », newest action first.
- An Échange shows its book, state, messages and the actions my role allows in that state; a finished one has none but « Signalement ».
- A message or an action shows at once; a refusal puts the former state back and says so.
- Friend's profile: four tabs, « Échanges • N », a dot when one is unread, an empty page at 0. Mine: three tabs.
- Updating the app over an existing install keeps the books and lists.
- Unit tests: state machine by role and state, sections, unread rule, DTO decoding, optimistic revert, Room migration schema.

## Implementation

stacked on: wa/246-add-android-reader-report @ cdceb45b

- Data: `data/TransactionRepository.kt`, `data/transactions/*`; Room 3 → 4 by AutoMigration, two new tables. Screens: `ui/transactions/*`, `ui/network/UserTransactionsPage.kt`.
- Unread: in inventaire.io's source, `read.<role> = true` means that side has read. iOS has it inverted; Android follows the server, and opening an Échange marks it as read (`PUT mark-as-read`), silently when it fails.
- A gift or a sale ends at `confirmed`: the server takes `returned` for a loan only. On Android it goes to « Terminés » without « Terminer ». iOS still offers a « Terminer » that the server refuses: a fix to open there.
- Other divergences from iOS: « X a confirmé la réception » names the requester; an Échange whose copy is not in the store still shows, from the server's snapshot; writes on one Échange leave one after the other; after a request the snackbar offers « Voir »; « Tous les échanges » has an empty state.
- `CapsuleTabs`: four tabs do not fit 360 dp at iOS's padding, so the words' padding shrinks from 12 to 4 dp, then the row scrolls. Holds for every `CapsuleTabs`.
- Not done: the count of ongoing Échanges on the account deletion screen; Listes can stay on « Synchronisation… » offline, as before.
- The migration was compared by schema, not run on a device.
- Build: `:app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 877 tests.

## Review

Round `validation`, 2027-01-02. Three findings, all fixed.

- 🟠 [correctness] A sync in flight at sign-out stored the former reader's Échanges again, and the next account saw them → the sync stops once its reader has changed, and `observeAll()` keeps only mine. Tested.
- 🟡 [correctness] A write landing between a sync's check and its storing was overwritten → `TransactionWrites` counts the writes from before they show, and check and storing hold one lock. Tested.
- 🟡 [correctness] `Formatting.dateTime` used the phone's language → the app's, as its neighbours.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
