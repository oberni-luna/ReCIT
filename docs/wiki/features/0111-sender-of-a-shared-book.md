# A shared book says who sent it

Closed on 2026-12-31, tasks [#215](https://github.com/oberni-luna/ReCIT/issues/215) (PR #224) and
[#216](https://github.com/oberni-luna/ReCIT/issues/216) (PR #226), sprint « Partage de livre ». iOS only;
the Android port is [0122](0122-android-book-sender-and-qr-code.md).

A book link used to hold only the book. It now says who shares it, and the Fiche livre it opens shows a
« Partagé par » card with a way to become friends.

## What it does

- **The link** is `/entity/<uri>?from=<username>&item=<id>`.
  - `from` is my username, on every book I share: Fiche livre, Œuvre, a list of works.
  - `item` is my copy, from the Fiche livre only, when it is to lend and visible to others. Nothing reads it yet:
    it is there for the coming loan request. With several copies, the first one to lend, always the same.
  - A bad parameter is left out alone and the book still opens. Links to inventaire.io never carry them.
- **A list's selected book** now shares the book, no longer `/lists/<id>/element/<id>`. Old links still open. A list
  of authors keeps its link.
- **The card** sits under the title: photo, « Partagé par », name. The book never waits for it.
  - Not friends: « Ajouter à mes ami·es », which accepts a request they had sent me. Then « Demande envoyée ».
  - Friends: the name alone. A touch on the name opens their profile.
  - My own link, an unknown name or no network: no card.
  - It belongs to that opening: the same book opened from my inventory has no card.

## Technical surface

- `DeepLink.entity(uri:from:item:)` and `DeepLink.book(uri:sentBy:copy:)` (`DeepLink+Book.swift`), the only place that
  builds a book's link. `Edition.borrowableCopy(from:)`, `InventoryItem.isBorrowable(from:)`.
- `NavigationDestination.book(anchor:senderUsername:)` carries the sender with the push, not in shared state.
- `BookSenderSection` fetches the sender, `BookSenderCardSection` reads them from the store by `@Query`,
  `SenderCardState` holds the rule, `SenderCard` draws plain values so the App Clip can use it.
- `InvitationAnswer.befriend(_:)`: one function to ask or accept, shared with the Feuille d'invitation.

## Pitfalls

- **`from` proves nothing**: anyone can write it. It fills in a friend request, it never accepts one without a touch.
- The card waits for the relations' first sync. Before it, everyone looks like a stranger.

## Known limits

- A copy visible to one group alone gets no `item`: the app drops that visibility when it reads the copy.
- The download page's App Store banner hands the app a link without parameters.
