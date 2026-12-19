---
issue: 184
status: todo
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

## Review

## Verification

## Feedback
