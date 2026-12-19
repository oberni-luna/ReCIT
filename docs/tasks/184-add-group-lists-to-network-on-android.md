---
issue: 184
status: to-close
wiki: [[lists]], [[network]], [[0077-android-catches-up-with-1-9-0]], [[0046-android-groups]]
note: Android port of iOS #181, for a joint iOS + Android release. Grilled 2026-12-19.
created: 2026-12-19
---

## Context / Decisions

Port of iOS #181 « Add group lists to network » to `Recit_Android/`. The iOS spec and its code are the reference: `docs/tasks/181-add-group-lists-to-network.md` on `origin/wa/181-add-group-lists-to-network` (`EntityList.networkOwner`, `NetworkListOwner`, `ListModel.syncNetworkLists`). Android only. #185 (Activité tab on Android) builds on it.

Decisions, same as iOS:
- « Dans mon réseau » also holds lists made by members of my groups who are not my friends. Creators asked for = my friends ∪ the members (admins + members) of my groups, minus me, each once, in batches of 50 per `/api/lists/by-creators` (`ListCreatorBatches`). Deletion stays scoped to the creators asked for (`ListSyncPlan`).
- Label: inventaire.io never tells a non-creator which group a list was shared through, so the row reads the **first group I share with the creator, by name**, « <group> • N œuvres », with the group glyph in place of the avatar. A friend who is also in a group shows as the friend.
- One pure rule decides the owner: the friend who made it, else the first shared group by name, else nothing (mine, strangers'). Unit-tested.
- Group lists open read-only, like a friend's. Recherche keeps showing only my lists and friends' lists.
- Leaving a group: that member's lists leave « Dans mon réseau » at once; they stay in Room (not deleted). A friend's lists stay.

Android-specific decision:
- Groups stay **in memory** (`GroupRepository`, feature 0046): no Room table, no migration. `SessionCoordinator.refresh` already syncs groups before network lists, so `syncNetworkLists` reads the groups held then. At launch, group lists already in Room show once the groups have synced (a few seconds); friends' lists show at once, as today.

## Acceptance criteria

- A list made by a member of one of my groups who is not my friend appears in Listes › « Dans mon réseau » after a sync.
- Its line reads « <group name> • N œuvres » with the group glyph.
- Tapping it opens the list read-only (no edit actions).
- A list made by a friend who is also in one of my groups shows the friend's picture and name, not the group.
- Owner-rule unit tests:
  - a friend's list → the friend, even when they share a group with me;
  - a group member's list with two shared groups → the first by name;
  - my own list → none;
  - a stranger's list → none.
- Sync unit test: with 120 friends and group members together, the sync sends 3 `by-creators` requests, and a reader in both sets counts once; I am never asked for.
- After I leave the group, that member's lists leave « Dans mon réseau »; a friend's lists stay.
- Recherche does not show group lists.

## Implementation

- Owner rule: `NetworkListOwner` (`Friend(user)` / `Group(group)`, `name`) in `data/lists/NetworkListOwner.kt`; `EntityListEntity.networkOwner(myUserId, friendsById, groups)` beside `friendCreator` in `data/db/Entities.kt`: the friend first, else the first shared group by `Collator` name then id (belonging by `role(of:)?.belongs`), else `null`.
- Sync: `NetworkListCreators.of(friendIds, myGroups, myUserId)` (friends ∪ my groups' `memberIds`, distinct, minus me) in `data/lists/`; `SessionCoordinator.refresh` passes it, after `syncMyGroups`, from `MyGroups.of(…).mine`; `ListRepository.syncNetworkLists(creatorIds)`, batching and `ListSyncPlan` scope unchanged.
- Lists tab: `ListsViewModel` combines `GroupRepository.myGroups` (mine); `ListsTabSections.of(…, groups)`; `NetworkListEntry.owner` and `ListRowModel.owner` are `NetworkListOwner`; `ListRow` draws the avatar for a friend, `Icons.Outlined.Groups` (as `GroupThumbnail`) for a group, then « <name> • N œuvres ». `BookViewModel` wraps its friend owner.
- Read-only: unchanged path — `EntityListViewModel` uses `!isCreatedByMe`, a member's list carries their `creatorId`.
- Recherche: Android has no lists section (iOS 0098 not ported), so no group list can appear there.
- No strings added; no Room change.
- Tests: `NetworkListOwnerTest` (5), `NetworkListCreatorsTest` (2; batches 50/50/20, each once, me excluded — counts batches, not HTTP requests), `ListsTabSectionsTest` (+2: group label and friend wins; leaving the group).
- Build: `./gradlew :app:assembleDebug :app:testDebugUnitTest` → BUILD SUCCESSFUL, 772 tests, 0 failures.

## Review

Round `validation` (2026-12-19, at /wa-close) — one verifier over the cumulative diff, lenses style ✓ · elegance ✓ · structure ✓ · correctness ✓. All acceptance criteria met in code; none seen running.

Findings, all fixed by autofix (2 rounds):
- 🟡 [elegance] `NetworkListOwner.sharedGroup` repeated `MyGroups.of`'s name-then-id `Collator` order → one `ReaderGroup.byName`, used by both.
- 🟡 [elegance] `SessionCoordinator.refresh` rebuilt `MyGroups.of(…).mine` → reads `groups.myGroups.first().mine`.
- 🟡 [style] `ListCreatorBatches` KDoc still said friends only → « readers ».
- 🟡 [style] `polars` fixture between two tests in `ListsTabSectionsTest` → moved up with the others.
- 🟡 [style] `ListRowView` KDoc line ~150 chars → rewrapped.
- 🟡 [correctness] (round 2) `ReaderGroup.byName` held one `Collator` built at class load → a getter, fresh `Collator` per use.

Verdict: clean. Build + `:app:testDebugUnitTest` green, 772 tests.

## Verification

manual validation — not run by agent (autopilot). run: yours.

## Feedback
