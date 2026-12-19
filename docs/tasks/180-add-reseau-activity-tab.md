---
issue: 180
status: to-close
wiki: [[network]], [[lists]], [[figma-library]], [[0037-search-tab]], [[0068-lists-in-my-network]]
note: Un 3e onglet « Activité » dans Réseau, une forme de home du réseau : derniers livres, dernières listes des ami·es et groupes, œuvres et auteur·ices populaires. Maquettes Figma voulues, hors du classique section + cards.
created: 2026-12-18
---

## Context / Decisions

> je veux ajouter un 3e tab dans l'écran "Réseau" : un tab "Activité" qui serait une forme de "home" du réseau. Avec les derniers livres ajoutés dans le réseau, les dernières listes créées par ses amis et groupes, les oeuvres et/ou auteurs les plus populaires (un score basé sur le nombre d'exemplaires dans le réseau et le nombre de fois qu'une oeuvre apparait dans des listes).

iOS only. Android catches up later. Sprint « Réseau Activité », with #181.

**Design.** Figma, page `Réseau`, section `Réseau · Activité (proposition #180)` (`1276:5921`). The chosen frame is **`X4 · Blanc`** (`1281:6158`): X1's structure with X3's spine palmarès, on a white background. X1 to X3 are the rejected directions. Entry in `docs/wiki/design-system/figma-library.md`.

