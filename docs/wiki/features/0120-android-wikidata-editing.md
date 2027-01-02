# Editing Wikidata works and authors, on Android

Closed on 2027-01-02, task [#249](https://github.com/oberni-luna/ReCIT/issues/249),
PR [#262](https://github.com/oberni-luna/ReCIT/pull/262) onto `sprint/android-1-7`.
The Android port of what is left of iOS [0070](0070-wikidata-account-and-editing.md): editing, without the linking of a
Wikidata account. It widens the forms Android got in [0077](0077-android-catches-up-with-1-9-0.md).

## What it does

- **A Wikidata work or person** opens « Modifier l'œuvre » or « Modifier l'auteur·ice », like one of inventaire.io's.
  The way in is still « Modifier l'édition », as on iOS.
- **A notice** at the head says that « Enregistrer » publishes on Wikidata, and under whose name: mine when my account
  is linked, inventaire.io's robot otherwise. Until the account has synced, it names the robot.
- **The pickers** list Wikidata entities only, without « Créer ». With no result, a footer points to wikidata.org.
- **Labels**: the form shows the preferred one, the original language's, and those I add. « Ajouter dans une autre
  langue » opens an existing label on its value.
- **Wikidata editions** stay read-only, by choice, as on iOS.

## Technical surface

- `EntityEdit.canEdit` takes `inv:` and `wd:`. `EntityEdit.linksWikidataOnly` drives `WikidataEditNotice` and the
  pickers. `AccountSettings.linksWikidata` comes from the server's `enabledOAuth`.
- The entity is read without `lang`. With it, the server answered one label and the others looked missing, so a save
  could overwrite them unseen.
- On Wikidata, the rank of a work is a qualifier of its series. When the series changes, the rank is sent again after
  the new one; when no series is left, it is dropped.
- **Lost answers.** inventaire.io adds a Wikidata claim without looking at those already there. A request that failed
  without a clear refusal is kept in `EntityEdit.unconfirmed`. The next save first reads the entity again with
  `refresh=true`, leaves out what had landed (`settled`), and sends nothing when that read fails. It counts as a
  change, so leaving the form asks first.

## Tests

`EntityEditTest` (21), `EntityCreationRepositoryEntityTest` (13), `EditionFormRulesTest` (14) and
`AccountSettingsTest` (9), against a mock server where there is a request. Build green, 837 tests at the end of the
task.

## Not done, not verified

- **No edit was ever sent to Wikidata**, nor to inventaire.io. Build and unit tests only in the task; nothing was seen
  on screen after the review fixes.
- Results are filtered on the phone after the search, as on iOS. A page can say that none was found when Wikidata has
  one.
- Leaving the form after a lost answer forgets it, and reopening may read the server's stale copy.
- A normal claim hidden by a « preferred » one is not seen when the entity is read again.
