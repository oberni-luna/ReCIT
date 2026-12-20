---
issue: 193
status: to-close
wiki: [[design-system/figma-library]], [[features/0021-empty-shelf-first-steps]], [[features/0022-empty-lists-tab-explains-a-list]], [[features/0029-full-screen-cover]], [[features/0085-author-photos-full-screen]], [[features/0104-reseau-activity-tab]]
note: Maquettes Figma S7IvC6GvlcUFe5IgbtvQq6, page « Empty screens », section 1321:502
created: 2026-12-20
---

## Context / Decisions

> Implémenter les écrans vides illustrés par une peinture de Vilhelm Hammershøi, d'après les maquettes Figma (S7IvC6GvlcUFe5IgbtvQq6, page « Empty screens », section 1321:502) : Inventaire, Listes, Réseau · Activité, Ami·es, Groupes, Recherche sans bouton, Étagère, Liste, feuille « Ajouter à « … » » sans livre ; clair cadre chêne, sombre cadre noyer ; un tableau par écran avec crédits ; CTA des fiches « Interactions » ; plein écran de l'œuvre (1333:1230 / 1333:1264 / 1333:1312). Doc : docs/wiki/design-system/figma-library.md.

**Référence.** Les maquettes Figma sont la référence visuelle : rangée claire (y 260) et rangée sombre (y 1310). Chaque écran a sa fiche « Interactions » (y 2210), qui dit ce que fait chaque bouton. Le plein écran est en 1333:1230 (clair), 1333:1264 (sombre) et 1333:1312 (zoomé). `docs/wiki/design-system/figma-library.md` liste les ids, les tableaux et leurs sources.

**Périmètre.** iOS seulement. Le port Android fera une autre tâche.

**Un tableau par écran.**

| Écran | Tableau |
|---|---|
| Inventaire | Intérieur, Strandgade, soleil sur le plancher (1901) |
| Listes | Intérieur au chevalet, Bredgade 25 (1912) |
| Réseau · Activité | Soleil dans le salon III (1903) |
| Réseau · Ami·es | Ida lisant une lettre (1899) |
| Réseau · Groupes | Les quatre pièces (1914) |
| Recherche | Les Hautes Fenêtres (1913) |
| Étagère vide | Poussière dansant dans les rayons du soleil (1900) |
| Liste vide | Intérieur, femme lisant (1900) |
| Feuille « Ajouter à « … » » sans livre | Repos (1905) |

Les crédits sous le cadre donnent le titre en italique avec l'année, puis « Vilhelm Hammershøi (1864–1916) ». Les titres des tableaux sont traduits en anglais.

**Images.**
- Les 9 tableaux viennent de Wikimedia Commons. Ils sont en JPEG, qualité 85, à 2400 px sur le grand côté, pour que le zoom reste net dans le plein écran. Ils sont dans le domaine public (Hammershøi est mort en 1916). La source de chaque fichier va dans `figma-library.md`.
- Les cadres sont `Dark Walnut Empty Picture Frame-2.png` et `Light Oak Wooden Wall Frame-1.png`, à la racine du repo. Ils ont été générés avec ChatGPT et sont libres de droits. Ils sont découpés en 9-slice (`resizable(capInsets:)`), ce qui donne une image qui change avec l'apparence : chêne en clair, noyer en sombre. Le script `compose.py` du grill (géométrie des cadres, `BORDER_PT 13`, `PAD_PT 7`, `MAT_PT 9`) donne les insets de départ.
- Le passe-partout (`MAT_PT 9`, blanc cassé, ombre intérieure, biseau) est dessiné en SwiftUI, pas dans l'image.
- Les assets vont dans `Assets.xcassets/EmptyStates/`.

**Code.**
- Tout est dans `Features/Components/PaintedEmptyState/` :
  - `EmptyStatePainting` : enum des 9 tableaux (asset, titre localisé, année, musée) ;
  - `FramedPaintingView` : cadre 9-slice, passe-partout, tableau en `.fit` ; toucher le tableau ouvre le plein écran ;
  - `PaintedEmptyStateView` : tableau, crédits, titre, phrase, CTA principal optionnel, CTA secondaire optionnel.