- **Segment.** `NetworkSegment` gains `.activity` as its first case: « Activité | Ami·es | Groupes ». Réseau opens on Activité. On Activité the toolbar has no « + »; Ami·es and Groupes keep theirs. The segmented picker stays the list's first row.
- **Ground.** `background/default` (white in light). No tinted boxes, no rules, no paper tags except the empty state. Section headers in `Title/title50` with a tinted « Tout voir ».
- **Sections, in order:**
  1. **À la une**: the work with the best score over the last 30 days. Caption « Le livre qui circule en ce moment » (copy to settle against `wording.md`), centred cover, title, subtitle or authors, then up to 4 friends' avatars and « Chez N ami·es · dans M listes ». Shown only from 2 points over the 30 days. Tap → the work's screen.
  2. **Nouveautés**: friends' copies, most recently added first, in `Card / Cover` cards as « Chez mes amis » draws them (« chez Camille »). Tap → Fiche livre. « Tout voir » → `NavigationDestination.friendsLatestBooks`.
  3. **Palmarès**: all-time ranking, up to 8 spines standing on the shelf plank. Spine height grows with the score, and the rank sits above each spine. Spine colour = the work's colour (`ShelfPalette`), with the title written along the spine. An « Œuvres | Auteur·ices » text toggle switches what is ranked. Tapping a spine selects it, and a row under the plank shows « N° k · X exemplaires · Y listes » with the title. Tapping that row opens the work or the author. N° 1 is selected at rest. Shown only from 3 ranked entries.
  4. **Listes récentes**: network lists, the most recently created first, two columns. Each shows overlapping covers, then a line « avatar • N œuvres » as on the Lists tab (a group list gets the `person.2` glyph and the group's name), then the name and the start of the description. Tap → Liste. « Tout voir » → Listes tab, « Dans mon réseau », through `TabRouter`.
- **Score** = friends who hold the work (one per friend, whatever their number of copies or editions) + network lists citing the work (one per list). Equal weight. My copies and my lists never count. Editions are grouped by work. An author's score is the sum of their works' scores. A tie goes to the most recently added. À la une counts only copies and list elements whose `created` falls within the last 30 days. The palmarès counts everything. The calculation is a pure value type, `NetworkPopularity`, in `Model/Network/`, tested without network or SwiftData.
- **Groups.** Blocked by #181, which syncs the lists of my groups' members and labels each with its group (`EntityList+Group.swift`). Activité reads those lists from the store. Group members' books are out of scope.
- **Empty.** Each empty section is hidden. With no friend and no group, Activité shows the paper tag of « Chez mes amis » (`SearchFriendsInvitationTag`), which leads to « Ajouter des ami·es lecteur·ices ».
- **Where it lives.**
  - `Features/Network/Activity/`: `NetworkActivityView`, `ActivityFeaturedSection`, `ActivityLatestBooksSection`, `ActivityPodiumSection`, `ActivityRecentListsSection`.
  - `Model/Network/NetworkPopularity.swift` for the score.
  - Views read the store through `@Query` (ADR 0001); nothing is fetched just to draw Activité.
- **Copy** follows `wording.md` (tu, inclusive). New strings in `Localizable.xcstrings`, fr and en.
- **e2e.** `UITests/E2EScenarioTests.swift` relies on `e2e.network.segment` and on Réseau opening on Amis. The scenario must pick Ami·es explicitly. Don't run it unasked.

## Acceptance criteria

- Réseau opens on « Activité », the first of three segments « Activité | Ami·es | Groupes ». On Activité, the « + » in the bar opens a menu: « Ajouter un·e ami·e » (→ « Ajouter des ami·es lecteur·ices ») and « Créer un groupe » (→ the group creation screen). Ami·es and Groupes keep their own « + ».
- With a friend who added a copy of a work 3 days ago and a friend's list citing it created this week, À la une shows that work with « Chez 1 ami·e · dans 1 liste ». Tapping it opens the work's Fiche livre.
- À la une reads « Le livre du mois » in `title50`, then right under it, in `footnote200`, the days it counts (the last 30): « du 19 novembre au 19 décembre », the month written once when both ends fall in the same month (« du 1 au 31 décembre »); in English « November 19 – December 19 », « December 1–31 ». Then a cover 176 × 264 pt. Behind it, a copy of the cover blurred (radius 80, opacity 10 %) colours the top of the screen up under the navigation bar, as on the Fiche livre (X5, Figma `1290:15221`). The same backdrop stays behind Ami·es and Groupes, and it stays fixed at the top of the screen while the page scrolls.
- With fewer than 2 points over the last 30 days, À la une is absent.
- Nouveautés lists friends' copies, newest first. Each card: cover, title on 2 lines at most, « chez <name> » right under the title; cards top-aligned, a short title leaves space below. Only the cover leans slightly (within ±2°), always the same for the same book, like the étagères' paper labels; the title and « chez <name> » under it stay level. Tapping one opens its Fiche livre; « Tout voir » opens the friends' latest books screen.
- The palmarès sits on a white card, the ground and corners of a `List` section's cells (`backgroundGroupedCell`, 10 pt before iOS 26, 26 pt from it), the plank and the selection row inside it. It draws up to 8 spines standing on the plank as on the Inventaire's étagères, taller for a higher score, rank above, title on the spine. N° 1 is selected at rest, drawn larger, and its row reads « N° 1 · X exemplaires · Y listes ».
- A short tap on spine 3 selects it: it grows, and the row shows N° 3. A tap on the spine already selected opens it (the work's Fiche livre, or the author's screen). Tapping the row opens it too. « Auteur·ices » ranks authors the same way.
- A long press, then sliding along the shelf, moves the selection book by book under the finger, the row updating live; lifting keeps the last book selected (it does not open it). A horizontal swipe that starts without the hold still scrolls the page normally.
- With fewer than 3 ranked works, the palmarès is absent.
- `NetworkPopularity` tests:
  - A friend holding 2 editions of a work counts 1.
  - My own copy and my own list count 0.
  - 2 lists citing the work count 2.
  - An author's score is the sum of their works'.
  - A tie goes to the most recently added.
  - A copy added 31 days ago counts in the palmarès, not in À la une.
- `ActivityFeaturedPeriod` tests: the period names the month once within a month and both months across two, in French and English; the interval is the last 30 days up to now.
- Listes récentes shows the network's lists, newest first, two columns, each on its own white card (same ground and corners as the palmarès), headed by a pile of its first covers leaning as in « Ranger mes livres ». The two columns take the full width: the first card's left edge lines up with the palmarès card's left edge, the second card's right edge with its right edge; cards of a row share the taller one's height. A list made by a group member who is not a friend reads « <group> • N œuvres » with the group glyph. Tapping opens the Liste. « Tout voir » opens Listes on « Dans mon réseau ».
- A reader with no friend and no group sees only the invitation paper tag on Activité. Tapping it opens « Ajouter des ami·es lecteur·ices ».
- Activité in dark mode: every text readable on `background/default`.
- The e2e scenario's Réseau steps select Ami·es explicitly (code read; not run).
- The e2e scenario gains a step « Réseau › Activité »: it opens Réseau, checks it lands on Activité, and leaves a screenshot in the compte-rendu; the following Réseau steps still select Ami·es explicitly (code read and UI-test target built; scenario not run).

## Implementation

- Score: `NetworkPopularity` (pure, `Model/Network/`) over `NetworkCopy` (friend, work, date) and `NetworkCitation` (list, work, date); `NetworkPopularity+Store` maps items and lists to them. A copy counts for each work of its edition; only lists of works count; an author scores the sum of their works (author lists add nothing); list elements whose work the store lacks are not scored; tie → most recent, then uri. Copies from friends only.
- Segment: `.activity` first, Réseau opens on it, no « + » on Activité, `backgroundDefault` ground on Activité only, signpost `.networkActivity`.
- `Features/Network/Activity/`: `NetworkActivityView` + `NetworkActivityFeed` / `ActivitySections`; À la une (30-day entry, caption « Le livre qui circule en ce moment »), Nouveautés (`FriendsCarouselCover`, « Tout voir » past 10), Palmarès (8 spines painted from covers on the plank, height by score, rank above, title along the spine, Œuvres | Auteur·ices, selection row), Listes récentes (two columns, `ListCoverFan` + `ListRowMetaLine`, « Tout voir » past 4); empty → `SearchFriendsInvitationTag` → `.addFriends`.
- `TabRouter.openNetworkLists()` + `NetworkListsRequestModifier`: Listes scrolls to « Dans mon réseau ».
- `listSectionHeaderMarginGivenBack()` shared with « Chez mes amis ».
- e2e: no step depends on Réseau opening on Ami·es (code read); scenario unchanged.
- Deviations from X4: spines from cover art (parchment without edition), title read bottom to top as on étagères, equal widths; the « Plus un dos est haut… » caption dropped; smaller list covers.
- Glossary: the palmarès row writes « X exemplaires » (friends holding it), as the spec says, though the glossary avoids « exemplaire ».
- Build green, SwiftLint green; 1483 tests pass (10 `NetworkPopularity`, 4 `NetworkActivityFeed`, 2 `TabRouterNetworkLists`).

Round 1 (feedback, 2026-12-19) — files: `Features/Network/NetworkView.swift`, `Activity/ActivityFeaturedSection`, `ActivityLatestBookCard`, `ActivityLatestBooksSection`, `ActivityListCard`, `ActivityPodiumShelf`, `ActivityPodiumSpine`, new `ActivityBackdrop`, `ActivityBackdropKey`, `ActivityShelfScrubbingKey`, `ActivityListPile`, `Localizable.xcstrings`. Build green, 1482 tests pass (`RequestPacerTests/runsInOrder` flaky under load, passes alone).

Round 2 (feedback, 2026-12-19) — files: `Features/Network/NetworkView.swift`, `Activity/ActivityEntity`, `ActivityPodiumShelf`, `ActivityPodiumSection`, `ActivitySections`, `ActivityBackdrop`, `ActivityFeaturedSection`, `NetworkActivityView`, new `NetworkMembers`, `NetworkFeaturedBackdrop`, deleted `ActivityBackdropKey`, `Localizable.xcstrings`. Build green, 1482 tests pass (`RequestPacerTests/runsInOrder` flaky, passes alone).

Validation round (2026-12-19) — `NetworkView` split: new `Features/Network/NetworkList.swift` owns the queries, the feed (built once), the `List` and the backdrop; `NetworkFeaturedBackdrop` and `NetworkMembers` removed. `CachedAsyncImage` waits for a non-zero size before loading (root fix; the three width gates removed). `NetworkPopularity.podium(_:keeping:)` filters then numbers, stopping at 8; `NetworkActivityFeed` keeps `bestWorkByAuthor`. E2E: `UITests/E2EScenarioTests+Network.swift` (« Réseau › Activité »), `E2EDriver.Tab.network`. `.swiftlint.baseline` −3 entries.

Round 3 (2026-12-19, brought in at `/wa-close`) — files: `Activity/ActivityFeaturedSection`, new `ActivityFeaturedPeriod`, `ActivityLatestBookCard`, `ActivitySections`, `ActivityListCard`, `ActivityPodiumSection`, `ActivityRecentListsSection`, `NetworkList`, `Model/Network/NetworkPopularity`, `DesignSystem/Tokens/Color` (`backgroundGroupedCell`), `DesignSystem/Tokens/CornerRadius` (`listSection`), `UITests/E2EScenarioTests+Network`, `Localizable.xcstrings`, new `Tests/ActivityFeaturedPeriodTests`. Rebased onto `sprint/reseau-activite` once #181 landed; no longer stacked.

## Review

### Validation — 2026-12-19
- Verifier, cumulative diff from `wa/181` @ cb75856a: 1 major, 11 minor. LENSES ✓✓✓✓.
- Autofix round 1 (implementer), all 12 fixed:
  - [structure] backdrop rebuilt the whole feed: one owner;
  - [correctness] a tap on the empty plank selected the last spine; podium ranks numbered before unnamed entries were dropped; selection not clamped when the ranking shrank;
  - [elegance] toolbar if-chain → `switch`; pile `""` sentinel; width workaround → `CachedAsyncImage` root fix; `friendsById` private;
  - [style] one identifier per kind choice; `ActivityEntity.mock`; doc rewrap; English « Owned by … ».
- Re-verify: 4 new — A [correctness] major, the podium filter ran over every ranked entry; B [structure] queries on the tab root re-evaluated the `NavigationStack`; C [style] Activité preview only showed the invitation; D [structure] wiki 0012 still says the scenario skips Réseau.
- Autofix round 2: A, B, C fixed; D deferred to the `/wa-close` wiki sync.
- Re-verify: clean. LENSES style ✓ elegance ✓ structure ✓ correctness ✓.
- Build green, 1484 tests pass, E2E target `build-for-testing` green; scenario not run.
- Screenshots: none — every touched screen sits behind sign-in, which no agent may do (same as #181).

### Close — delta — 2026-12-19
- Scope: the four commits of round 3 (`23f263fb..48658c7c` after the rebase) and the wiki sync. LENSES ✓✓✓✓.
- Verifier: 2 minor — [elegance] `ActivityRecentListsSection` rows identified by their start offset, filler right only for two columns; [structure] `backgroundGroupedCell` and `CornerRadius.listSection` missing from figma-library.
- Autofix round 1: rows from a private `rows: [[NetworkListEntry]]` keyed by `\.first?.id`, filler `ForEach(row.count..<columnCount)` (implementer); « code seul » rows in figma-library.
- Re-verify: 1 new — figma-library linked a 0104 not yet written → written. Round 3 over the docs: 3 minor, all fixed — lists.md said a list scores (a list citing a work adds to the work's score); the same-month period example can only be « du 1 au 31 décembre »; PR #183 still based on `wa/181` → retargeted to `sprint/reseau-activite`.
- Build green, SwiftLint green, 1487 tests pass (`resolvesTheFrenchEdition` passed), `ReCIT_iOSE2E` build-for-testing green; scenario not run.
- Code changed since the user's device test: only the recent lists' row grouping (same layout).
- Screenshot: the e2e run's « Réseau › Activité » shot from `release/reseau-activite`.

## Verification

manual validation — not run by agent. Smoke launch on the iPhone 17 simulator, signed out: no crash. Activité rendered from in-memory mock data in light and dark (spines, rows, group list label readable); taps, toggle and pushes not exercised on a running app.

round 1: manual validation — not run by agent. Rendered light and dark through a temporary harness; tap, long-press scrub, scroll hold, VoiceOver and pushes unseen. run: yours.

round 2: manual validation — not run by agent. Rendered Activité and Ami·es light and dark through a temporary harness; Groupes, the menu, the second tap and pushes unseen. run: yours.

validation: manual validation — not run by agent. Code moved after your device test (see `## Review`): Réseau's list, the palmarès taps, the image loader used app-wide. run: yours.

## Feedback

### Round 1 — 2026-12-19
- Asked: implement X5 (Figma `1290:15221`) — « Le livre de la semaine » bigger over a blurred copy of the cover (opacity 10 %), Nouveautés with 2-line titles, owner right under, slight random lean like the étagères' labels, Listes récentes as piles like « Ranger mes livres »; palmarès books set on the shelf like the Inventaire's étagères, short tap selects (grown, details below), long press then slide moves the selection live.
- Triage: four adjustments, criteria updated. No rule, no new scope.
- Changes (implementer):
  - Backdrop: `ActivityFeaturedSection` publishes its cover through `ActivityBackdropKey`; `NetworkView` draws `ActivityBackdrop` (blur 80, opacity 0.1, 560 pt, under the bars) behind the List on Activité only. It stays fixed while the page scrolls.
  - Caption « Le livre de la semaine » / « Book of the week » in `title50`, cover 176 × 264.
  - `ActivityLatestBookCard`: `ShelfCoverView`, title `lineLimit(2)`, « chez X » in `footnote200` right under, top-aligned; `DeterministicTilt` ±2° by copy id.
  - `ActivityListPile`: the list's first works or authors as `AutoSortBook`s into `SortPileView`, drag off.
  - Palmarès on `ShelfCardMetrics` / `ShelfBooksLayout.spacing` / `ShelfBooksView.booksOffset` / `ShelfPlank`; selected spine ×1.15 with a haptic; `ShelfPressGestureView` over the shelf: lift selects, hold arms a scrub that selects under the finger, lift opens nothing; `ActivityShelfScrubbingKey` disables the List's scroll while scrubbing. No veil.
- Review: deferred → /wa-validate.
- Verify: not run by agent (gestures unseen).

### Round 2 — 2026-12-19
- Asked: « pour le palmarès : un tap sur le livre sélectionné "ouvre" ce livre (navigue vers l'écran Book) » · « pour les tabs "Ami.e.s" et "Groupes", on peut garder le même background que pour le tab "activité" (avec le livre bluré et opacité 0,1) et rendre ce background sticky en haut de l'écran ? » · « on ajoute le bouton "+" dans le tab activité avec un menu pour choisir si on veut ajouter un.e ami.e ou un groupe ? »
- Triage: three adjustments, criteria updated. No rule, no new scope.
- Changes (implementer):
  - A work now opens `.book(anchor: .bestEditionOfWork(...))`, the Fiche livre as from Recherche (ADR 0002), from À la une, the selection row and a second tap on the selected spine; before, `.work(uri:)` showed the edition picker. Authors open `.author(uri:)`.
  - `ActivityPodiumShelf.tap`: selected spine → open, other spine → select; scrub still opens nothing.
  - `NetworkFeaturedBackdrop` (same `@Query`s and `NetworkActivityFeed`, no duplicated scoring) behind the List of all three segments, fixed while it scrolls; `ActivityBackdropKey` removed; `ActivityBackdrop` waits for a width before loading (it stayed blank otherwise). `NetworkMembers` shares the friends/groups read.
  - Activité's « + »: `Menu` « Ajouter un·e ami·e » (`.addFriends`) / « Créer un groupe », `e2e.network.addMenu`.
- Review: deferred → /wa-validate.
- Verify: not run by agent.

### Validation request — 2026-12-19
- Asked: « Ajoute la visite de cet écran dans les tests E2E » → Réseau › Activité.
- Triage: adjustment, criterion added.
- Change: e2e step « Réseau › Activité » (non-critical), after « Vérification du contenu de la liste »: opens Réseau, checks « Activité » is selected, waits for an `e2e.activity.*` marker or the invitation tag, leaves its screenshot.
- Verify: built, not run.


### Round 3 — after the validation, on the device — 2026-12-19
- Asked:
  - « les nouveautés : seules les couvertures doivent être penchées, le texte en dessous reste horizontal »
  - « le livre de la semaine : indiquer les dates de la semaine qui est prises en compte dans le calcul »
  - Choice: rename it « Le livre du mois », keeping the 30 days.
  - « inclus les composants "palmarès" et chaque liste dans une card blanche, avec le même border radius que pour les sections des "List" SwiftUI »
  - « Les listes peuvent être plus larges, aligne le bord de la première liste avec la card du palmarès au dessus, et le bord de la 2e colonne de liste sur le bord droit »
- Triage: four adjustments, criteria updated. No rule, no new scope.
- Changes (made on `release/reseau-activite`, tested there on the user's iPhone, brought here at `/wa-close`):
  - `ActivityLatestBookCard`: the tilt moves from the card to the cover.
  - « Le livre du mois » / « Book of the month »; under it `ActivityFeaturedPeriod` writes the days counted, from `NetworkPopularity.featuredInterval(endingAt:)`, which `featured(at:)` now reads too. Tests `ActivityFeaturedPeriodTests`. e2e marker name follows.
  - Palmarès: its cells keep the system's cell ground. Each recent list: `ActivityListCard` padded on `DesignSystem.Color.backgroundGroupedCell` (`secondarySystemGroupedBackground`), corners `DesignSystem.CornerRadius.listSection` (10 pt before iOS 26, 26 from it).
  - Listes récentes: rows of two `HStack`s (cards of a row share a height) instead of a `LazyVGrid`, row insets zero so the columns reach the section's edges.
- Verify: validated by the user on their iPhone.
