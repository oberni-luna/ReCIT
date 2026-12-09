# A list as a cover flow, and adding a book from it

Shipped on 2026-10-29. PRD 0029 and issues 0141 → 0143, deleted once this write-up existed; an autopilot run whose
decision log is summarised below. Mockup: the `Liste détails` section of the Figma file (`843:12721`), its
`Spec · Liste · Cover flow` panel (`848:500`).

> Since [0088](0088-tab-bar-hidden-on-pushed-screens.md), the tab bar hides on every screen pushed in Listes, a friend's
> list included, set once on the tab's `NavigationStack`; `ListCoverFlowScreen` no longer hides it itself.

## What it does

A list of works or of authors no longer opens on a `List` of rows. It opens in two halves.

- **On top, a cover flow.** The covers sit in a horizontal strip that snaps; the one facing the reader is the
  selection. The others are turned in perspective, their inner edge receding towards the cover in front, pushed aside
  and shaded more with each rank. A list of authors shows portraits in discs. Tapping a turned cover brings it to the
  front; tapping the one in front opens its page. No reflection, no counter.
- **Below, the element facing the reader**: its title and authors (or what inventaire.io says an author is),
  « Mon commentaire » — editable —, « Voir la fiche du livre » / « de l'auteur·ice », « Retirer de la liste », and
  « Ajouté le … » at the foot. Moving to another book **cross-fades** that block while the covers follow the finger.
- **In place of the tab bar**, a bar pinned like a form's: « Ajouter un livre » over « Scanner » and « Rechercher »;
  « Ajouter un·e auteur·ice » over « Rechercher » alone for a list of authors.

**The comment** is written when it is left — the field losing focus, « OK » above the keyboard, or the book swiped
away — optimistically. With the keyboard up the whole screen scrolls under the navigation bar and the add bar steps
aside.

**One book at a time.** Both ways in close on the book added, and the list lands on it.