- `EmptyStateView` ne change pas : il reste pour les autres vides (pas de résultat, Présentation vide…).
- `FullScreenCoverView` prend une source `.remote(URL)` / `.asset(String)` et une légende optionnelle : titre en italique, « Vilhelm Hammershøi, année », « musée · domaine public ». La légende disparaît dès que l'image est zoomée et revient à l'échelle 1. L'ouverture zoome depuis le tableau, comme en 0085. Le fond est le matériau Regular, comme pour les autres pleins écrans.

**Quand chaque écran montre son tableau.**
- **Inventaire** : quand je n'ai aucun livre, après la première sync (`syncState == .synced`). Le tableau remplace tout l'écran : pas d'en-tête « Étagères », pas de « Tous les livres • 0 ». Quand j'ai des livres mais aucune étagère, la carte « Ranger » de 0021 (`.sort`) reste. La consigne `.scan` de 0021 disparaît.
- **Listes** : quand je n'ai aucune liste et aucune liste de mon réseau. Remplace `ListsEmptyStateView` (0022).
- **Réseau · Activité** : quand je n'ai ni ami·e ni groupe (`feed == nil`). Remplace `ActivityInvitationSection`.
- **Réseau · Ami·es** : quand je n'ai aucun ami·e. Les invitations reçues restent en haut, le tableau vient dessous. Le lien « Ajouter des ami·es » sous la liste disparaît dans ce cas : le CTA principal fait la même chose.
- **Réseau · Groupes** : quand je ne suis dans aucun groupe. Les invitations et demandes envoyées restent en haut, le tableau vient dessous. Remplace l'`EmptyStateView` actuel.
- **Recherche** : au repos, sans recherche récente (`showsEmptyRecents`). « Chez mes ami·es » n'apparaît plus au repos : les livres des ami·es ne répondent qu'à une recherche saisie (retour, round 2). Pas de bouton. Quand le clavier est sorti, le tableau disparaît : il ne reste que le titre et la phrase, centrés dans la bande au-dessus du clavier. Le tableau revient quand le clavier se ferme.
- **Étagère** (onglet Livres) : quand l'étagère n'a aucun livre. Le bouton épinglé « Ajouter des livres » est masqué tant qu'elle est vide.
- **Liste** (onglet Livres) : quand la liste n'a aucun élément. La barre d'ajout est masquée tant qu'elle est vide.
- **Feuille « Ajouter à « … » »** : quand je n'ai aucun livre. Remplace l'état vide actuel (`shelf.add_books.no_books`).
- **Étagère ou liste d'un·e ami·e** : même tableau, sans bouton. La phrase est à la 3ᵉ personne, par exemple « Marie n'a pas encore rangé de livre ici. ».

**Boutons** (fiches « Interactions »).

| Écran | Principal | Secondaire |
|---|---|---|
| Inventaire | « Scanner un livre » → scanner par lots | « Rechercher un livre » → onglet Recherche, champ actif |
| Listes | « Créer une liste » → feuille « Créer une liste » | — |
| Activité | « Ajouter des ami·es » → pousse « Ajouter des ami·es lecteur·ices » | « Trouver un groupe » → pousse « Trouver un groupe » |
| Ami·es | « Ajouter des ami·es » → même push | « Inviter par e-mail » → feuille « Inviter par e-mail » |
| Groupes | « Trouver un groupe » → push | « Créer un groupe » → feuille « Nouveau groupe », puis le groupe est poussé |
| Étagère | « Ajouter des livres » → feuille « Ajouter à « … » » | — |
| Liste | « Rechercher un livre » → recherche d'ajout à la liste | « Scanner un livre » → scanner de la liste |
| Feuille | « Scanner un livre » → ferme la feuille, ouvre le scanner par lots | « Rechercher un livre » → ferme la feuille, onglet Recherche |

