---
issue: 247
status: to-close
wiki: [[search]], [[android]], [[0098-lists-friends-and-groups-in-search]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0098, and of 0106's change to Recherche at rest.
- From three characters, after the books: Listes, Ami·es, Groupes, three rows each, « Tout voir » past three. Same matching rules and order as iOS. Nothing new asked of inventaire.io.
- « Ajouter une édition » closes inventaire.io's answer, with or without results, in place of « Ajouter ce livre ». A failed call keeps « Réessayer » only.
- « Chez mes ami·es » leaves Recherche at rest. `FriendsLatestBooksScreen` stays if Activité's « Tout voir » opens it.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Three letters of a list, a friend, a group → its section, and a tap opens it. Two letters → none.
- More than three matches → « Tout voir » opens them all. Exactly three → no « Tout voir ».
- A pending invitation or a group I only asked to join is not there.
- « Ajouter une édition » under results and under no result; opens Nouveau livre on the query.
- At rest, only the recent searches.
- Unit tests on the matches: blank query, cap, friends only, my groups only, order of lists.

## Implementation

- `ui/search/`: `LocalSearchMatches` (the one rule: trimmed query, cap after matching), `ListSearchMatch`, `LocalSearchKind`, `LocalSearchSections`, `LocalSearchFeed`, `SearchMatchesSection`, `SearchMatchRows`, `SearchAddEditionRow`. `Destination.LocalSearchResults` takes a `kind`.
- `SearchFriendsSection` and `FriendsCarouselState` are gone; what Activité still draws moved to `CarouselCover`, `SearchFriendsInvitationTag`, `FriendsCarouselMetrics`. `TabRouter.openNetwork()` removed, its only caller was the rest-state invitation.
- Lists are mine and my friends' only, my groups' stay out, as on iOS.
- Divergences from iOS: accents and case folded with `Merges.fold`; groups are in memory, so they are missing until the first sync ends.
- Doubts to check on screen: a jump when the sections arrive just after the books; the « Ajouter une édition » card in dark.
- Build: `:app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 922 tests.

## Review

### Round `validation` — 2027-01-02

Five findings, all fixed.

- 🟠 `LocalSearchFeed.kt` — matching ran on the main thread at every keystroke → **fixed**: `flowOn(Dispatchers.Default)` before `shareIn`, `ListRowFeed.images` still on the main scope; the query is folded once for all the lists (`ListsPresentation.nameMatcher`), and `Merges.fold` no longer compiles its `Regex` at each call.
- 🟡 `SearchContent.kt` — sections of the previous query showed under the new one → **fixed**: `LocalSearchSections` carries its `query`, `answering(query)` draws them only for the same word, a few letters shorter or longer, so they do not blink while typing; « Tout voir » opens on the query its rows answer.
- 🟡 `SearchContent.kt` — « Ajouter une édition » was drawn before inventaire.io answered → **fixed**: only when `RemoteSearchState.hasAnswered` (`Loaded`, results or none).
- 🟡 `LocalSearchFeed.kt` — the friends were read twice from the store → **fixed**: the inner `combine` hands them on with the lists.
- 🟡 `values-en/strings_create_book.xml` — orphan comment → **fixed**: deleted.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
