# Lists, friends and groups in Recherche, on Android

Closed on 2027-01-02, task [#247](https://github.com/oberni-luna/ReCIT/issues/247),
PR [#259](https://github.com/oberni-luna/ReCIT/pull/259) onto `sprint/android-1-7`.
The Android port of iOS [0098](0098-lists-friends-and-groups-in-search.md), and of what
[0106](0106-painted-empty-screens.md) changed in Recherche at rest.

## What it does

- **Listes, Ami·es, Groupes** come after the books, from three characters. Each shows three rows at most, and « Tout
  voir » when there are more.
  - Lists: mine by name, then my friends', the most recently changed first. My groups' lists stay out, as on iOS.
  - Friends: by username, accepted friends only, never a pending invitation.
  - Groups: those I belong to, never one I only asked to join.
- Accents and case do not count. Nothing new is asked of inventaire.io.
- **« Ajouter une édition »** closes inventaire.io's answer, with or without results, and opens Nouveau livre on the
  query. It replaces « Ajouter ce livre » of [0091](0091-android-catches-up-with-1-10-0.md). A failed call only offers
  « Réessayer ».
- **At rest**, Recherche shows the recent searches only. « Chez mes ami·es » has left it, and its full screen is now
  reached from Activité's « Tout voir ».

## Technical surface

- `ui/search/LocalSearchMatches.kt` is the one rule: the query trimmed and folded, a blank one matching nothing, the cap
  applied after the matching. `LocalSearchKind` names the sections, and `Destination.LocalSearchResults` takes one.
- `LocalSearchFeed` reads the store for both the sections and « Tout voir », so that the two agree. The matching runs
  off the main thread.
- `LocalSearchSections` carries the query it answers. The sections stay while the same word grows or shrinks, and go
  when another word is typed.
- `SearchAddEditionRow` shows only once `RemoteSearchState.hasAnswered`.

## Tests

`LocalSearchMatchesTest` (6), `LocalSearchMatchesListsTest` (5), `LocalSearchMatchesFriendsTest` (6),
`LocalSearchMatchesGroupsTest` (4), `LocalSearchSectionsTest` (4). Build green, 922 tests at the end of the task.

## Not done, not verified

- **Groups are in memory**, not in Room, so they are missing from the results until the first sync ends.
- **Build and unit tests only** in the task, and nothing was seen on screen after the review fixes. To look at: a jump
  when the sections arrive just after the books, and the « Ajouter une édition » card in dark.
