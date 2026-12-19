---
issue: 185
status: to-close
wiki: [[network]], [[0046-android-groups]], [[0065-android-end-to-end-scenario]], [[0091-android-catches-up-with-1-10-0]]
note: Android port of iOS #180, for a joint iOS + Android release. Grilled 2026-12-19.
created: 2026-12-19
---

## Context / Decisions

Port of iOS #180 « Add Réseau Activity tab » to `Recit_Android/`. The iOS task is the reference for behaviour, scoring and copy: `docs/tasks/180-add-reseau-activity-tab.md` on `origin/wa/180-add-reseau-activity-tab` (decisions, criteria, three feedback rounds, validation), its Figma mockup X5 (file `S7IvC6GvlcUFe5IgbtvQq6`, node `1290:15221`) and its code (`Model/Network/NetworkPopularity*`, `Features/Network/Activity/*`, `NetworkList`). Blocked by #184: « Listes récentes » shows group lists with their label.

Decisions, same as iOS:
- Réseau: three segments « Activité | Ami·es | Groupes », opening on Activité.
- On Activité, the « + » of the top bar opens a menu: « Ajouter un·e ami·e » (→ « Ajouter des ami·es lecteur·ices ») and « Créer un groupe ». Ami·es and Groupes keep their own « + ».
- Scoring, pure and unit-tested like iOS `NetworkPopularity`:
  - one point per friend holding a work (several editions count once);
  - one point per network list citing it;
  - my copies and my lists count 0;
  - an author scores the sum of their works;
  - a tie goes to the most recently added.
  - À la une covers 30 days, from 2 points. The palmarès covers all time, from 3 entries, up to 8.
  - Unnamed entries are dropped before ranks are numbered.
- Sections, each hidden when empty: À la une (« Le livre du mois », see Feedback round 1), Nouveautés, Palmarès (« Œuvres | Auteur·ices »), Listes récentes. With no friend and no group, only the invitation tag shows.
- A work opens its Fiche livre through `BookAnchor.BestEditionOfWork` (as from Recherche); an author opens the Auteur·ice screen.
- Backdrop: the book of the week's cover, blurred (radius 80) at 10 %, behind all three segments, up under the top bar, fixed while the list scrolls.
- Palmarès on the plank of the Inventaire's étagères, spines painted from covers, heights by score, rank above, title along the spine:
  - a tap selects a spine (it grows, the row below shows « N° k · X exemplaires · Y listes »);
  - a tap on the spine already selected opens it;
  - a long press, then sliding, moves the selection live under the finger, without scrolling the page, and lifting opens nothing;
  - a tap outside the spines does nothing;
  - the selection is clamped when the ranking shrinks.
- Nouveautés:
  - cards with the cover, the title on 2 lines at most, and « chez X » right under;
  - cards top-aligned;
  - each card leans within ±2°, always the same for the same copy.
- Listes récentes: two columns, each headed by a pile of the list's first covers as in « Ranger mes livres », and a group list labelled as in #184.
- Strings: the iOS fr + en strings, inclusive French. English uses « Owned by N friend(s) ».

Android-specific decisions:
- Blur exists only from Android 12 (minSdk 28). **Below Android 12, no backdrop**: Réseau keeps its plain ground.
- The feed is built once per store change, by the screen owning Réseau's list, not per section (the iOS validation finding).
- The palmarès gesture is Compose (tap / long-press-drag), with a haptic on selection. No UIKit-style recogniser to port.
- End-to-end:
  - the Android scenario (`Recit_Android/e2e/`, feature 0065) gains a non-critical step « Réseau › Activité »;
  - it opens Réseau, checks Activité is selected, waits for an `e2e.activity.*` test tag or the invitation tag, and leaves its screenshot;
  - it is built, not run by the agent.

## Acceptance criteria

