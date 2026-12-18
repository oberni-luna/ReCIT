---
issue: 180
status: todo
wiki: [[network]], [[lists]], [[figma-library]], [[0037-search-tab]], [[0068-lists-in-my-network]]
note: Un 3e onglet « Activité » dans Réseau, une forme de home du réseau : derniers livres, dernières listes des ami·es et groupes, œuvres et auteur·ices populaires. Maquettes Figma voulues, hors du classique section + cards.
created: 2026-12-18
---

## Context / Decisions

> je veux ajouter un 3e tab dans l'écran "Réseau" : un tab "Activité" qui serait une forme de "home" du réseau. Avec les derniers livres ajoutés dans le réseau, les dernières listes créées par ses amis et groupes, les oeuvres et/ou auteurs les plus populaires (un score basé sur le nombre d'exemplaires dans le réseau et le nombre de fois qu'une oeuvre apparait dans des listes).

iOS only. Android catches up later.

**Design.** Figma, page `Réseau`, section `Réseau · Activité (proposition #180)` (`1276:5921`). The chosen frame is **`X4 · Blanc`** (`1281:6158`): X1's structure with X3's spine palmarès, on a white background. X1 to X3 are the rejected directions. Entry in `docs/wiki/design-system/figma-library.md`.

- **Segment.** `NetworkSegment` gains `.activity` as its first case: « Activité | Ami·es | Groupes ». Réseau opens on Activité. On Activité the toolbar has no « + »; Ami·es and Groupes keep theirs. The segmented picker stays the list's first row.
- **Ground.** `background/default` (white in light). No tinted boxes, no rules, no paper tags except the empty state. Section headers in `Title/title50` with a tinted « Tout voir ».
- **Sections, in order:**
  1. **À la une**: the work with the best score over the last 30 days. Caption « Le livre qui circule en ce moment » (copy to settle against `wording.md`), centred cover, title, subtitle or authors, then up to 4 friends' avatars and « Chez N ami·es · dans M listes ». Shown only from 2 points over the 30 days. Tap → the work's screen.
  2. **Nouveautés**: friends' copies, most recently added first, in `Card / Cover` cards as « Chez mes amis » draws them (« chez Camille »). Tap → Fiche livre. « Tout voir » → `NavigationDestination.friendsLatestBooks`.
  3. **Palmarès**: all-time ranking, up to 8 spines standing on the shelf plank. Spine height grows with the score, and the rank sits above each spine. Spine colour = the work's colour (`ShelfPalette`), with the title written along the spine. An « Œuvres | Auteur·ices » text toggle switches what is ranked. Tapping a spine selects it, and a row under the plank shows « N° k · X exemplaires · Y listes » with the title. Tapping that row opens the work or the author. N° 1 is selected at rest. Shown only from 3 ranked entries.
  4. **Listes récentes**: network lists, the most recently created first, two columns. Each shows overlapping covers, then a line « avatar • N œuvres » as on the Lists tab (a group list gets the `person.2` glyph and the group's name), then the name and the start of the description. Tap → Liste. « Tout voir » → Listes tab, « Dans mon réseau », through `TabRouter`.
- **Score** = friends who hold the work (one per friend, whatever their number of copies or editions) + network lists citing the work (one per list). Equal weight. My copies and my lists never count. Editions are grouped by work. An author's score is the sum of their works' scores. A tie goes to the most recently added. À la une counts only copies and list elements whose `created` falls within the last 30 days. The palmarès counts everything. The calculation is a pure value type, `NetworkPopularity`, in `Model/Network/`, tested without network or SwiftData.
- **Groups.** The lists of my groups' members come in: Activité and Listes › « Dans mon réseau » both show them. Their books do not, in this task.
  - Synced with the friends' lists in `ListModel.syncNetworkLists`, one `/api/lists/by-creators` per 50 creators, members who are already friends counted once. inventaire.io returns only the lists I may see.
  - A group list is labelled with its group. A `group:<id>` visibility key names that group; otherwise it is the first group I share with the creator, by name.
  - A creator who is both a friend and a group member shows as a friend.
  - `EntityList.friendCreator` stays; « Dans mon réseau » learns about group creators.
- **Empty.** Each empty section is hidden. With no friend and no group, Activité shows the paper tag of « Chez mes amis » (`SearchFriendsInvitationTag`), which leads to « Ajouter des ami·es lecteur·ices ».
- **Where it lives.**
  - `Features/Network/Activity/`: `NetworkActivityView`, `ActivityFeaturedSection`, `ActivityLatestBooksSection`, `ActivityPodiumSection`, `ActivityRecentListsSection`.
  - `Model/Network/NetworkPopularity.swift` for the score.
  - `AppModels/List/ListModel.swift` for the group lists sync.
  - Views read the store through `@Query` (ADR 0001); nothing is fetched just to draw Activité.
- **Copy** follows `wording.md` (tu, inclusive). New strings in `Localizable.xcstrings`, fr and en.
- **e2e.** `UITests/E2EScenarioTests.swift` relies on `e2e.network.segment` and on Réseau opening on Amis. The scenario must pick Ami·es explicitly. Don't run it unasked.

## Acceptance criteria

- Réseau opens on « Activité », the first of three segments « Activité | Ami·es | Groupes ». Activité has no « + » in the bar; Ami·es and Groupes still have theirs.
- With a friend who added a copy of a work 3 days ago and a friend's list citing it created this week, À la une shows that work with « Chez 1 ami·e · dans 1 liste ». Tapping it opens the work.
- With fewer than 2 points over the last 30 days, À la une is absent.
- Nouveautés lists friends' copies, newest first, each « chez <name> ». Tapping one opens its Fiche livre; « Tout voir » opens the friends' latest books screen.
- The palmarès draws up to 8 spines, taller for a higher score, rank above, title on the spine. N° 1 is selected and its row reads « N° 1 · X exemplaires · Y listes ».
- Tapping spine 3 moves the selection and the row to N° 3; tapping the row opens that work. « Auteur·ices » ranks authors the same way.
- With fewer than 3 ranked works, the palmarès is absent.
- `NetworkPopularity` tests:
  - A friend holding 2 editions of a work counts 1.
  - My own copy and my own list count 0.
  - 2 lists citing the work count 2.
  - An author's score is the sum of their works'.
  - A tie goes to the most recently added.
  - A copy added 31 days ago counts in the palmarès, not in À la une.
- Listes récentes shows the network's lists, newest first, two columns. A list made by a group member who is not a friend reads « <group> • N œuvres » with the group glyph. Tapping opens the Liste. « Tout voir » opens Listes on « Dans mon réseau ».
- Listes › « Dans mon réseau » shows that same group list, labelled with the group.
- A reader with no friend and no group sees only the invitation paper tag on Activité. Tapping it opens « Ajouter des ami·es lecteur·ices ».
- Activité in dark mode: every text readable on `background/default`.
- The e2e scenario's Réseau steps select Ami·es explicitly (code read; not run).

## Implementation

## Review

## Verification

## Feedback
