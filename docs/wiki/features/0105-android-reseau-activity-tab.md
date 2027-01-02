# Activité, the home of Réseau, on Android

Closed on 2026-12-19, task [#185](https://github.com/oberni-luna/ReCIT/issues/185), PR #187 onto
`sprint/reseau-activite` (sprint « Réseau Activité »). The Android port of iOS
[0104](0104-reseau-activity-tab.md) (#180), for a joint iOS + Android release, the user's four adjustments after
the iOS device test included. It builds on [0103](0103-android-group-lists-in-my-network.md) (#184): Listes
récentes shows my groups' lists with their label. Ami·es and Groupes are [0046](0046-android-groups.md)'s.

## What it does

- **The segment.** Réseau has three segments, « Activité | Ami·es | Groupes », and always opens on Activité. The
  segment is held in memory as on iOS: the remembered `network.lastSegment` of 0046 is no longer read. On
  Activité the « + » of the bar opens a menu, « Ajouter un·e ami·e » (→ « Ajouter des ami·es lecteur·ices ») and
  « Créer un groupe »; Ami·es and Groupes keep their own « + ».
- **The ground.** On Android 12 and later, the featured cover, blurred (80 dp) at 10 %, tints the top of Réseau
  up under the bar, behind all three segments, fixed while the list scrolls. Below Android 12 there is no blur,
  so there is no backdrop: Réseau keeps its plain ground.
- **Le livre du mois** (À la une). The work with the best score over the last 30 days, from 2 points. Caption
  « Le livre du mois », then the days counted, « du 19 novembre au 19 décembre », the month written once when both
  days share it (« du 1 au 31 décembre »). A centred cover 176 × 264, the title, up to 4 friends' avatars and
  « Chez N ami·es · dans M listes ». A tap opens the work's Fiche livre (`BookAnchor.BestEditionOfWork`, as from
  Recherche).
- **Nouveautés.** My friends' copies, the most recently added first, « Tout voir » to the friends' latest books.
  Each card: cover, title on two lines at most, « chez Camille » right under it, cards top-aligned. Only the
  cover leans (±2°, always the same for the same copy); the text stays level.
- **Palmarès.** Up to 8 spines on the plank of the Inventaire's étagères, painted from the covers, taller for a
  higher score, the rank above, the title along the spine. « Œuvres | Auteur·ices » switches what is ranked. N° 1
  is selected at rest and drawn larger; the row under the plank reads « N° k · X exemplaires · Y listes ». A tap
  selects a spine, with a haptic; a tap on the selected one, or on the row, opens it (Fiche livre, or the
  Auteur·ice screen). A long press then a slide moves the selection under the finger without scrolling the
  page; lifting opens nothing. A tap on the empty plank does nothing. Absent under 3 entries. Shelf and row sit
  on one white card, a list cell's.
- **Listes récentes.** The network's lists, the most recently created first, four at most, « Tout voir » to Listes on « Dans mon
  réseau ». Two columns as wide as the palmarès card above, the first card's left edge on its left edge, the
  second's right edge on the right edge. Each list on its own white card with a cell's corners: a pile of its
  first covers (as in « Ranger mes livres », no drag), « <avatar> • N œuvres » (a group member's list: the groups
  glyph and the group's name, 0103), the name, the start of the description. Cards of a row share a height.
- **Empty.** Each empty section is hidden. With no friend and no group, Activité shows only the paper tag of
  « Chez mes amis », which opens « Ajouter des ami·es lecteur·ices ». Since
  [0127](0127-android-painted-empty-screens.md), it shows a painting with two buttons.
- **Strings** were French only. Since [0118](0118-android-in-english.md), they are also in English.

## The score

`NetworkPopularity` (`data/network/`), pure Kotlin, the rules of iOS's: one point per friend holding a work
(several editions count once), one per network list citing it, mine count nothing; an author sums their works; a
tie goes to the most recently added; unnamed entries are dropped before ranks are numbered. Le livre du mois
counts only what was created within `featuredInterval(now)`, the last 30 days; the palmarès counts everything.
`NetworkCopy` and `NetworkCitation` are what the store maps to.

## Technical surface

- `NetworkSegment.Activity`, first; `NetworkAddButton` gives Activité its menu.
- `NetworkViewModel` builds `NetworkActivityFeed` once per store change, on `Dispatchers.Default`, on every
  segment (the backdrop needs the featured cover). It reads `ListsTabSections` / `NetworkListEntry` of 0103.
- `NetworkActivity` holds the sections; the featured work is one `ActivityFeatured?` (entity, holders, period),
  its days written by `NetworkFeaturedPeriod`.
- `ui/network/activity/`: `ActivitySections`, `ActivityFeaturedSection`, `ActivityLatestBooksSection`
  (`DeterministicTilt` on the cover), `ActivityPodiumSection`, `ActivityPodiumShelf` (Compose tap / long-press
  scrub, the drag consumed), `PodiumShelfGeometry` (pure hit-testing and clamp), `PaintedSpine` with
  `data/shelves/SpineStrip`, `ActivityRecentListsSection` (`SortPileView`, `ListRowMetaLine`),
  `ActivityBackdrop`.
- Cards: `groupedCell` and `backgroundGroupedCell`, corners `CornerRadius.rounded`. Spine inks are
  `ShelfPalette.SpineInk` and `ShelfPalette.ParchmentInk`.
- `TabRouter.openNetworkLists()` scrolls Listes to « Dans mon réseau », waiting for the section when it is not
  drawn yet.
- Deviations from iOS: a spine falls back to the work's image (a Room work has no editions), covers are decoded
  at 360 px, spines stand on the plank (no `booksOffset`).
- E2E: the step « Réseau › Activité » ([0065](0065-android-end-to-end-scenario.md)); test tags
  `e2e.network.segment.*`, `e2e.activity.*`, `e2e.network.addMenu`.

## Tests

- `NetworkPopularityTest` (10): two editions held by one friend count 1, mine 0, two lists 2, an author sums
  their works, a tie goes to the most recent, a copy 31 days old counts in the palmarès and not in Le livre du
  mois, no rank gap after unnamed entries.
- `NetworkFeaturedPeriodTest` (3), `NetworkActivityFeedTest` (6), `PodiumShelfGeometryTest` (5),
  `SpineStripTest` (2), `TabRouterTest` (+1), `GroupsSegmentStateTest` (order).
- `./gradlew :app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug`: build green, 799 tests, none failing.

## Not done, not verified

- **Validated by the user on Android** from `release/reseau-activite`, the four adjustments included. The agents
  never ran it.
- **The e2e step** passed once in the user's run of 2026-12-19 on `release/reseau-activite` (« Le livre du mois »
  and Nouveautés found); not run by the agents.
- **Below Android 12** nothing was seen.
- **Group members' books** are not in Nouveautés nor in the score, as on iOS.