**Textes** (tutoiement, comme le reste de l'app ; les maquettes ont été corrigées).

| Écran | Titre | Phrase |
|---|---|---|
| Inventaire | Première étape : ajouter tes livres | Scanne ceux que tu as en main, ou cherche-les par leur titre. |
| Listes | Pas encore de liste | Tes envies de lecture ont leur place ici : les livres à lire, à acheter, à offrir. |
| Activité | Le palmarès de ton réseau | Quand tes ami·es et tes groupes ajoutent des livres ou créent des listes, le livre du mois, les nouveautés et le palmarès s'affichent ici. |
| Ami·es | Tes ami·es lecteur·ices | Ajoute les personnes avec qui tu échanges des livres : tu verras ce qu'elles possèdent, et pourras leur en emprunter un. |
| Groupes | Tes groupes | Un groupe réunit des lecteur·ices qui mettent leurs livres en commun : un club, une famille, un immeuble. |
| Recherche | Cherche un livre | Un titre, un nom d'auteur·ice, un ISBN. Les livres de tes ami·es s'afficheront ici aussi. |
| Étagère | Cette étagère est vide | Choisis dans ton inventaire les livres qui y sont rangés : ils s'afficheront ici, sur la planche. |
| Liste | Cette liste est vide | Ajoute les livres qu'elle doit réunir, à lire, à offrir ou à conseiller. Chacun pourra porter ton commentaire. |
| Feuille | Tu n'as pas encore de livre | Une étagère se remplit avec les livres de ton inventaire. Scanne ceux que tu as en main, ou cherche-les par leur titre. |

L'anglais suit `docs/conventions/wording.md`.

**Accessibilité.** VoiceOver lit le tableau comme « Peinture : <titre>, Vilhelm Hammershøi, <année> ». C'est un bouton qui ouvre le plein écran. Les crédits ne sont pas lus une seconde fois.

**Remplacé.** La consigne `.scan` de 0021, `ListsEmptyStateView` (0022) et `ActivityInvitationSection` deviennent inutiles et sont supprimés, s'ils n'ont plus d'appelant. Aucun test UI ne dépend de leurs identifiants `e2e.*`.

## Acceptance criteria

- [ ] Compte sans livre, après la sync : l'Inventaire montre « Strandgade » encadré de chêne, « Première étape : ajouter tes livres », « Scanner un livre » et « Rechercher un livre ». Pas d'en-tête d'étagères ni de « Tous les livres ».
- [ ] Même écran en mode sombre : cadre noyer, texte clair, passe-partout identique.
- [ ] « Scanner un livre » sur l'Inventaire vide ouvre le scanner par lots. « Rechercher un livre » bascule sur Recherche avec le champ actif.
- [ ] Livres sans étagère : la carte « Ranger » de 0021 s'affiche, sans tableau.
- [ ] Listes sans aucune liste : « Intérieur au chevalet » et « Pas encore de liste ». « Créer une liste » ouvre la feuille de création.
- [ ] Réseau sans ami·e ni groupe : Activité montre « Soleil dans le salon III ». « Ajouter des ami·es » pousse la recherche de lecteur·ices, « Trouver un groupe » pousse « Trouver un groupe ».
- [ ] Ami·es sans ami·e : « Ida lisant une lettre ». « Inviter par e-mail » ouvre la feuille d'invitation. Avec une invitation reçue, elle s'affiche au-dessus du tableau.
- [ ] Groupes sans groupe : « Les quatre pièces ». « Créer un groupe » ouvre « Nouveau groupe ».
- [ ] Recherche au repos : jamais de « Chez mes ami·es », ni carrousel ni invitation. Avec des récentes, seules les récentes. Sans récentes : « Les Hautes Fenêtres », « Cherche un livre », aucun bouton. Le clavier sort → le tableau disparaît, le titre et la phrase restent visibles au-dessus du clavier. Le clavier se ferme → le tableau revient.
- [ ] Mon étagère vide : « Poussière dansant… », « Ajouter des livres » ouvre la feuille d'ajout, aucun bouton épinglé en bas.
- [ ] Ma liste vide : « Intérieur, femme lisant », sans barre d'ajout. « Rechercher un livre » et « Scanner un livre » ouvrent l'ajout à la liste.
- [ ] Feuille « Ajouter à « … » » sans livre : « Repos » et « Tu n'as pas encore de livre ». « Scanner un livre » ferme la feuille et ouvre le scanner par lots.
- [ ] Étagère ou liste vide d'un·e ami·e : même tableau, phrase à la 3ᵉ personne avec son nom, aucun bouton.
- [ ] Toucher un tableau ouvre le plein écran par un zoom depuis le cadre : tableau sans cadre, légende (titre, « Vilhelm Hammershøi, année », musée · domaine public), croix de fermeture.
- [ ] Plein écran : double-tap ou pinch → la légende disparaît. Retour à l'échelle 1 → elle revient. Swipe vers le bas → fermeture.
- [ ] Les crédits sous chaque cadre donnent le bon titre et la bonne année, en français et en anglais.
- [ ] VoiceOver sur un tableau : « Peinture : <titre>, Vilhelm Hammershøi, <année> », bouton.
- [ ] Texte XXL : titre et phrase passent à la ligne sans être coupés. Le tableau ne déborde pas de l'écran.
- [ ] iOS 18 : les 9 écrans s'affichent et le plein écran s'ouvre.

- [ ] Livres sans étagère : « Étape suivante : … » au-dessus de la carte « Ranger » a le style du titre des écrans peints (`.title50`).
- [ ] Ami·es vide, et « Ajouter des ami·es » pendant une recherche : « Inviter des ami·es » ouvre la feuille de partage avec `link.exlibris.lunabee.ovh/users/<moi>` et le sujet « Rejoins-moi sur Ex-libris ».

## Implementation

Round 1, four bricks, one `wa-implementer`.

- **Assets.** `Assets.xcassets/EmptyStates/`:
  - 9 `painting.*` JPEGs from Wikimedia Commons (sRGB, q85, no metadata, 2400 px max).
  - `painting.frame`: oak for light, walnut for dark, cut for 9-slice at 13 pt (`resizable(capInsets:)` in code).
  - Strandgade comes from `File:Stue i Strandgade med solskin på gulvet.jpg` (SMK), because Wikidata's P18 points at another painting.
  - Sunbeams comes from `File:Hammershøi Dust motes dancing.jpg` (1609×1890, whole canvas).
  - Ida is still the 800×903 file: the HD one (3086×4000) is cropped on the right. Open question.
- **Component.** `Features/Components/PaintedEmptyState/`:
  - `EmptyStatePainting`;
  - `FramedPaintingView`: frame, 9 pt mat, credits;
  - `PaintedEmptyStateView`;
  - `PaintedEmptyStateButton`;
  - `PaintedEmptyStateSection`, for a `List`;
  - `PaintedEmptyStatePage`, for a page;
  - `ReadOnlyEmptyCollection` and `ReadOnlyPaintedEmptyState`, for a friend's étagère or list.
- **Tokens.** `paintingMat`, `paintingMatBevel`, `Shadow.paintingFrame` / `paintingMatInner`.
- **Full screen.** `FullScreenCoverView` takes a `FullScreenCoverSource` (`.remote` / `.asset`) and a `FullScreenCoverCaption`. The caption fades out as soon as `CoverZoom.isZoomed`. `EnlargeablePhotoModifier` gains `enlargeablePicture(_:caption:accessibilityLabel:opening:)`; `enlargeablePhoto` is unchanged for its callers.
- **Screens.**
  - Inventaire (`ShelvesContent`, 0 book after sync): the 0021 card keeps only « Ranger ». `ShelfEmptyStateErrand` and `ShelfEmptyStateAction` are deleted.
  - Listes (`EntityListView`): `ListsEmptyStateView`, `ListsExplanationTag` and `ListsCreateTag` are deleted.
  - Activité (`NetworkActivityView`): `ActivityInvitationSection` is deleted.
  - Ami·es and Groupes: the painting sits under the invitations.
  - Recherche: no button. The painting hides while the keyboard is up, through the new `KeyboardVisibilityModifier`.
  - Étagère (`ShelfBooksPage`): the pinned button is hidden while the étagère is empty.
  - Liste (`ListElementsPage`): the add bar is hidden while the list is empty. On an author list the primary button reads « Ajouter un·e auteur·ice »; « Scanner » shows on work lists only.
  - « Ajouter à « … » » sheet without a book: no `.searchable`. Scan and search close the sheet, then route from `onDismiss` (`ShelfDetailView.afterAddingBooks`).
- **Strings.** 21 keys added (FR tutoiement plus EN), 14 orphans removed.
- **Lint baseline.** `.swiftlint.baseline` shrinks from 4137 to 4114 entries.
- **Tests.** `EmptyStatePaintingTests` (7) and `ReadOnlyEmptyCollectionTests` (4). `ShelfEmptyStateErrandTests` is deleted with its type.
- **Proof.**
  - `** BUILD SUCCEEDED **`, with SwiftLint strict on iPhone 17.
  - `** TEST SUCCEEDED **`: 1499 tests, 0 failures.
  - Views rendered with `ImageRenderer` for bricks 2 and 3. Never launched in the app.
- **Open questions.**
  - Ida: HD cropped or full 800 px.
  - Credit titles are upright: there is no Alegreya Italic. Add the font?
  - The 0021 « Ranger » card still uses vouvoiement.
- **Round 2 (feedback).** « Chez mes ami·es » leaves Recherche at rest.
  - `SearchContent` no longer mounts `SearchFriendsSection`, and `showsEmptyRecents` = phase `.recents` && no recent search.
  - Deleted: `SearchFriendsSection`, `SearchFriendsInvitationTag`, `FriendsCarouselCover`, `FriendsCarouselState` and its 7 tests.
  - `FriendsLatestBooksView` stays: Activité's « Tout voir » still pushes it.
  - Strings −2, `.swiftlint.baseline` 4114 → 4094.
  - The E2E Activité marker `e2e.searchFriends.invite`, dead since round 1, is replaced by `e2e.activity.empty.addFriends`.
  - `** BUILD SUCCEEDED **`, `ReCIT_iOSE2E` `** TEST BUILD SUCCEEDED **`, `** TEST SUCCEEDED **` 1492/0.
- **Round 3 (feedback).** The heading of the 0021 « Ranger » card (`ShelfEmptyStateCaption`) now uses the painted empty states' title style: `.title50`, with `.small` between the lines. Previously it was `.content400Bold` with `.xSmall`. Proof: `** TEST SUCCEEDED **`.
- **Round 4 (feedback).** The caption of the « Ranger » card takes the whole card width, inset `.small` like the tag, instead of the narrower `metrics.booksWidth`, and wraps vertically (`fixedSize(horizontal: false, vertical: true)`). Proof: `** TEST SUCCEEDED **`.
- **Round 5 (feedback).** « Inviter par e-mail » becomes « Inviter des ami·es », a system share of my own profile link (`DeepLink.user`), subject « Rejoins-moi sur Ex-libris ».
  - Where: the Ami·es empty state, and the « Pas encore sur inventaire.io ? » section of « Ajouter des ami·es ».
  - `DeepLinkShareLink` takes an optional `title:`. `PaintedEmptyStateView.secondaryShare(_:title:subject:accessibilityIdentifier:)` draws it as the secondary button.
  - Ids `e2e.friends.empty.share`, `e2e.addFriends.share`.
  - Groups keep the e-mail invitation. The friends e-mail path is kept but no longer reachable.
  - Proof: `** BUILD SUCCEEDED **`, E2E `** TEST BUILD SUCCEEDED **`, `** TEST SUCCEEDED **` 1492/0.
- **Round 6 (feedback).** The « Ranger » card uses tutoiement: « Étape suivante : ranger tes livres », « Tes livres sont là. … ». Proof: `** TEST SUCCEEDED **`.

## Review

### Round validation · 2026-12-20

One `wa-verifier`, cumulative diff `origin/main...HEAD`. LENSES: style ✓ · elegance ✓ · structure ✓ · correctness ✓.

- **Pass 1, 12 findings (all minor), fixed by autofix round 1.**
  - [correctness] The « Ranger » card overflowed at large Dynamic Type. Its band now grows to fit.
  - [correctness] With étagères but no book, the Inventaire lost its carousel. The painting now needs no book and no étagère.
  - [correctness] « peinture » sat in the glossary's Also column. The row is fixed; the note moved to the feature doc.
  - [style] U+202F before « : » in `shelf.empty.sort.heading`.
  - [style] Twelve `.init(...)` calls made vertical.
  - [style] `DeepLinkShareLink.title(_:)` is now a modifier.
  - [style] Stale `isCreatingShelf` doc comment reworded.
  - [elegance] `PaintedEmptyStateView` stores one `Secondary` enum instead of three optionals.
  - [elegance] `ShelfDetailView` holds `enum AfterAddingBooks` instead of a closure.
  - [structure] `TabRouter.openNetwork()` and its test deleted: no caller left.
  - [structure] `ReadOnlyEmptyCollection` moved to `Model/EmptyState/`.
  - [structure] One shared `resolved(in:)` test helper.
- **Pass 2, 3 findings (minor style), fixed by autofix round 2.**
  - Pattern binding `case let .action(action)`.
  - `ShelfEmptyStateView` header comment.
  - Glossary row length.
- **Pass 3: clean.**

Autofix changed code after the user's last test:
- The Inventaire painting rule now also requires no étagère.
- The « Ranger » card grows taller at large text sizes.
- `openNetwork()` removed.
- Refactors with no visible change.

Proof: `** BUILD SUCCEEDED **`, E2E `** TEST BUILD SUCCEEDED **`, `** TEST SUCCEEDED **` 1491/0.

Screenshots: not taken. Capturing the empty states needs a signed-in inventaire.io account, and sign-ins are rate-limited.

## Verification

manual validation — not run by agent

## Feedback

### Round 6 · 2026-12-20

- **Asked:** « Oui, tutoie-la » (the 0021 « Ranger » card).
- **Triage:** adjustment (wording, tutoiement per `wording.md`).
- **Change:** 2 FR strings in `Localizable.xcstrings`, inline (`inline`).
- **Review:** deferred to /wa-validate. **Verify:** round 6: manual validation — not run by agent. **Rule captured:** none (tutoiement already in `wording.md`).

### Round 5 · 2026-12-20

- **Asked:**
  - « Dans le tab réseau / amis, je voudrais remplacer le bouton "inviter par email" par un bouton "Partager Ex-Libris" qui fait un partage iOS avec l'URL de son propre utilisateur. »
  - « Remplace aussi la fonctionnalité dans la recherche d'ami.e.s »
  - « Et au lieu de "Partager ex-libris" mets "Inviter des ami.e.s" comme libellé du bouton »
- **Triage:** adjustment. Criterion added below.
- **Change:** implementer, no `inline` hunk.
- **Review:** deferred to /wa-validate. **Verify:** round 5: manual validation — not run by agent. **Rule captured:** none.

### Round 4 · 2026-12-20

- **Asked:** « Le texte est tronqué : peux-tu réduire un peu la marge à gauche et à droite. Si besoin permet me au texte d'aller sur 2 lignes aussi »
- **Triage:** defect, since a truncated title misses the round 3 criterion.
- **Change:** `ShelfEmptyStateView.swift`, inline (3 lines, `inline`).
- **Review:** deferred to /wa-validate. **Verify:** round 4: manual validation — not run by agent. **Rule captured:** none.

### Round 3 · 2026-12-20

- **Asked:** « quand on n'a pas d'étagère mais des livres, le texte "Étape suivante ..." devrait avoir le même style que le titre des empty screens »
- **Triage:** adjustment. Criterion added below.
- **Change:** `ShelfEmptyStateCaption.swift` gets `.title50` and spacing `.small`, inline (2 lines, `inline`).
- **Review:** deferred to /wa-validate. **Verify:** round 3: manual validation — not run by agent. **Rule captured:** none.

### Round 2 · 2026-12-20

- **Asked:** « Enlève la section "chez les amis" de la recherche quand pas de texte de recherche. On l'affiche qu'à partir du moment où on renseigne une search string »
- **Triage:** adjustment. The Recherche criterion is updated.
- **Change:** the carousel and invitation are removed at rest. While typing, friends' copies still answer in the local section. Implementer, no `inline` hunk.
- **Review:** deferred to /wa-validate. **Verify:** round 2: manual validation — not run by agent. **Rule captured:** none.