- **Scanner**: the camera full screen, the recognised book rising with its cover and the round « + » of the inventory
  scanner. « + » adds the edition's work. A collection asks which of its works, with « Toutes les œuvres » last. A book
  the list already holds raises « Ce livre est déjà dans « … » » — « Le voir » lands on it, « Continuer » scans
  another. A lookup that finds nothing (an edition inventaire.io does not have, one without a work, a timeout, a work
  that failed to load) says « Introuvable pour l'instant » on the row, with a round « Réessayer » in place of the « + »
  that looks the same ISBN up again ([#146](https://github.com/oberni-luna/ReCIT/issues/146)).
- **Rechercher**: a sheet. From three characters, « Dans mes livres et chez mes amis » (five at most), then « Œuvres
  sur inventaire.io » — or « Auteur·ices sur inventaire.io » alone for a list of authors. A small « + » at the right of
  each result adds it; what the list already holds carries a check instead. A copy is added as its work.

## Technical surface

- **`EntityListDetail`** keeps its toolbar, its edit sheet and its pop-when-gone; works and authors lists go to
  **`ListCoverFlowScreen`**, publishers lists keep the old « Cette liste est vide ». The old row views are gone.
- **`ListCoverFlowScreen`** (`Features/Lists/`) — an inset grouped list, `DesignSystem.FormList`: a first row on
  the screen's ground, edge to edge (`listSectionHorizontalMargins(0)` from iOS 26), holding **`ListCoverFlowView`**
  and **`ListSelectedTitle`**; then **`ListCommentRow`** and « Voir la fiche … », « Retirer de la liste » with « Ajouté
  le … » as its footer. `ListCommentRow`'s field holds four lines even when empty (`lineLimit(4...)`, since
  2026-10-30), so moving between books with comments of up to four lines no longer moves the rows below it; a longer
  one still grows the field. `ListSelectedTitle` likewise holds the height of a two-line title over a one-line byline,
  its text on the bottom of it and cut beyond, so a work with no author moves nothing either. Every row about the selected book sits in a **`ListCrossFade`** keyed on its uri. The add bar
  goes through `formActionBar(isPresented:)`, with the forms' `.primary()` buttons; `.toolbar(.hidden, for: .tabBar)`. The selection is a **uri**, kept across
  changes of the list: the uri an add asked for, else the same one, else the one that took the removed element's place.
- **`ListCoverFlowView`** — a horizontal `ScrollView` in a `GeometryReader`, with
  `scrollTargetBehavior(.viewAligned(limitBehavior: .alwaysByOne))` and `scrollPosition(id:anchor: .center)`; a plain
  `HStack` (a `LazyHStack` in a list row built nothing); every item laid out `CoverFlowGeometry.step` (64 pt) wide,
  content margins centring the ends, `zIndex` following the distance to the selection, a selection haptic.
- **`ListCoverFlowItem`** — the cover or the portrait, posed in `visualEffect` from its frame in the scroll view:
  `scaleEffect`, `rotation3DEffect` (perspective 0.5), `offset`, `brightness`, measured in the strip's named
  coordinate space (inside a `List`, `.scrollView` was not the strip). Keeps `e2e.listItemRow`.
- **`CoverFlowGeometry`** (`Model/CoverFlow/`, pure, tested) — the finger moves 64 pt (`step`) per book, the covers
  are drawn 38 pt (`pitch`) apart; angle up to 55°, push clearing the front cover by 14 pt, scale down to 0.9, shade
  4 % per rank up to four; all but the shade saturate after one step.
- **`ListModel.updateComment`** — optimistic through `optimistic(...)`, `/api/lists/update-element`; nothing sent
  for an unchanged text or an element still on its optimistic id (the field is disabled meanwhile). Tested.
- **`ListAddSearchView`**, **`ListAddResultRow`** — the sheet; `InventorySearchRanking` for the local section,
  `SearchModel.searchEntity` with `[.works]` or `[.humans]` after a 300 ms wait, `refreshEdition` when a copy's
  edition does not know its works yet.
- **`ListScanView`**, **`ListScanViewModel`**, **`ListScanResultRow`** — `CodeScannerView`, `CameraAccess`,
  `ScanHintView`, `ScanOverlayPalette`, `ScanResultCoverView`, `ScanResultLabelView` and `BatchScanStateMachine`'s
  lookup half, reused from the batch scanner; `refreshEdition(isbn:, autocreate: true)`. « Réessayer » sends
  `BatchScanEvent.retried(code:)`, the one way past the gate for the code the failed row holds; a lookup cancelled by
  a retry applies nothing. `ScanResultLabelView.notFoundCaption(_:)` gives the list its own sentence.
- **`ListAdditionPlan`**, **`ListWorkOption`**, **`ListWorkChoice`** (`Model/Lists/`) — which uris to send, or which
  to show; tested.
- 36 strings (`list.detail.*`, `list.add.*`), fr and en.

## Notable decisions

- **A real scroll view, not a gesture of our own**: inertia, VoiceOver and the screen's vertical scroll come for free.
  The perspective is SwiftUI's `rotation3DEffect`, truer than the mockup's trapezoids.
- **Less touchy after a first device pass**: laid out at the 38 pt overlap, 38 pt of finger moved one book and a
  flick ran through the list. The scroll step became 64 pt, drawn back to 38 pt, and one book per swipe at most.
- **An inset grouped list, not hand-drawn cards**: after the same pass, the rows take the system's corners, and the
  add bar the forms' large buttons and their height.
- **The selection is a uri**: an element added optimistically changes `_id` when the server answers.
- **No « ajouter en double ».** The user asked for a confirmation offering to add a duplicate, but inventaire.io's
  `PUT /api/lists/add-elements` answers an uri already in the list with `alreadyInList` and creates nothing
  (`listings/add_elements.ts`). The alert says the book is there and offers to land on it; `ListAdditionPlan` never
  sends what the list holds.
- **« Retirer de la liste » is red**, like every removal in the app since the swipes were tinted — the mockup drew it
  green.
- **No « Créer ce livre » from this scanner**: `NewBookFlowView` files the created book into the inventory as well.
- **« Réessayer » rather than a precise cause** (#146): a cold lookup chains the edition, its work and its authors
  under one 10 s watchdog, and `resolveEditionWorks` swallows a failed work fetch, so a book that exists could land on
  « not found » and the same barcode stayed gated. The causes still share `.notFound`; a retry is what the reader
  needed. `EntityModel` is untouched, shared with the book screen, Recherche and the duplicates screen. The inventory
  scanner's « Créer ce livre » on a timeout is #154; Android is #155.
- **The growing comment is kept above the keyboard from UIKit.** Below the comment the list ended at « Retirer de la
  liste », so it was already scrolled as far as it goes and each new line went under the keyboard; and neither
  `ScrollViewReader` nor `ScrollPosition` moved this `List`. While the comment is focused, a transparent row as tall as
  the keyboard ends the list, and **`ListKeyboardReveal`** — an empty `UIViewRepresentable` behind the comment row —
  moves the list's scroll view by what the row overruns the keyboard, on every edit. The keyboard's frame comes from
  `keyboardWillShowNotification`.
- **The comment field has `fixedSize(vertical:)`**: laid out while the block faded in under a title on two lines, it
  kept a clipped height.
- **« Scanner » and « Rechercher » stay on one line** (#176). At a slightly larger text size « Rechercher » wrapped to
  « Recherche / r » beside « Scanner ». The fix sits in `LargeButtonStyle.makeBody` (`lineLimit(1)`,
  `truncationMode(.tail)`), so every `.primary()`, `.secondary()` and `.destructive()` button holds one line and ends
  with « … » when its label is too wide; Dynamic Type is not capped. Accepted: « Publier et ajouter à mes livres » and
  « Garder le brouillon et revenir » in `CreateBookPublishFooter`, the longest labels, lose their end at large sizes.

## Not done, not verified

- Built; unit suite green (1179 passed, the integration scenario skipped). Seen on the iPhone 17 simulator in light: the
  cover flow, swiping, the cross-fade, a cover without art, the keyboard hiding the add bar, the empty authors list, the
  search sheet, an add from it, a removal, the scanner's preview, an add from it and the « déjà dans » alert. Every
  book added was removed again.
- Not seen: the collection dialog (no collection's ISBN at hand), a comment actually saved, an authors list with
  portraits, dark mode, iOS 18, the iPhone Duo.
- The end-to-end scenario was not run. Its step 22 counts `e2e.listItemRow`, which now marks the covers, of which a
  lazy strip only draws those near the screen.
- The order of a list is still `ordinal`, a string: an element added lands where the server's ordinal puts it.
