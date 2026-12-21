# Activité, the home of Réseau

Closed on 2026-12-19, task [#180](https://github.com/oberni-luna/ReCIT/issues/180), PR #183 onto
`sprint/reseau-activite` (sprint « Réseau Activité »). iOS; Android in [0105](0105-android-reseau-activity-tab.md). Réseau gains a
first segment, « Activité | Ami·es | Groupes », and opens on it: what moves among my friends and my groups,
read from the store. The lists of my groups' members come from [0102](0102-group-lists-in-my-network.md);
Ami·es and Groupes are [0028](0028-network-tab-and-groups.md)'s, unchanged.

Design: Figma, page `Réseau`, frame `X4 · Blanc` (`1281:6158`), with X5's blurred cover (`1290:15221`); the
divergences are in [figma-library](../design-system/figma-library.md).

## What it does

- **The segment.** Réseau opens on Activité, the segmented control still the list's first row. On Activité the
  « + » opens a menu: « Ajouter un·e ami·e » (→ « Ajouter des ami·es lecteur·ices ») and « Créer un groupe ».
  Ami·es and Groupes keep their own « + ». *Amended by [#203](https://github.com/oberni-luna/ReCIT/issues/203):
  the « + » is a menu on every segment, offering what the segment is about — « Chercher un·e ami·e » (→ « Ajouter
  des ami·es lecteur·ices »), « Inviter un·e ami·e » (the share sheet of [0108](0108-personal-invite-link.md)'s
  link), « Rejoindre un groupe » (→ the group search), « Créer un groupe »; all four on Activité, the first two on
  Ami·es, the last two on Groupes (`NetworkSegment.offersFriendActions` / `offersGroupActions`).*
- **The ground.** `background/default`, white in light. At the top, a copy of the featured cover blurred
  (radius 80, opacity 10 %) colours the screen up under the navigation bar, as on the Fiche livre. It stays
  fixed while the page scrolls, and stays behind Ami·es and Groupes.
- **Le livre du mois** (À la une). The work with the best score over the last 30 days. Caption « Le livre du
  mois » in `title50`, then the days counted, « du 19 novembre au 19 décembre », the month written once within
  one month (« du 1 au 31 décembre »; English « November 19 – December 19 », « December 1–31 »). A centred cover
  176 × 264, the title, up to 4 friends' avatars and « Chez N ami·es · dans M listes ». Absent under 2 points.
  A tap opens the work's Fiche livre (its best edition, as from Recherche).
- **Nouveautés.** My friends' copies, the most recently added first, « Tout voir » to the friends' latest books.
  Each card: cover, title on two lines, « chez Camille » right under it. Only the cover leans (±2°, always the
  same for the same copy); the text stays level.
- **Palmarès.** Up to 8 spines standing on the plank as on the Inventaire's étagères, painted from the covers,
  taller for a higher score, the rank above, the title along the spine. « Œuvres | Auteur·ices » switches what is
  ranked. N° 1 is selected at rest and drawn larger; the row under the plank reads « N° k · X exemplaires · Y
  listes ». A tap selects a spine; a tap on the selected one, or on the row, opens it (Fiche livre, or the
  author). A long press then a slide moves the selection under the finger; lifting opens nothing. Absent under
  3 entries. The whole section sits on a white card, a `List` section's cells.
- **Listes récentes.** The network's lists, the most recently created first, four at most, « Tout voir » to the
  Lists tab on « Dans mon réseau ». Two columns as wide as the palmarès card above: the first card's left edge on
  its left edge, the second's right edge on its right edge. Each list on its own white card with a `List`
  section's corners: a pile of its first covers, « <avatar> • N œuvres » (a group member's list: the group glyph
  and name), the name, the start of the description. Cards of a row share the taller one's height.
- **Empty.** Each empty section is hidden. With no friend and no group, Activité shows only the paper tag of
  « Chez mes amis », which opens « Ajouter des ami·es lecteur·ices ».

## The score

`NetworkPopularity` (`Model/Network/`), a pure value type, tested without network or SwiftData.

- A work scores one per friend who holds it, whatever their number of copies or editions, plus one per network
  list citing it. Equal weight. My copies and my lists count nothing.
- A copy counts for each work of its edition; only lists of works count. An author scores the sum of their works
  (lists of authors add nothing). A list element whose work the store lacks is not scored.
- A tie goes to the most recently added, then the uri.
- Le livre du mois counts only copies and list elements created within `featuredInterval(endingAt:)`, the last
  30 days; the palmarès counts everything.
- `NetworkPopularity+Store` maps items and lists to `NetworkCopy` and `NetworkCitation`.

## Technical surface

- `NetworkSegment.activity`, first case; signpost `.networkActivity`.
- `NetworkList` owns Réseau's `@Query`s, builds `NetworkActivityFeed` once, and draws the `List` and its backdrop
  (`ActivityBackdrop`), so a sync redraws this list and not the navigation stack (ADR 0001). Nothing is fetched
  to draw Activité.
- `Features/Network/Activity/`: `NetworkActivityView`, `ActivitySections`, `ActivityFeaturedSection`,
  `ActivityFeaturedPeriod` (the days in words), `ActivityLatestBooksSection`, `ActivityPodiumSection` and its
  shelf, spine and selection row, `ActivityRecentListsSection` and `ActivityListCard`, `ActivityInvitationSection`.
- « Tout voir » of Listes récentes: `TabRouter.openNetworkLists()`, read by `NetworkListsRequestModifier`, which
  scrolls Listes to « Dans mon réseau ».
- `listSectionHeaderMarginGivenBack()` shared with « Chez mes amis » ([0037](0037-search-tab.md)).
- `CachedAsyncImage` waits for a non-zero size before loading (it loaded at zero width and stayed blank).
- Tokens, code only: `DesignSystem.Color.backgroundGroupedCell` (`secondarySystemGroupedBackground`) and
  `DesignSystem.CornerRadius.listSection` (10 pt before iOS 26, 26 from it), for a card drawn outside a cell to
  sit among a `List`'s cells.

## Tests

- `NetworkPopularityTests`: two editions held by one friend count 1; my copy and my list count 0; two lists
  count 2; an author sums their works; a tie goes to the most recent; a copy of 31 days ago counts in the
  palmarès, not in Le livre du mois.
- `NetworkActivityFeedTests`, `TabRouterNetworkListsTests`.
- `ActivityFeaturedPeriodTests`: the month once within a month, both months across two, in French and English;
  the interval is the last 30 days up to now.
- The e2e scenario gains « Réseau › Activité » ([0012](0012-end-to-end-scenario.md)).

## Not done, not verified

- **Tested by the user on an iPhone**, after the review and again after the four last adjustments (covers alone
  tilted, the dates, the white cards, the wider lists). The agents only rendered Activité in a harness.
- **The e2e step** is built, never run.
- **The palmarès writes « exemplaires »** for the friends holding a work, as the spec asked, though the glossary
  avoids the word.
- **Group members' books** are not in Nouveautés nor in the score: only their lists come in (0102).
- **Android**: ported in [0105](0105-android-reseau-activity-tab.md) (#185).
