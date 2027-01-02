# Painted empty screens

Closed on 2026-12-20, task [#193](https://github.com/oberni-luna/ReCIT/issues/193), PR #195. iOS only;
the Android port is [0127](0127-android-painted-empty-screens.md).

Every empty screen shows a painting by Vilhelm Hammershøi (1864–1916). The paintings are in the public domain.
Each one hangs in a wooden frame with a mat, with its credits under it, then a title, a sentence and up to two
buttons. Touching the painting opens it full screen.

Design: Figma, page `Empty screens`, section `Écrans vides · Œuvres` (`1321:502`). The full screen is
`1333:1230` / `1333:1264` / `1333:1312`. Ids, sources and divergences are in
[figma-library](../design-system/figma-library.md).

## What it does

**One painting per screen.**

| Screen | When | Painting | Buttons |
|---|---|---|---|
| Inventaire | no book and no étagère, after the first sync | Strandgade, soleil sur le plancher (1901) | « Scanner un livre » · « Rechercher un livre » |
| Listes | no list, mine or my network's | Intérieur au chevalet, Bredgade 25 (1912) | « Créer une liste » |
| Réseau · Activité | no friend, no group | Soleil dans le salon III (1903) | « Ajouter des ami·es » · « Trouver un groupe » |
| Réseau · Ami·es | no friend; invitations stay above | Ida lisant une lettre (1899) | « Inviter des ami·es » · « Ajouter des ami·es » |
| Réseau · Groupes | no group; invitations and requests stay above | Les quatre pièces (1914) | « Trouver un groupe » · « Créer un groupe » |
| Recherche | at rest, no recent search | Les Hautes Fenêtres (1913) | none |
| Étagère (Livres) | no book on it | Poussière dansant dans les rayons du soleil (1900) | « Ajouter des livres » |
| Liste (Livres) | no element | Intérieur, femme lisant (1900) | « Rechercher un livre » · « Scanner un livre » |
| « Ajouter à « … » » | no book in my inventory | Repos (1905) | « Scanner un livre » · « Rechercher un livre » |

- **The copy uses tutoiement**, as the rest of the app; the mockups were corrected to match. The texts are in the
  task file and in `Localizable.xcstrings` under `empty_state.*`.
- **A friend's empty étagère or liste** shows the same painting, with no button and a third-person sentence that
  names them: « Marie n'a pas encore rangé de livre ici. » When the owner is unknown, the sentence is neutral.
- **The frame.** A 9-slice image: oak in light, walnut in dark. The mat (9 pt, off-white, inner shadow, bevel) is
  drawn in SwiftUI. Under the frame: the title with its year, then « Vilhelm Hammershøi (1864–1916) ». Painting
  titles are translated into English.
- **Full screen.** It zooms out of the frame over the Regular material, like a cover (0029) or an author's photo
  (0085). The canvas is shown alone with its caption (title, « Vilhelm Hammershøi, year », « museum · domaine
  public »). The caption fades out once zoomed and comes back at scale 1.
- **Recherche.** The painting leaves while the keyboard is up; only the title and sentence stay, centred above the
  keys. « Chez mes ami·es » is gone from the rest state: my friends' copies answer only a typed query, in the
  local section.
- **Étagère and Liste.** The pinned « Ajouter des livres » and the add bar are hidden while the screen is empty;
  they come back with the first book. From « Ajouter à « … » », scan and search close the sheet first, then route
  (`ShelfDetailView.afterAddingBooks`, run in `onDismiss`).
- **Inviting friends.** « Inviter des ami·es » on the empty Ami·es and in « Ajouter des ami·es »
  (« Pas encore sur inventaire.io ? », while searching) opens the system share sheet. It shares my own profile
  link `link.exlibris.lunabee.ovh/users/<me>` with the subject « Rejoins-moi sur Ex-libris ». Before my user
  is known, the button is absent. On the empty Ami·es it is the primary button, above « Ajouter des ami·es »
  ([#232](https://github.com/oberni-luna/ReCIT/issues/232)). Groups keep « Inviter par e-mail » ([0100](0100-email-invitations.md)).
- **What stays from [0021](0021-empty-shelf-first-steps.md).** With books but no étagère, the « Ranger » card stays.
  Its heading now uses the painted states' title style (`.title50`), wraps on two lines and uses tutoiement. The card keeps a populated shelf's height at default sizes and grows taller when large text needs room, the tag still on the plank. With étagères but no book, the normal screen stays: header, carousel, « Tous les livres ».
  The `.scan` errand is gone.
- **Accessibility.** VoiceOver reads the painting as one button, « Peinture : <title>, Vilhelm Hammershøi,
  <year> », which opens the full screen. The credits are not read a second time. This label is the one place the app writes « Peinture » for what the glossary calls a Tableau.

## Technical surface

- `Features/Components/PaintedEmptyState/`:
  - `EmptyStatePainting`, an enum of the 9 paintings with asset, title, year and museum;
  - `FramedPaintingView`;
  - `PaintedEmptyStateView`, with `primaryAction`, `primaryShare`, `secondaryAction` and `paintingHidden`
    modifiers;
  - `PaintedEmptyStateButton`, an action, and `PaintedEmptyStateSlotButton`, an action or a share, for the two slots;
  - `PaintedEmptyStateSection`, for use in a `List`;
  - `PaintedEmptyStatePage`, a centred scroll page;
  - `ReadOnlyPaintedEmptyState`, for a friend's étagère or liste, with its pure rule `ReadOnlyEmptyCollection` in `Model/EmptyState/`.
- `FullScreenCoverView` takes a `FullScreenCoverSource` (`.remote` / `.asset`) and a `FullScreenCoverCaption`.
  `enlargeablePicture(_:caption:accessibilityLabel:opening:)` sits next to `enlargeablePhoto`.
- `KeyboardVisibilityModifier` (`.keyboardVisibility($isShown)`).
- `DeepLinkShareLink` gains a `title(_:)` modifier and is still the only `ShareLink` in the app.
- `TabRouter.openNetwork()` is deleted: its only caller was the rest-state invitation of Recherche.
- Tokens, code only: `paintingMat`, `paintingMatBevel`, `Shadow.paintingFrame`, `Shadow.paintingMatInner`.
- Assets: `Resources/AppAssets.xcassets/EmptyStates/`, 9 `painting.*` JPEGs from Wikimedia Commons (q85, 2400 px max) and
  `painting.frame` (oak / walnut, @2x and @3x, 13 pt border).
- Removed:
  - `ShelfEmptyStateErrand` and `ShelfEmptyStateAction`;
  - `ListsEmptyStateView`, `ListsExplanationTag` and `ListsCreateTag`, from 0022;
  - `ActivityInvitationSection`;
  - `SearchFriendsSection`, `SearchFriendsInvitationTag`, `FriendsCarouselCover` and `FriendsCarouselState`,
    the rest-state carousel of 0037.
  - `FriendsLatestBooksView` stays: Activité's « Tout voir » pushes it.
- Accessibility ids:
  - `e2e.emptyState.painting`;
  - `e2e.shelves.empty.{scan,search,sort}`, `e2e.lists.empty.create`, `e2e.activity.empty.*`;
  - `e2e.friends.empty.share`, `e2e.addFriends.share`;
  - `e2e.shelf.empty.addBooks`, `e2e.shelfAddBooks.empty.{scan,search}`, `e2e.list.empty.{search,scan}`.
  - The e2e Activité step now accepts `e2e.activity.empty.addFriends`.

## Tests

- `EmptyStatePaintingTests` (7): every painting has an asset, a title and a year; credits in French and English.
- `ReadOnlyEmptyCollectionTests` (4): étagère or liste, with or without a name, in French and English.
- `FriendsCarouselStateTests` were deleted with their type.

## Not done, not verified

- **Seen by the user on an iPhone**, screen by screen, across five feedback rounds. The agents only rendered the
  component through `ImageRenderer`; the e2e scenario builds but was not run.
- **Ida lisant une lettre** is the 800 × 903 file. The HD one (3086 × 4000) crops the door on the right.
- **No Alegreya Italic** is bundled, so painting titles are upright where the mockup has them in italic.
- **Author lists**: the primary button reads « Ajouter un·e auteur·ice », while the sentence still speaks of books.
- **The friends' e-mail invitation path** (`EmailInvitationTarget.friends`, its sheet and strings) is still in the
  code, though nothing in the app leads to it any more.
- **The sorting tips** of [0015](0015-sorting-tips.md) still come back after their cross until the gesture is
  learned. The user wants a close to be final: that is a separate task.
