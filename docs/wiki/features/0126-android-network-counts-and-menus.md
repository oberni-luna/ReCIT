# Counts and menus in Réseau, on Android

Closed on 2027-01-02, task [#248](https://github.com/oberni-luna/ReCIT/issues/248),
PR [#260](https://github.com/oberni-luna/ReCIT/pull/260) onto `sprint/android-1-7`.
The Android port of iOS [0109](0109-network-count.md) and [0110](0110-network-header-counts.md), with the « + » menus of
[#203](https://github.com/oberni-luna/ReCIT/issues/203) and the friend actions of [#204](https://github.com/oberni-luna/ReCIT/issues/204).

## What it does

- **Under Réseau's title**, « 1 236 livres • 17 listes », on the three segments. It counts my books, those of my friends
  and of my groups' members, and the lists the Listes tab shows. Each reader counts once, I am not counted as a member,
  and a stranger's list stays out. With nothing to count, there is no line.
- **Section headers** read « Ami·es • N » and « Mes groupes • N ». During the first sync they carry no number.
- **The « + »** offers what the segment is about:
  - Ami·es: « Chercher un·e ami·e », « Inviter un·e ami·e »;
  - Groupes: « Rejoindre un groupe », « Créer un groupe »;
  - Activité: all four.
- **Under my friends**, a card offers to find or invite one more.
- « Trouver un groupe » now reads « Rejoindre un groupe » everywhere.

« Inviter un·e ami·e » shares the link of [0119](0119-android-personal-invite-link.md), and is absent while my username
is unknown.

## Technical surface

- `ui/network/NetworkCount.kt` is the pure rule, over `ListsTabSections`. My books come from the store once my inventory
  has synced, from my snapshot count before. The others' come from their snapshot count, since their books are not all
  in the store.
- `RecitTopBar` gains a `subtitle`. `NetworkAddMenu.kt` is the menu, and `NetworkSegment` says what it offers.
- TalkBack reads « Ami·es, 38 » rather than the bullet.

## Tests

`NetworkCountTest` (6): a friend in two groups counted once, me left out, a stranger's list, nothing to count. Build
green, 836 tests at the end of the task.

## Not done, not verified

- **Groups are in memory**, not in Room. At launch the count leaves their members out, then jumps once they load.
- **Build and unit tests only** in the task, and nothing was seen on screen after the review fixes. To look at: the
  subtitle at the largest font size, and the title moving when the count first arrives.
