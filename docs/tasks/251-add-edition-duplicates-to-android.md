---
issue: 251
status: todo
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

## Review

## Verification

## Feedback
