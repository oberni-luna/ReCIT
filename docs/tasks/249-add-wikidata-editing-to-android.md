---
issue: 249
status: todo
wiki: [[book-and-editions]], [[android]], [[0070-wikidata-account-and-editing]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of what is left of iOS 0070 since #114: no account linking. A `wd:` work or person opens « Modifier l'œuvre » / « Modifier l'auteur·ice » like an `inv:` one. A line at the head says the edit is published on Wikidata and under whose name (`enabledOAuth`). Its pickers show Wikidata entities only and offer no « Créer ». Wikidata editions stay read-only.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- A Wikidata work in « Édition de » and a Wikidata author open their form, with the notice.
- Their entity pickers list `wd:` results only, without « Créer »; with none, a footer names wikidata.org.
- An `inv:` entity keeps its pickers and shows no notice. A Wikidata edition has no « Modifier ».
- Unit tests: what can be edited, the picker's filter, a label sent on its `wd:` uri, `enabledOAuth` read.

## Implementation

## Review

## Verification

## Feedback
