---
issue: 181
status: to-close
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
  - Otherwise the list belongs to the first group, by name, that I share with the creator. (Amended while coding: inventaire.io sends a list seen through a group without its `group:<id>` key, and `VisibilityAttributes` drops such keys on decode, so no key can name the group.)
  - The rule lives next to `friendCreator`, in `Model/UserData/EntityList+Group.swift`, as a pure function tested without SwiftData.
- **Row.** In « Dans mon réseau », a group list's line above the name reads « <group> • N œuvres » with the `person.2` glyph where a friend's list has the friend's picture. Order is unchanged: most recently changed first, friends' and groups' lists mixed.
- **Opening.** A group list opens read-only, like a friend's list.
- **Leaving a group.** Once I am no longer a member, the lists that only that group gave me leave « Dans mon réseau » with the group. They stay in the store, like a stranger's opened on their profile: an ex-member cannot be told apart from one.

## Acceptance criteria

- A list made by a member of one of my groups, who is not my friend, appears in Listes › « Dans mon réseau » after a sync.
- Its line reads « <group name> • N œuvres » with the group glyph.
- Tapping that list opens it read-only.
- A list made by a friend who is also in one of my groups shows the friend's picture and name, not the group.
- Group-label tests:
  - with no key and two shared groups, the first by name is used;
  - a friend creator never gets a group label;
  - my own list gets no label.
- With 120 friends and group members together, the sync sends 3 `by-creators` requests, and a reader in both sets counts once.
- After I leave the group, that member's lists leave « Dans mon réseau ». A friend's lists stay.

## Implementation

- Sync: `ListModel.syncNetworkLists(of:groups:myUserId:modelContext:)`. Creators = friends ∪ admins and members of my groups, minus me, deduped and sorted, 50 per `by-creators` request, each batch pruning only its creators. `UserDataSync` passes the groups I belong to (`groupModel.myGroups(from:).mine`) through a private helper, after the groups sync.
- Owner rule: `EntityList.networkOwner(myUserId:friendsById:groups:) -> NetworkListOwner?` in `Model/UserData/EntityList+Group.swift`, pure: the friend who made it, else the first shared group by name (private `sharedGroup`, belonging by `role(of:)?.belongs`); `nil` for my lists and strangers'.
- Owner: `NetworkListOwner` (`.friend(User)` / `.group(ReaderGroup)`) replaces `User` in `NetworkListEntry`, `ListRowView`, `ListRowMetaLine`, `ListSearchMatch`. A group row draws `person.2` at the avatar's size, hidden from VoiceOver.
- `ListsTabSections` takes `groups:` (default empty): Listes passes my groups, Recherche passes none, so search is unchanged.
- Read-only unchanged: group members' lists are stamped with their creator, so `isCreated(byMe:)` is false.
- `ReaderGroup.mock`, `GroupMembership.mock` added; `ListRowMetaLine` gained previews.
- Files: new `Model/UserData/EntityList+Group.swift`, `Model/Lists/NetworkListOwner.swift` (`Equatable`), `Tests/EntityListGroupTests.swift`; changed `ListModel`, `UserDataSync`, `ListsTabSections`, `NetworkListEntry`, `ListRowMetaLine`, `ListRowView`, `ListsTabList`, `EntityListView`, `BookListsSection`, `ListSearchMatch`, `ReaderGroup`, `GroupMembership`, and three test files.
- Build: `** BUILD SUCCEEDED **`, SwiftLint green, baseline untouched. Tests: 1466 passed; `RequestPacerTests/runsInOrder()` failed once under load, passes alone (not touched).

## Review

### Validation — 2026-12-19
- Verifier, cumulative diff from `sprint/reseau-activite`: 6 minor, no correctness finding. LENSES style ✓ elegance ✓ structure ✓ correctness ✓.
- Autofix (1 round, implementer):
  - fixed — friend-then-group rule in one pure `EntityList.networkOwner`, tested (was split between `ListsTabSections` and `sharedGroup`) [elegance];
  - fixed — `sharedGroup` belongs through `role(of:)?.belongs`, no array per list × group [elegance];
  - fixed — `NetworkListOwner` moved to `Model/Lists/` [structure];
  - withdrawn — drop the `@Environment` type annotation in `EntityListView`: SwiftLint `explicit_type_interface` fails the build without it (CLAUDE.md and style.md disagree; out of scope) [style];
  - fixed — `ListSearchMatch.owner` doc; two header comments rewrapped [style].
- Re-verify: clean, no new finding.
- Tests: 1465 pass; `WorkEditionResolverTests/resolvesTheFrenchEdition` fails on an English-first simulator, untouched by this task.

## Verification

manual validation — not run by agent. Smoke launch on the iPhone 17 simulator: the app starts on the signed-out welcome screen, no crash. « Dans mon réseau » with a group list needs a signed-in account with groups.

## Feedback
