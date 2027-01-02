# Where to find a book, on a Liste, on Android

Closed on 2027-01-02, task [#238](https://github.com/oberni-luna/ReCIT/issues/238), PR
[#240](https://github.com/oberni-luna/ReCIT/pull/240). The Android port of iOS
[0090](0090-where-to-find-a-book.md), on `Recit_Android/`. The request it opens is
[0072](0072-android-transaction-request.md)'s.

## What it does

- **« Où trouver ce livre ? »** is the last section of a Liste of works, mine or a friend's. It follows the
  selected cover with a cross-fade. A Liste of authors has none.
- **Friends' copies** come first: every copy of the work, whatever the edition, read from Room without a network
  call. Mine and those whose owner is unknown are left out; sorted by pseudo. A tap opens the friend's profile.
- **A long press** on a friend's copy opens a one-line menu:
  - I own that same edition: « Ce livre est dans ton inventaire », disabled;
  - the copy is Inventorié: « X ne prête pas ce livre pour le moment », disabled;
  - else « Emprunter à X », « Acheter à X » or « Récupérer de X », which opens the request form.
- **Two links** follow: « Trouver sur Recyclivre » and « Trouver sur Chez mon libraire ». They open the phone's
  browser on a search for the title and first author, never an ISBN.
- **The Fiche livre** uses the same row, so its friends' copies get the same long press.
- **« Ajouté le … »** sits under the title and authors, no longer under « Retirer de la liste ».

## Technical surface

- `data/book/Bookshop.kt`: the two sites and `searchUrl(title, authorName)`, pure Kotlin. Spaces are `%20`, `+` is
  `%2B`. A `?` is `%3F` where iOS leaves it bare, which means the same.
- `data/inventory/WorkCopies.kt` carries the uri of its work. `WhereToFind.of(type, row, copies)` drops the copies
  of the previous book, so they never show under the next one while Room answers.
- `data/transactions/TransactionRequestRule.kt`: a request is offered unless I own the same edition. An unknown
  « me » leaves it offered.
- `ui/book/FriendItemRow.kt` replaces `CommunityItemRow`. It stays in `ui/book/` because its menu,
  `ActionsDropdown`, lives there. `MenuLine.Action.isEnabled` is the disabled line; its text is
  `foregroundSecondary`, since `foregroundDisable` was too pale to read in light mode.
- `ui/common/ExternalLinkRow.kt`, `ui/lists/ListWhereToFindSection.kt`. Each screen hosts `TransactionRequestSheet`
  outside its `LazyColumn`.
- No Room change. French only, until [0118](0118-android-in-english.md).

## Tests

`BookshopTest` (5), `WorkCopiesTest` (5), `TransactionRequestRuleTest` (3), `WhereToFindTest` (3). Build green, 819
tests, none failing.

## Not done, not verified

- **Seen on an emulator**, signed in, light and dark: the section, both links opening their site, the friend's row,
  the long press on the Liste and the Fiche livre, the request form. No request was sent.
- **Not seen**: a Liste of authors, the two sites' result pages, « Acheter à » and « Récupérer de ».
- **One freeze** of the app right after a long press, on an overloaded Mac, not reproduced in three more tries.
- On the Fiche livre the menu touches the screen's left edge.
- Out of scope: Custom Tabs, other bookshops, links on the Fiche livre, an e2e step.
