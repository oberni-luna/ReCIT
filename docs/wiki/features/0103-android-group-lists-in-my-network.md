# My groups' lists, in « Dans mon réseau », on Android

Closed on 2026-12-19, task [#184](https://github.com/oberni-luna/ReCIT/issues/184), PR #186 onto
`sprint/reseau-activite` (sprint « Réseau Activité »). The Android port of iOS
[0102](0102-group-lists-in-my-network.md) (#181), for a joint iOS + Android release. It widens Android's
« Dans mon réseau » ([0077](0077-android-catches-up-with-1-9-0.md)), which held my friends' lists only, to the
members of my groups ([0046](0046-android-groups.md)). #185, the Activité tab on Android ([0105](0105-android-reseau-activity-tab.md)), builds on it.

## What it does

- **More lists in « Dans mon réseau ».** Lists made by the admins and members of my groups come in with my
  friends', as inventaire.io returns them: the server sends only the lists I may see.
- **Order unchanged**: most recently changed first, friends' and groups' lists mixed.
- **The line above the name.**
  - A friend's list still shows the friend's picture and name, even when we also share a group.
  - Otherwise the groups glyph (`Icons.Outlined.Groups`, as the Réseau groups list), at the avatar's size and
    silent to TalkBack, and the group's name: « Polars • 14 œuvres ».
  - When I share several groups with the maker, the first by name wins: inventaire.io never tells a reader
    which group a list was shared through.
- **Opening.** A group member's list opens read-only, like a friend's.
- **Leaving a group.** The lists that only that group gave me leave « Dans mon réseau » with it. They stay in
  Room, like a stranger's opened on their profile.
- **At launch.** Groups are held in memory, not in Room: a group member's list already stored shows once the
  groups have synced, a few seconds in. Friends' lists show at once, as before.
- **Recherche and the Fiche livre unchanged.** Android's Recherche has no lists section (iOS 0098 not ported);
  « Dans les listes » on the Fiche livre keeps my lists and my friends'. Since
  [0124](0124-android-lists-friends-and-groups-in-search.md), Recherche has a lists section, without my groups' lists.

## Technical surface

- **The sync.** `SessionCoordinator.refresh` already syncs groups before network lists. It now passes
  `NetworkListCreators.of(friendIds, groups.myGroups.first().mine, me.id)` to
  `ListRepository.syncNetworkLists(creatorIds)`.
  - Creators = my friends ∪ the admins and members of my groups (`memberIds`), minus me, each counted once.
  - 50 per `/api/lists/by-creators` request (`ListCreatorBatches`), each batch pruning only its creators
    (`ListSyncPlan`), as before.
- **The owner rule.** `EntityListEntity.networkOwner(myUserId, friendsById, groups): NetworkListOwner?`, pure,
  beside `friendCreator` in `data/db/Entities.kt`:
  - the friend who made the list, else
  - the first of my groups whose admins or members hold its maker (`role(of:)?.belongs`), by
    `ReaderGroup.byName` (name by `Collator`, then id), else
  - `null`: my lists and strangers'.
- **`NetworkListOwner`** (`data/lists/`, `Friend(user)` / `Group(group)`, `name`) replaces `UserEntity` as the
  owner in `NetworkListEntry`, `ListRowModel` and `ListRow`; `BookViewModel` wraps its friend owner.
- **`ReaderGroup.byName`** is the one name-then-id order, shared with `MyGroups.of`. It is a getter, so each use
  takes a fresh `Collator` in the current language.
- **`ListsTabSections.of`** takes my groups; `ListsViewModel` combines `GroupRepository.myGroups` (mine).
- **Read-only** needs no change: the lists are stamped with their creator, so `EntityListViewModel`'s
  `!isCreatedByMe` holds.
- No Room change, no migration, no string added.

## Tests

- `NetworkListOwnerTest`: a friend's list shows the friend even in a shared group; two shared groups → the first
  by name; my own list and a stranger's get nothing; someone only invited to a group is not shared through it.
- `NetworkListCreatorsTest`: 120 friends and members together → batches of 50 / 50 / 20, a reader in both sets
  once, me never; without groups, friends only. It counts batches, one `by-creators` request each.
- `ListsTabSectionsTest`: a member's list shows the group, a friend's the friend; once I leave the group its
  members' lists leave and my friends' stay.
- `./gradlew :app:assembleDebug :app:testDebugUnitTest`: build green, 772 tests, none failing.

## Not done, not verified

- **Never run signed in.** No test account shares a group with anyone, and nothing was seen on an emulator.
- **The e2e scenario** does not play this section.
