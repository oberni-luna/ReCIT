# How big my network is, under Réseau's title

Closed on 2026-12-21, task [#202](https://github.com/oberni-luna/ReCIT/issues/202), PR #211, sprint « Réseau ».
iOS only; the Android port is [0126](0126-android-network-counts-and-menus.md).

Réseau says how many books and lists my network holds, mine included: « 1 236 livres • 17 listes »
(« 1,236 books • 17 lists »). The same line on Activité, Ami·es and Groupes.

## What it does

- **Where.**
  - iOS 26 and later: the navigation subtitle of Réseau, under the large title, and under the small title once
    the page scrolls.
  - Below iOS 26, where `.navigationSubtitle` does not exist: the last row of Réseau's list, centred, grey, with
    no cell background. It scrolls with the content.
- **Books** are copies (« Livre » in the glossary), counted three ways:
  - Mine: the local store once my inventory has synced, since it follows every add and delete; my snapshot count
    from inventaire.io before that.
  - My friends' and the members' of my groups: their snapshot count (`User.itemCount`). Their books are not in
    the store, at least not the group members', but their count is.
  - Each reader counts once, however many groups we share; I am never counted as a member.
- **Lists** are those the Lists tab shows: mine, then « Dans mon réseau » (friends and members of my groups),
  through `ListsTabSections`. A stranger's list opened from a link (0094) stays out.
- **Numbers** are grouped by the phone's locale (« 1 236 », « 1,236 ») and pluralized by the catalog
  (« 1 livre • 1 liste »; French puts 0 in the singular).
- **Nothing to count**, no book and no list: no line.

## Technical surface

- `Features/Network/NetworkCount`: the pure rule, `init(myBooks:users:groups:lists:myUserId:)` and
  `myBooks(myUser:localCount:)`. Tested in `NetworkCountTests` (a friend in two of my groups counted once, me as a
  member counted once, members missing from the store ignored, a stranger's list left out, zero, snapshot before
  sync).
- `NetworkCountReader`: the `@Query` results (my items by owner, users, stored groups, lists) turned into one
  `Text`, or `nil`. The subtitle and the footer both read it, so the two places never disagree.
- `View+networkCountSubtitle`: `.networkCountSubtitle()` after `.navigationTitle` in `NetworkView`, under
  `#available(iOS 26.0, *)`. An empty count passes an empty text rather than dropping the modifier: a branch
  would change `NetworkList`'s identity and restart Activité's digest.
- `NetworkCountFooter`: the last section of `NetworkList` under `#unavailable(iOS 26.0)`.
- Catalog: `network.count %lld %lld`, `%#@books@ • %#@lists@` with plural substitutions.

## Not done

- Seen only through the build and the unit tests: whether iOS 26 draws a blank line for an empty subtitle is
  still to be checked on screen.