- Réseau opens on « Activité », the first of « Activité | Ami·es | Groupes ». On Activité, « + » offers « Ajouter un·e ami·e » and « Créer un groupe ». Ami·es and Groupes keep their own « + ».
- With a friend who added a copy of a work 3 days ago and a friend's list citing it created this week, À la une reads « Le livre du mois » over that work's large cover, with the days counted under it (« du 19 novembre au 19 décembre », the month named once when both days share it) and « Chez 1 ami·e · dans 1 liste ». Tapping it opens the Fiche livre.
- With fewer than 2 points over the last 30 days, À la une is absent.
- On Android 12+, the blurred cover (10 %) colours the top of Réseau on all three segments and stays put while the list scrolls. Below Android 12, Réseau has no backdrop.
- Nouveautés lists friends' copies, newest first:
  - each card shows the cover, the title on 2 lines max, and « chez <name> » right under it;
  - the cards are top-aligned; only each cover leans slightly, the same way every time, the text under it stays level;
  - tapping a card opens its Fiche livre;
  - « Tout voir » opens the friends' latest books screen.
- The palmarès draws up to 8 spines on the plank, taller for a higher score, with the rank above, on one white card (a list cell's ground and corners) with its row. N° 1 is selected at rest and drawn larger, and its row reads « N° 1 · X exemplaires · Y listes ».
- A tap on spine 3 selects it and the row shows N° 3. A second tap on it, or a tap on the row, opens the Fiche livre. A tap on the empty plank does nothing. « Auteur·ices » ranks authors, and opening one shows the Auteur·ice screen.
- A long press, then sliding, moves the selection book by book with the row updating live. The page does not scroll meanwhile, and lifting opens nothing. A swipe without the hold scrolls the page.
- With fewer than 3 ranked works, the palmarès is absent.
- Scoring unit tests (as iOS):
  - a friend's 2 editions count 1;
  - mine count 0;
  - 2 lists count 2;
  - an author's score is the sum of their works';
  - a tie goes to the most recent;
  - a copy 31 days old counts in the palmarès, not in À la une;
  - unnamed entries never leave a rank gap.
- Listes récentes shows network lists newest first, in two columns, each list on its own white card with a list cell's corners, headed by a pile of covers; the first column's edge lines up with the palmarès card, the second reaches the right edge, and the cards of a row share a height:
  - a group list reads « <group> • N œuvres » with the group glyph;
  - tapping a list opens it;
  - « Tout voir » opens Listes on « Dans mon réseau ».
- A reader with no friend and no group sees only the invitation tag on Activité, which opens « Ajouter des ami·es lecteur·ices ».
- Dark mode: every text on Activité is readable.
- The Android e2e scenario has the « Réseau › Activité » step. The `:e2e` module builds; the scenario is not run.

## Implementation

- Scoring, pure: `data/network/` — `NetworkCopy`, `NetworkCitation`, `NetworkPopularityKind`, `NetworkPopularityEntry`, `NetworkPopularity` (scores, podium stopping at 8, 30-day featured, store mapping). Feed in `ui/network/activity/NetworkActivityFeed` (it builds on `ListsTabSections`/`NetworkListEntry` from `ui/lists`), built once per store change in `NetworkViewModel` on `Dispatchers.Default`, on every segment (the backdrop needs the featured cover).
- Segment: `NetworkSegment` gains `Activity` first; Réseau always opens on it, held in memory as iOS — the saved `network.lastSegment` preference is no longer read (wiki 0046 to update at close). `NetworkAddButton`: on Activité a menu « Ajouter un·e ami·e » / « Créer un groupe ».
- Screen: `ui/network/activity/` — `ActivitySections`, `ActivityFeaturedSection` (176×264, avatars, « Chez N ami·es · dans M listes »), `ActivityLatestBooksSection` (2 lines, « chez X », `DeterministicTilt` ±2°), `ActivityRecentListsSection` (two columns, `SortPileView` without drag, `ListRowMetaLine` from #184). `TabRouter.openNetworkLists()` scrolls Listes to « Dans mon réseau ».
- Backdrop: `ActivityBackdrop` (blur 80 dp, alpha 0.1, behind the Scaffold, fixed); none below Android 12; bar and band clear when drawn.
- Palmarès: `PodiumShelfGeometry` (pure hit-testing, clamp), `ActivityPodiumShelf` (tap / second tap opens / long-press scrub, `SegmentTick` haptic, drag consumed), `ActivityPodiumSection`, `PaintedSpine` + `data/shelves/SpineStrip`. TalkBack « N° k, <title> ».
- Strings: `values/strings_activity.xml`, French only — the Android app has no `values-en`.
- E2E: step « Réseau › Activité » (non-critical) after « Vérification du contenu de la liste »; tags `e2e.network.segment.*`, `e2e.activity.*`, `e2e.network.addMenu`.
- Deviations from iOS: a spine falls back to `work.image` (no editions on the Room work), covers decoded at 360 px, spines stand on the plank (no `booksOffset`), a pending « Dans mon réseau » scroll waits for the section.
- Tests: `NetworkPopularityTest` (10), `NetworkFeaturedPeriodTest` (3), `NetworkActivityFeedTest` (6), `PodiumShelfGeometryTest` (5), `SpineStripTest` (2), `TabRouterTest` (+1), `GroupsSegmentStateTest` (order).
- Build: `./gradlew :app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` → BUILD SUCCESSFUL, 799 tests (after the adjustments), 0 failures. Agents saw nothing running.

## Review

### Validation — at /wa-close — 2026-12-19
- Rebased onto `sprint/reseau-activite` @ 1e783d5f (#184 landed, PR #186), from the old #184 tip 7f80467a; `git range-diff` identical. The user's adjustments (`939c1097`, `a68c3edd` on `release/reseau-activite`) cherry-picked; the glossary half of the second was already on the sprint.
- Verifier, cumulative diff from the sprint branch (code + Feedback round 1): 4 minor. LENSES style ✓ elegance ✓ structure ✓ correctness ✓.
  - [elegance] `NetworkActivity` carried `featured`, `featuredHolders`, `featuredPeriod` apart → one `ActivityFeatured?`.
  - [elegance] `NetworkPopularity.rankAuthors` filled a mutable map → `flatMap` + `groupBy`.
  - [structure] spine ink literals in `PaintedSpine` → `ShelfPalette.SpineInk` (= `Gray800`) and `ShelfPalette.ParchmentInk`.
  - [style] five `val`s without explicit type → typed.
  - Also noted: the criterion's date example was a day off (« du 19 novembre au 19 décembre », as iOS prints) → criterion fixed.
- Autofix round 1 (implementer): all 4 fixed, no behaviour change. Re-verify: clean, LENSES ✓✓✓✓.
- `./gradlew :app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 799 tests, 0 failures. Scenario not run.
- Code changed since the user's device test: only the autofix's refactors (no visible change).

## Verification

validation: by the user on Android, from `release/reseau-activite`, the adjustments included; the e2e run of 2026-12-19 15:27 played « Réseau › Activité » OK. Agents: build + unit tests only.

## Feedback

### Round 1 — after the iOS validation, on the device — 2026-12-19
- Asked, on iOS #180, then « C'est bon pour iOS, porte les ajustements sur Android »:
  - « les nouveautés : seules les couvertures doivent être penchées, le texte en dessous reste horizontal »
  - « le livre de la semaine : indiquer les dates de la semaine qui est prises en compte dans le calcul »
  - Choice: rename it « Le livre du mois », keeping the 30 days.
  - « inclus les composants "palmarès" et chaque liste dans une card blanche, avec le même border radius que pour les sections des "List" SwiftUI »
  - « Les listes peuvent être plus larges, aligne le bord de la première liste avec la card du palmarès au dessus, et le bord de la 2e colonne de liste sur le bord droit »
- Triage: four adjustments, criteria updated. No rule, no new scope.
- Changes (made on `release/reseau-activite`, validated there by the user, brought here at `/wa-close`):
  - `ActivityLatestBooksSection`: the `DeterministicTilt` moves from the card to the cover's box.
  - « Le livre du mois »; under it `NetworkFeaturedPeriod` writes « du X au Y » from `NetworkPopularity.featuredInterval(now)`, which the featured pick reads too; `NetworkActivity.featuredPeriod`. Tests `NetworkFeaturedPeriodTest`.
  - Palmarès: shelf and selection row on one `groupedCell` (`backgroundGroupedCell`). Each recent list padded on `backgroundGroupedCell`, corners `CornerRadius.rounded`.
  - Listes récentes: rows of two cards sharing a height (`IntrinsicSize.Min`), the pile sized from the column width, edges on the section's.
  - E2E: the « Réseau › Activité » step names « Le livre du mois ».
- Verify: validated by the user on Android from `release/reseau-activite`; nothing rerun by the agent but build and unit tests.
