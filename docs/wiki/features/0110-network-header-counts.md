# How many friends and groups, in Réseau's section headers

Closed on 2026-12-21, task [#206](https://github.com/oberni-luna/ReCIT/issues/206), PR #207, sprint « Réseau ».
iOS only; the Android port is [0126](0126-android-network-counts-and-menus.md).

Réseau › Ami·es and Réseau › Groupes say how many friends and groups I have, in the header of the section that
lists them, the way a reader's profile tabs already do (« Listes • 4 »).

## What it does

- **Ami·es.** The header of my friends' section reads « Ami·es • 38 » (« Friends • 38 »). The number is the rows
  under it: users whose relation is `.friend`, me left out.
- **Groupes.** The header of « Mes groupes » reads « Mes groupes • 4 » (« My groups • 4 »): `MyGroups.mine`,
  the groups I am admin or member of.
- **During the first sync** of the network, the friends' header stays « Ami·es », with no number above the
  syncing row: « Ami·es • 0 » would be a guess.
- **Live.** Both counts come from the lists the views already build from `@Query`, so accepting an invitation or
  leaving a group changes the number on the spot.
- **Unchanged.** The invitations and « Demandes envoyées » headers carry no number.
- **VoiceOver** reads « Ami·es, 38 » and « Mes groupes, 4 », like the profile tabs' « Listes, 4 ».

## Technical surface

- `FriendsSegmentView`: every header goes through one `header(_:)` helper, as in `GroupsSegmentView`.
- Catalog keys: `network.friends %lld`, `network.friends.accessibility %lld`, `groups.mine %lld`,
  `groups.mine.accessibility %lld`. `groups.mine` alone was removed; `network.friends` alone stays for the
  first-sync header.

## Not done

- Seen only through the build: no screenshot, no runtime check by an agent.
