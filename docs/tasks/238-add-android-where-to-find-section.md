---
issue: 238
status: to-close
wiki: [[lists]], [[android]], [[0090-where-to-find-a-book]], [[0072-android-transaction-request]]
note: Android port of iOS #81. Started from « the Recyclivre and Chez mon libraire links do not exist on Android ». Grilled 2027-01-02.
created: 2027-01-02
---

## Context / Decisions

Port of iOS feature 0090 « Où trouver ce livre ? » to `Recit_Android/`. Reference: `docs/wiki/features/0090-where-to-find-a-book.md` and its code (`ListWhereToFindSection`, `FriendItemRow`, `Bookshop`, `TransactionRequestRule`). Figma: `B3 · Liste · Où trouver ce livre ?` (`992:1760`), `Cell / External Link` (`994:688`). Android only, no iOS change.

Scope, decided in the grill:
- The whole section: my friends' copies, then the two bookshop links.
- The long press on a friend's copy also comes to the Fiche livre's « Dans mon réseau », through one shared row. The « … » menu and the long press of a Ligne livre do not change.

Same as iOS:
- **Where**: lists of works only, mine or a friend's, last section of the « Livres » page, after « Retirer de la liste ». Cross-fades with the selected cover.
- **« Ajouté le … »** moves from the foot of « Retirer de la liste » to right under the title and authors, for lists of works and of authors.
- **Friends' copies**: every copy of the work, any edition, read from Room, no network call. Not mine, owner known, sorted by pseudo then item id.
- **Tap** → Profil d'un ami. **Long press** → one line:
  - I own that same edition → « Ce livre est dans ton inventaire », disabled.
  - Inventorié copy → « X ne prête pas ce livre pour le moment », disabled.
  - else « Emprunter à X » / « Acheter à X » / « Récupérer de X » → `TransactionRequestSheet`.
- **Links**: title + first author, trimmed, never an ISBN, `+` encoded as `%2B`.
  - `https://www.recyclivre.com/search?q=…`
  - `https://www.chez-mon-libraire.fr/listeliv.php?mots_recherche=…`
- **Row of a link**: logo, title, subtitle, outward arrow.

Copy (tutoiement, French only, `strings_lists.xml` and `strings_book.xml`):
- « Où trouver ce livre ? »
- « Trouver sur Recyclivre » / « Pour l’acheter d’occasion »
- « Trouver sur Chez mon libraire » / « Pour le réserver dans une librairie indépendante près de chez toi »

Where it lives:
- `data/book/Bookshop.kt`: the two sites and `searchUrl(title, authorName)`, pure Kotlin.
- `data/transactions/TransactionRequestRule.kt`: pure, copy by copy, as on iOS.
- `ui/lists/ListWhereToFindSection.kt`: the section. `EntityListViewModel` exposes the selected work's copies and first author.
- `CommunityItemRow` (`ui/book/BookSections.kt`) becomes the shared friend row with its long press, moved to `ui/common/`.
- The link row goes in `ui/common/`.

Already there, to reuse:
- `observeItemsOfWorks(workUris)` in `Daos.kt`: no new query for the copies, no Room migration.
- `TransactionRequestWording` for the menu words, `TransactionRequestSheet(itemId, onDismiss)` for the form.
- `LocalUriHandler.openUri` opens the phone's browser, wrapped in `runCatching`: a phone without a browser must not crash.
- Logos: `recyclivre.png` and `chez-mon-libraire.png` from `ReCIT_iOS/Resources/AppAssets.xcassets/images/Bookshop*.imageset/`.

Out of scope: Custom Tabs, other bookshops, links on the Fiche livre, an e2e step.

## Acceptance criteria

