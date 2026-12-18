---
issue: 181
status: todo
wiki: [[lists]], [[network]], [[0068-lists-in-my-network]], [[0028-network-tab-and-groups]]
note: Split from #180 (Réseau Activité). Grilled with it on 2026-12-18.
created: 2026-12-18
---

## Context / Decisions

Split from #180, which shows these lists again in « Listes récentes » on Activité and is blocked by this task. iOS only.

Today « Dans mon réseau » (Listes tab, feature 0068) shows my friends' lists only: `ListModel.syncNetworkLists` fetches them, and `EntityList.friendCreator` picks the friend who made each list. This task adds the lists made by the members of my groups.

- **What comes in.** Lists made by members of my groups, as inventaire.io returns them. The server only returns the lists I may see. Their books do not come in.
- **Sync.** Done with the friends' lists, in `ListModel.syncNetworkLists`: one `/api/lists/by-creators` per 50 creators.
  - Creators = my friends + the members and admins of my stored groups (`StoredGroup`), me excluded, each counted once.
  - Stamped with `creatorId` and pruned per creator, as friends' lists already are (feature 0068).
- **Label.**
  - A list made by a friend still shows the friend, even when they are also a member of one of my groups.
  - Otherwise the list belongs to a group:
    - its `group:<id>` visibility key names that group;
    - without that key, it is the first group, by name, that I share with the creator.
  - The rule lives next to `friendCreator`, in `Model/UserData/EntityList+Group.swift`, as a pure function tested without SwiftData.
- **Row.** In « Dans mon réseau », a group list's line above the name reads « <group> • N œuvres » with the `person.2` glyph where a friend's list has the friend's picture. Order is unchanged: most recently changed first, friends' and groups' lists mixed.
- **Opening.** A group list opens read-only, like a friend's list.
- **Leaving a group.** Once I am no longer a member, the next sync prunes the lists that only that group gave me.

## Acceptance criteria

- A list made by a member of one of my groups, who is not my friend, appears in Listes › « Dans mon réseau » after a sync.
- Its line reads « <group name> • N œuvres » with the group glyph.
- Tapping that list opens it read-only.
- A list made by a friend who is also in one of my groups shows the friend's picture and name, not the group.
- Group-label tests:
  - a `group:<id>` key names that group;
  - with no key and two shared groups, the first by name is used;
  - a friend creator never gets a group label;
  - my own list gets no label.
- With 120 friends and group members together, the sync sends 3 `by-creators` requests, and a reader in both sets counts once.
- After I leave the group, the next sync removes that member's lists from « Dans mon réseau ». A friend's lists stay.

## Implementation

## Review

## Verification

## Feedback
