# Painted empty screens, on Android

Closed on 2027-01-02, task [#250](https://github.com/oberni-luna/ReCIT/issues/250),
PR [#264](https://github.com/oberni-luna/ReCIT/pull/264) onto `sprint/android-1-7`.
The Android port of iOS [0106](0106-painted-empty-screens.md), with its buttons as they stand today.

An empty screen shows a framed Vilhelm Hammershøi painting with its credits, a title, a sentence and its ways out.

## What it does

| Screen, when empty | Buttons |
| --- | --- |
| Inventaire, « Ajouter à « … » » | « Scanner un livre », « Rechercher un livre » |
| Étagère | the one that adds books |
| Listes | the one that creates a list |
| Liste | search, and scan for works |
| Activité | « Ajouter des ami·es », « Rejoindre un groupe » |
| Ami·es | « Inviter des ami·es », « Ajouter des ami·es » |
| Groupes | « Rejoindre un groupe », « Créer un groupe » |
| Recherche | none; the painting leaves while the keyboard is up |
| A friend's étagère or Liste | none; the sentence names them when they are known |

- **A tap on the painting** opens it in the Plein écran with its caption, which fades once zoomed.
- **The frame** is oak in light and walnut in dark. TalkBack reads the painting as one button.
- **The pinned add bar** is hidden while the étagère or the Liste is empty.
- **Nothing is announced empty too soon.** A painted state fades in after 150 ms, and waits for the first sync it
  depends on. Until then, missing books show the syncing row or « En attente ».
- Books but no étagère still shows the « Ranger » card of [0021](0021-empty-shelf-first-steps.md).

## Technical surface

- `ui/common/emptystate/`: `PaintedEmptyState`, `EmptyStatePainting` (the nine paintings), `FramedPainting`, `NineSlice`
  for the frame, `ReadOnlyEmptyCollection` for a friend's sentence.
- Images are iOS's, in WebP at 1600 px at most, 1.9 MB with both frames: `drawable-nodpi`, and `drawable-night-nodpi`
  for the walnut.
- `FullScreenPicture` lets the Plein écran show a resource as well as an address. `CaptionRoom` keeps a tall caption on
  the screen, and lets it scroll.
- `PendingBooks` and `networkAbsence` come from the review: an étagère still syncing, or groups that could not be read,
  passed for empty.

## Tests

`EmptyStatePaintingTest` (6), `ReadOnlyEmptyCollectionTest` (4), `NineSliceTest` (3), `CaptionRoomTest` (4),
`NetworkAbsenceTest` (3). Build green, 1026 tests at the end of the task.

## Not done, not verified

- **Build and unit tests only** in the task; nothing was seen on screen after the review fixes.
- A Liste of publishers keeps its plain empty state, and a Liste whose works are still being fetched is blank.
- The painting opens without zooming out of its frame, and its titles use a synthesized italic.
- To look at: an empty étagère opened from a link over another overlay opens the Scanner under the link's dialog.
- The end-to-end scenario's Activité step reads the new button. It passed on
  2027-01-02, on an account with friends, so without the painting.