- List of works, one of its books selected → « Où trouver ce livre ? » is the last section, with « Trouver sur Recyclivre » then « Trouver sur Chez mon libraire », each with its logo and subtitle.
- Tap « Trouver sur Recyclivre » → the browser opens Recyclivre's search for the title and first author. Same for Chez mon libraire.
- A friend owns any edition of the work → their row stands above the links: picture, pseudo, since when, status. Tap → their profile.
- No friend owns it → only the two links.
- Select another cover → the friends and links are those of the new book.
- Long press on a friend's copy to lend → « Emprunter à X »; tap → the request form for that copy.
- Long press on an Inventorié copy → « X ne prête pas ce livre pour le moment », disabled.
- Long press when I own the same edition → « Ce livre est dans ton inventaire », disabled. I own another edition of the work → the request is still offered.
- Fiche livre › « Dans mon réseau » → same long press, same three cases. Tap still opens the profile.
- A friend's list of works shows the section too. A list of authors does not.
- « Ajouté le … » reads under the title and authors, no longer under « Retirer de la liste ».
- Unit tests:
  - `Bookshop`: title + author, no author, blanks trimmed, accents, `&` and `+` encoded, for both sites.
  - `TransactionRequestRule`: same edition owned → not offered; other edition owned → offered; my id unknown → offered.
  - friends' copies: mine left out, copy without owner left out, sorted by pseudo.

## Implementation

- Links: `data/book/Bookshop.kt` (`searchUrl`, `URLEncoder` then `+` → `%20`; a bare `?` is `%3F`, where iOS leaves it, equivalent). Row `ui/common/ExternalLinkRow.kt`, logo 28 dp in a 48 dp column so titles start where the pseudos do. `ui/lists/BookshopLink.kt` = titles, subtitles, logos. Logos in `drawable-nodpi/`.
- Copies: `data/inventory/WorkCopies.kt` carries its work uri, so the copies of the previous book never show under the next; `EntityListViewModel` follows the selection with `observeItemsOfWorks`. Until Room answers, only the links show. `ListElementRowModel.firstAuthor` added.
- Request: `data/transactions/TransactionRequestRule.kt`; `ui/book/FriendItemRow.kt` replaces `CommunityItemRow` on the Fiche livre and in the list. In `ui/book/`, not `ui/common/` as planned: its menu, `ActionsDropdown`, lives there. Each screen hosts `TransactionRequestSheet` outside its `LazyColumn`.
- `MenuLine.Action.isEnabled`: a disabled line is dimmed and wraps.
- Section: `ui/lists/ListWhereToFindSection.kt`, cross-fade keyed on the work uri. « Ajouté le … » in `ListSelectedTitle`; « Retirer de la liste » absent from read-only lists.
- No Room change.
- Tests: `BookshopTest` (5), `WorkCopiesTest` (5), `TransactionRequestRuleTest` (3), `WhereToFindTest` (3).
- Build: `./gradlew :app:assembleDebug :app:testDebugUnitTest` → BUILD SUCCESSFUL, 819 tests, 0 failures.

## Review

Round `validation`, one verifier over the whole diff, lenses style ✓ elegance ✓ structure ✓ correctness ✓. Three minor findings, all fixed, second pass clean:
- [correctness] `FriendItemRow`: the long press buzzed twice; manual haptic removed, `combinedClickable` has its own.
- [correctness] `ActionsDropdown`: a disabled line was about 2.2:1 in light; now `foregroundSecondary`.
- [structure] « no section for authors » and « never the previous book's copies » had no test; moved to `WhereToFind.of(type, row, copies)`, 3 tests.

## Verification

Driven by the agent on an emulator (Pixel 8, API 35), signed in with two accounts, before the review fixes unless said:
- ✅ section last, both links, each opens its site in Chrome; cover change changes the section; dark mode
- ✅ friend's row above the links, tap opens the profile; a friend's list, read-only, shows the section
- ✅ long press: « Emprunter à », then the form (nothing sent); « ne prête pas »; on the Fiche livre « dans ton inventaire » (also after the fixes) and « ne prête pas »
- ✅ « Ajouté le … » under the title
- Not seen: a list of authors (unit-tested), the sites' result pages (Chrome's first-run terms), « Acheter à » / « Récupérer de »
- One ANR right after a long press, app blocked in the renderer, Mac load 377; three repeats without it. Probably the host, not proven.

## Feedback
