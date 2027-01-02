---
issue: 249
status: to-close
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

- `EntityEdit.canEdit` takes `inv:` and `wd:`; `EntityEdit.linksWikidataOnly` drives the notice (`WikidataEditNotice.kt`) and the pickers: `wd:` results only, no « Créer », a footer naming wikidata.org.
- `enabledOAuth` read into `AccountSettings.linksWikidata`; until the account has synced, the notice names inventaire.io's bot, as on iOS.
- Wikidata editions stay read-only. The forms open from « Modifier l'édition » only, as on iOS.
- Doubt: results are filtered on the phone after the search, as on iOS, so a page can say none was found when Wikidata has one.
- No edit was ever sent to Wikidata.
- Labels: the entity is read without `lang`, or the server answers one label and the others look missing. The form shows the preferred label, the original language's and those the reader adds, for `inv:` and `wd:` alike; « Ajouter dans une autre langue » opens a label the entity already has on its value.
- Series and rank: on Wikidata the rank is a qualifier of the series. Once a series is taken away the rank is sent again after the new one, or dropped when no series is left.
- Lost answers: inventaire.io adds a Wikidata claim without looking at those there. `EntityEdit.unconfirmed` keeps the request that failed without a 4xx; the next save first reads the entity again with `refresh=true` (the server's copy may be stale), moves what landed out of what is left to send, and sends nothing when that read fails. It counts as a change, so « Enregistrer » stays available and leaving asks.
- Not covered: leaving the form after a lost answer forgets it, and reopening may read the server's stale copy; a normal claim hidden by a « preferred » one is not seen by the re-read.
- Build: `:app:assembleDebug :app:testDebugUnitTest` green, 837 tests.

## Review

Round `validation`, 2027-01-02. Six findings, all fixed; the sixth came from the re-review of the first five. Re-verified clean.

- 🔴 [correctness] The entity was read with `lang=fr`, so existing labels were offered as missing and written over unseen → read without `lang`, a label already there opens filled.
- 🟠 [correctness] Replacing a Wikidata work's series lost its rank, and removing both sent a request the server refuses → the rank follows the series.
- 🟠 [correctness] A claim that landed without an answer was added a second time by the retry → the entity is read again before anything is sent.
- 🟡 [correctness] `wikidataOnly` came from `page.uri` → the canonical `entity.uri`.
- 🟡 [style] `EditionClaims` said Wikidata editions need an account → kept read-only by choice, as on iOS.
- 🟡 [correctness] A change undone after a lost answer could stay on Wikidata → `unconfirmed` counts in `hasChanges`, and `settled` also handles an unanswered label.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
