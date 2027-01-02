---
issue: 253
status: to-close
wiki: [[network]], [[android]], [[0056-deleting-a-group]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0056. inventaire.io has no deletion: read the group again, remove each member, then leave. Server first, not optimistic, stops at the first refusal and reads the group again. Greyed with its reason when another admin is there.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Sole admin → « … » → « Supprimer le groupe » in red, last; a confirmation counts the members and says it cannot be undone.
- Another admin → greyed, with the reason. Member → no line.
- While it runs: a spinner, and back is off. Success → back to the groups with a snackbar.
- Unit tests: order of the calls, another admin found by the fresh read, a refused removal that stops before leaving.

## Implementation

- `GroupRepository.deleteGroup`: a fresh read, each member removed, then leave; stops at the first refusal and reads the group again. Not optimistic. It runs in the application's scope, so leaving the app's screen does not cut it halfway.
- `ReaderGroup.canDelete`, `GroupTransitionError.OtherAdmins`; the « … » moved to `GroupMenu.kt`, the deletion's state to `GroupDeletion.kt`.
- As on iOS, the rest of the screen stays tappable while it runs.
- Doubt: if the read after a refusal fails too, the screen keeps members already removed.
- Mock server only, never run on inventaire.io.
- Build: `:app:assembleDebug :app:testDebugUnitTest` green, 825 tests.

## Review

- Round `validation`, one verifier, four lenses: one finding, fixed, re-verified clean.
- 🟡 correctness: a member's profile opened over the group while it was being deleted was closed in its place, leaving an endless spinner. `Navigator.remove(destination)` takes out the group itself; at the root of the link dialog the dialog still closes.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
