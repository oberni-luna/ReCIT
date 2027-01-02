# Deleting a group, when I am its only admin, on Android

Closed on 2027-01-02, task [#253](https://github.com/oberni-luna/ReCIT/issues/253),
PR [#267](https://github.com/oberni-luna/ReCIT/pull/267) onto `sprint/android-1-7`.
The Android port of iOS [0056](0056-deleting-a-group.md), on the group screens of [0046](0046-android-groups.md).

inventaire.io has no call that deletes a group: it drops one when its last member leaves. The app therefore removes
each member, then leaves.

## What it does

- **« Supprimer le groupe »** is the last line of a group's « … », in red, for an admin. With another admin in the
  group it is greyed, with the reason under it. A member does not see it.
- **A confirmation** counts the members who will be removed and says that it cannot be undone.
- **While it runs**, a spinner shows and going back is off. Then the app returns to the groups and the snackbar says
  « Groupe « X » supprimé ».
- **A refusal halfway** stops there. The members already removed stay removed, and the group is read again so that the
  screen shows who is left.

## Technical surface

- `GroupRepository.deleteGroup`: a fresh read, a `Kick` for each member, then `Leave`. Server-first. The fresh read
  counts whoever joined meanwhile, and stops everything with `GroupTransitionError.OtherAdmins` if another admin was
  named.
- It runs in the application's scope, so that leaving the app's screen does not cut it halfway.
- `ReaderGroup.canDelete` is the rule, `ui/network/groups/GroupMenu.kt` the menu, `GroupDeletion` the state the screen
  follows.
- `Navigator.remove(destination)` takes the deleted group out of the stack. Popping instead closed a member's profile
  opened over it, and left an endless spinner.

## Tests

`GroupDeletionTest` (4): the order of the calls, another admin found by the fresh read, a refused removal that stops
before leaving. `ReaderGroupTest` and `NavigatorTest` cover the rule and the stack. Build green, 825 tests at the end
of the task.

## Not done, not verified

- **Never run against inventaire.io**, only against a mock server. Build and unit tests only in the task; nothing was
  seen on screen after the review fix.
- As on iOS, the rest of the screen can still be tapped while it runs.
- If the read after a refusal fails too, the screen keeps showing members already removed.
