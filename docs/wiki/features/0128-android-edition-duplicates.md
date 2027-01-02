# Duplicate editions, found and merged, on Android

Closed on 2027-01-02, task [#251](https://github.com/oberni-luna/ReCIT/issues/251),
PR [#268](https://github.com/oberni-luna/ReCIT/pull/268) onto `sprint/android-1-7`.
The Android port of iOS [0051](0051-edition-duplicates.md), as amended by [0058](0058-editions-language-filter.md): the
banner and the review follow the language chosen in « Éditions ».

## What it does

- **Each edition's row** shows its title, « éditeur · collection · année », then its ISBN or « Sans ISBN », and a tag:
  - « Même ISBN »;
  - « Doublon probable »: same publisher and year, one of the two without an ISBN;
  - « Doublon signalé »: an open merge task waits on inventaire.io's team.
- **A banner** counts the pairs, with « Les comparer ». Once closed, it comes back when the pairs change.
- **The review** shows one pair at a time, the edition to keep checked, and « Ce qui diffère ». A Wikidata edition is
  always the one kept. « Suivant » leaves the pair for later.
- **« Fusionner »** waits for inventaire.io's answer: the editions are merged, or the pair is handed to its team. A
  refusal says why and changes nothing in the store. A merge cannot be undone from the app.
- **« Ce ne sont pas les mêmes »** is optimistic, and nobody is offered the pair again.

## Technical surface

- `data/duplicates/`: `EditionDuplicateDetector`, `EditionComparison` and `MergeChoice` are pure. The detector only
  compares editions that can be linked, never every pair. Screens in `ui/book/duplicates/`, rows in `EditionRow`.
- **Room 4 → 5** by AutoMigration: columns on `editions` and `works`, nullable or with a default.
- `EditionDuplicatesRepository.merge` goes through `ApiService.sendOnce`, because OkHttp can send a `PUT` again by itself.
  It runs in the application's scope, so that a closed screen does not leave the store behind a merge already made.
- **Editions held are read again once a day** (`EditionsFreshness`), and those the work no longer lists are detached. The
  first visit after the update reads them all. The merge tasks have a date of their own,
  `works.mergeReportsRefreshedAt`, set only once every batch has answered.
- After a merge, `BookViewModel` loads again when its edition has left the store. The page used to stay blank.
- « Modifier l'édition » now updates the publisher, collection, date and ISBN in the store (`EditionStoreUpdate`).

## Tests

`EditionDuplicateDetectorTest` (13), `EditionDuplicatesRepositoryTest` (14, against a mock server), `MergeChoiceTest` (6),
`EditionComparisonTest` (3), `WorkEditionsSyncTest` (5), `EditionListingTest` (4), `AppDatabaseSchemaTest` (4). Build
green, 1061 tests at the end of the task.

## Not done, not verified

- **No merge was ever sent**, nor any « Ce ne sont pas les mêmes ». Build and unit tests only in the task; nothing was
  seen on screen after the review fixes.
- **The migration was compared by schema**, not run on a device.
- `EditionDuplicatesViewModel`, `BookViewModel` and the fold of two editions in Room have no test.
- Copy counts that arrive late can move the proposed check when two editions tie, as on iOS.
- « Doublon » has no entry in the glossary.
