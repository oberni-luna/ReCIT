# My groups' lists, in « Dans mon réseau »

Closed on 2026-12-19, task [#181](https://github.com/oberni-luna/ReCIT/issues/181), PR #182 onto
`sprint/reseau-activite` (sprint « Réseau Activité »). iOS only. Split from #180, which shows the same lists
again in « Listes récentes » on Activité. It widens [0068](0068-lists-in-my-network.md), which held my friends'
lists only, to the members of my groups ([0028](0028-network-tab-and-groups.md)).

## What it does

- **More lists in « Dans mon réseau ».** Lists made by the admins and members of my groups come in with my
  friends', as inventaire.io returns them: the server sends only the lists I may see. Their books do not come in.
- **Order unchanged**: most recently changed first, friends' and groups' lists mixed.
- **The line above the name.**
  - A friend's list still shows the friend's picture and name, even when we also share a group.
  - Otherwise the `person.2` glyph, at the avatar's size and hidden from VoiceOver, and the group's name:
    « Polars • 14 œuvres ».
  - When I share several groups with the maker, the first by name wins.
- **Opening.** A group member's list opens read-only, like a friend's.
- **Leaving a group.** The lists that only that group gave me leave « Dans mon réseau » with it. They stay in the
  store, like a stranger's opened on their profile.
- **Recherche and the Fiche livre unchanged**: their lists stay mine and my friends'.

## Technical surface

- **The sync.** `ListModel.syncNetworkLists(of:groups:myUserId:modelContext:)`.
  - Creators = my friends ∪ the admins and members of my groups, minus me, each counted once, sorted.
  - 50 per `/api/lists/by-creators` request, each batch pruning only its creators, as in 0068.
  - `UserDataSync` calls it after the groups sync, through a private helper that reads `StoredGroup` and passes
    `groupModel.myGroups(from:).mine`.
- **The owner rule.** `EntityList.networkOwner(myUserId:friendsById:groups:) -> NetworkListOwner?`, pure, in
  `Model/UserData/EntityList+Group.swift`:
  - the friend who made the list (`friendCreator`), else
  - the first of my groups by name whose admins or members hold its maker (`role(of:)?.belongs`), else
  - `nil`: my lists and strangers'.
- **Why not the list's own key.** inventaire.io sends a list seen through a group without its `group:<id>`
  visibility key, and `VisibilityAttributes` drops such keys on decode. No key can name the group, so the rule
  uses the group shared with the maker.
- **`NetworkListOwner`** (`Model/Lists/`, `.friend(User)` / `.group(ReaderGroup)`, `name`) replaces `User` in
  `NetworkListEntry`, `ListRowView`, `ListRowMetaLine` and `ListSearchMatch`.
- **`ListsTabSections`** takes `groups:` (default empty). Listes passes my groups, Recherche passes none.
- **Read-only** needs no change: the lists are stamped with their creator, so `isCreated(byMe:)` is false.
- `ReaderGroup.mock` and `GroupMembership.mock` added; `ListRowMetaLine` has previews for a friend, a group and
  mine.

## Tests

- `EntityListGroupTests`: two shared groups → the first by name; a friend's list shows the friend, even in a
  shared group; my own list gets nothing; a maker in none of my groups gets nothing.
- `NetworkListsTests`: friends and members asked about once each, never me, fifty at a time (120 → 3
  `by-creators` requests); a member's lists stored stamped with their maker.
- `ListsTabSectionsTests`: friends' and members' lists mixed, most recently changed first; leaving the group
  drops a member's lists, a friend's stay.
- Whole `ReCIT_iOSTests` target: 1,465 passed; `WorkEditionResolverTests/resolvesTheFrenchEdition` fails on an
  English-first simulator, untouched here.

## Not done, not verified

- **Not seen signed in with a group list.** The e2e test account shares no group with anyone, so its Listes tab
  shows only friends' rows. A smoke launch on the iPhone 17 simulator reached the signed-out welcome screen.
- **The e2e scenario** does not play this section.
- **Android**: not in this task (#184).
