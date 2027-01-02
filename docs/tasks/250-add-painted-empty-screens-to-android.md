---
issue: 250
status: to-close
wiki: [[platform-and-design]], [[android]], [[0106-painted-empty-screens]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0106 with #232's buttons, as the code stands today. The nine paintings, the frame (oak in light, walnut in dark, 9-slice), the mat, the credits, the title, the sentence and the buttons; the table of 0106 says which screen gets what. Words come from the catalog's `empty_state.*`, in both languages.
- Images: same files as iOS, `ReCIT_iOS/Resources/AppAssets.xcassets/EmptyStates/`, in `drawable-nodpi`, re-encoded in WebP, 1600 px at most, to hold the app's size.
- A tap opens the painting in the existing Plein écran, with its caption, which fades once zoomed.
- Inviting uses the invite link of #197.
- A friend's empty étagère or list: named, read-only.
- What stays from 0021: books but no étagère keeps the « Ranger » card.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Each screen of the table, empty, shows its painting, credits, text and buttons, and each button does what it says.
- The pinned add bar is hidden while the étagère or the list is empty.
- Recherche: the painting leaves while the keyboard is up.
- Nothing flashes during a first sync.
- Dark mode: walnut frame. TalkBack reads the painting as one button.
- Unit tests: every painting has an image, title and year; the read-only sentence, with and without a name.

## Implementation

stacked on: wa/248-add-counts-and-menus-to-android-reseau @ 7b214ba3, wa/247-add-people-and-lists-to-android-search @ 40d51ffb

- `ui/common/emptystate/`, `FullScreenPicture.kt`, `FullScreenCaption.kt`. Paintings in `drawable-nodpi` (WebP), walnut frame in `drawable-night-nodpi`, 1.9 MB in all.
- Against flashes: a painted state fades in after 150 ms; Listes waits for my network's lists (`SyncStatus.Domain.NetworkLists`), Activité for friends and groups.
- Keys removed from `values/`, to remove from #244's `values-en/` by whichever lands second: `shelf_empty_scan_{heading,body}`, `shelf_empty_action_{search,scan}_{title,detail}`, `lists_empty_body`, `lists_empty_explain_{title,shelf,list}`, `lists_empty_action_create_detail`, `inventory_search_recents_empty_{title,message}`, `inventory_search_friends_section_invite_{title,detail}`, `groups_empty_{title,message}`, `network_profile_network_empty`.
- e2e: the Activité step reads `e2e.activity.empty.addFriends`. Compiled, not run.
- Divergences from iOS: a publisher list keeps the plain empty state; painting titles in a synthesized italic; the Plein écran opens without the zoom out of the frame; a list whose works are still being fetched is blank.
- Doubt: an empty étagère opened from a link over another overlay opens the scanner under the link dialog.
- Build: `:app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 1026 tests.

## Review

### Round `validation` — 2027-01-02

Four findings, all fixed.

- 🟠 [correctness] `ShelfBooksPage.kt`, `ShelfAddBooksSheet.kt`: an étagère, or my inventory, announced empty while its owner's first sync was not over → `PendingBooks` stands in for the painting: the syncing row while the sync runs, « En attente » without a spinner while it does not.
- 🟡 [correctness] `NetworkScreen.kt`: a failed first read of the groups passed for an empty network → `networkAbsence`, built on `groupsSegmentState`, shows the load-failed sentence of Groupes.
- 🟡 [correctness] `FullScreenCover.kt`: a tall caption was cut at the foot of the screen → `CaptionRoom` bounds it to its reserve, bottom inset counted, and it scrolls past that.
- 🟡 [style] `E2EScenarioTest.kt`: two KDocs still named the invitation tag → « the empty state's button ».

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
