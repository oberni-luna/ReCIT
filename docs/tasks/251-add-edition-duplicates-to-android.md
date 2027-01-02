---
issue: 251
status: to-close
wiki: [[book-and-editions]], [[android]], [[0051-edition-duplicates]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0051, as amended by 0058 (banner and review follow the chosen language, detection does not compare every pair) and by the lighter re-read after a merge.
- Each edition row: title, « éditeur · collection · année », ISBN or « Sans ISBN », and its tag.
- The banner, « Les comparer », the review, « Fusionner » (server first, confirmed by the server's answer), « Ce ne sont pas les mêmes » (optimistic).
- The detector and the comparison are pure Kotlin, ported with their iOS tests.
- New columns on editions: Room migration, data kept.
- A merge cannot be undone: it is sent only from the button, never retried on its own.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Two editions with one ISBN → « Même ISBN »; same publisher and year with an ISBN missing → « Doublon probable »; an open merge task → « Doublon signalé ».
- The banner counts the pairs, can be closed, and comes back when the pairs change.
- The review shows one pair at a time, the edition to keep checked, a Wikidata one always kept, and what differs.
- A refusal says why and changes nothing in the store.
- Unit tests: detector, comparison, merge request and failures against a mock server, migration.

## Implementation

stacked on: wa/48-add-android-transactions @ aa53b97b

- Detector and comparison: `data/duplicates/` (pure). Screens: `ui/book/duplicates/`, `EditionRow`. Room 4 → 5 by AutoMigration, compared by schema, not run on a device.
- Merge: server first, in the application's scope, with the edition shown as checked. OkHttp can send a `PUT` again by itself, so `ApiService.sendOnce` forbids it; a test holds that.
- As on iOS, the editions held are read again once a day, and those the work no longer lists are detached: the first visit after the update reads them all. The open merge tasks have their own date, `works.mergeReportsRefreshedAt`.
- Divergences from iOS: the check mark is at the end of the row; « Suivant » and back are hidden during a merge; a refused « Ce ne sont pas les mêmes » takes the pair off the answered count.
- Not tested: `EditionDuplicatesViewModel`, `BookViewModel`, the Room fold. No merge was ever sent.
- Doubt: copy counts arriving late can move the proposed check when two editions tie, as on iOS.
- « Doublon » has no glossary entry.
- Build: `:app:assembleDebug :app:testDebugUnitTest :e2e:assembleDebug` green, 1061 tests.

## Review

Round `validation`, 2027-01-02. Five findings, all fixed.

- 🟠 [correctness] Back on the Fiche livre of an edition merged away, the page was blank → `BookViewModel` loads again when its edition leaves the store; the server's redirect, or the copy, gives the one kept, and a failure shows the error screen.
- 🟠 [correctness] Publishers and collections were named in French whatever the phone → `ContentLanguage.preferred`. Tested.
- 🟠 [correctness] « Modifier l'édition » left publisher, collection, date and ISBN as they were, and a removed claim was never cleared → `EditionStoreUpdate` writes those that moved, and an answer that carries claims empties the columns it lacks. Tested.
- 🟡 [correctness] A failed or interrupted read of the merge tasks was skipped for a day → they have their own date, set once every batch has answered. Tested.
- 🟡 [correctness] A daily re-read in flight during a merge brought the merged edition back → an edition that left the store since the start is skipped. Tested.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
