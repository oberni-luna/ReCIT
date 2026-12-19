# The end-to-end scenario, and the compte-rendu it leaves behind

Shipped on 2026-08-29.

## What it does

One command plays the whole app on a simulator, against the real `inventaire.io`, and leaves a
report you can read:

```sh
scripts/e2e.sh
```

It asks for the test account's password, boots the simulator, wipes the app, runs the scenario,
and opens `build/e2e/<timestamp>/report.html` — one row per step, with a screenshot, what the
step acted on in the app's own words (the book that was added, the shelf that was named), and
**OK / KO / non joué**. A KO row carries the reason in plain French.

The journey, in order:

1. sign in as the test account;
2. **quit the app and open it again — still signed in.** The one step that looks at nothing: it
   restarts without the `-uitest-reset` wipe, so what the app remembers about the session is
   what it would remember on a phone, and either the tabs or the first-launch cover has to come
   back. The welcome screen coming back is the KO. It is not critical and it repairs what it
   reports — a session that did not survive is opened again so the twenty-three steps behind it
   are still played (issue 0069);
3. scan two books through the batch scanner — the two barcodes the feature was written from,
   « Lucioles » (`9782370493002`) and « Penss et les plis du monde » (`9782413013518`);
4. search four times from the Recherche tab: « Dans la forêt », a friend's copy listed among the
   local results as it is typed; then one search per suggestion under « Chercher sur
   inventaire.io » — « Auteur·ices contenant » for Victor Hugo, the query as typed for Virginia
   Woolf, « Livres contenant » for « Des souris et des hommes » — adding a copy of each of those
   three to the inventory;
5. open « Ranger mes livres », create two étagères, drag a book onto each, apply;
6. create a list and put two works in it;
7. open Réseau and check it lands on Activité — the step « Réseau › Activité » (not critical), which leaves
   Activité's screenshot in the compte-rendu; see *Réseau › Activité* below;
8. open eight Ex-libris links (0092–0097) through the system, as a link touched in another app — see
   *The links* below;
9. delete all of it — the list, the two étagères, every book;
10. sign out.

Every name the run creates carries a timestamp (`E2E Romans 0829-141207`), so a run that failed
halfway and left an étagère behind cannot block the next one.

## How to run it

```sh
scripts/e2e.sh                              # prompts for the password
E2E_PASSWORD=… scripts/e2e.sh               # non-interactive
E2E_SIMULATOR="iPhone 17 Pro" scripts/e2e.sh
E2E_USERNAME=someone_else scripts/e2e.sh
E2E_RESET_ACCOUNT=0 scripts/e2e.sh          # keep what the account holds
```

Every run first empties the account: `scripts/e2e_reset_account.py` signs into it over the API and
deletes every book, étagère and list, so what a run that died halfway left behind never sits in the
way of the next one. `E2E_RESET_ACCOUNT=0` skips it. It only ever touches `E2E_USERNAME`, and by
default only the test account `OlivierB_test4`: with another `E2E_USERNAME` the script leaves the
account alone unless `E2E_RESET_ACCOUNT=1` asks for it. The reset costs one more sign-in; a `429`
there is not fatal — the run goes on and the scenario cleans up after itself as before.

The account defaults to `OlivierB_test4` (`OlivierB_test2` was deleted on 2026-10-23). **The password is never stored**: it is read into the
environment and handed to the test runner through `TEST_RUNNER_E2E_PASSWORD`, which `xcodebuild`
forwards into the runner process with the prefix stripped — so it appears in no file, and on no
command line.

It can also be run from Xcode: the shared scheme is **ReCIT_iOSE2E**. Started that way it will
fail on step 1 with "identifiants absents", which is the honest answer — set the two
`TEST_RUNNER_…` variables in the scheme's test action to run it from the IDE.

Expect eight to fifteen minutes. Every screen in the scenario is behind at least one round trip,
and a search that has to back out of a work with no edition spends a minute doing it.

## Technical surface

**Test bundle** — `ReCIT_iOS/UITests/`, target `ReCIT_iOSUITests`:

- `E2EScenarioTests` — the scenario itself, one `step` per line of the report.
- `E2EDriver` — the vocabulary it is written in: `step`, `waitFor`, `waitUntil`, `tap`, `type`,
  `drag`, `openTab`, `popBack`, `restartKeepingSession`. **Nothing calls `XCTFail`**: a step that throws is recorded KO
  with its reason and the run carries on, because the deliverable is a compte-rendu of the whole
  journey and not a stop at the first surprise. `step(critical:)` marks the failures that make
  what follows meaningless — no session, no scanner — after which the remaining steps are
  recorded `SKIP` rather than attempted against the wrong screen.
- `E2EReport` — writes `report.json` and the PNGs into the *runner's* `Documents/e2e-report/`,
  rewritten after **every** step so a hang or a crash still leaves a readable partial report. The
  same screenshots are attached to the `.xcresult`.

**Runner** — `scripts/e2e.sh`, `scripts/e2e_report.py`, `scripts/e2e_reset_account.py`. The shell
script boots the simulator, uninstalls the app *and* the runner (a fresh install per run), runs
the scheme, pulls the report folder back out of the simulator with
`xcrun simctl get_app_container`, and renders it. The Python script turns `report.json` into
`report.html` (screenshots embedded as thumbnails, so the page reads on its own when it travels
alone; the full-size PNGs stay beside it for the click-through), `report.md`, and a summary on
stdout. It exits non-zero when anything is KO, so it can gate a pipeline later.

**App seams** — `AppModels/UITest/UITestHooks.swift`, inert unless launched with `-uitest` and
compiled out of Release entirely:

- The simulator has no camera. `CodeScannerView` draws a placard there and hands back whatever
  string it was built with — a constant in the app, which would make a scanning session one book
  repeated. Under the scenario it reads `UITestHooks.currentBarcode`, and
  `BatchScanCameraView` advances the list when a book is *finished with* (added, unknown, or
  already owned) rather than when a barcode is seen — a barcode in frame is read several times a
  second.
- The session survives an uninstall, by design: it lives in the keychain (see `Keychain`). So
  `-uitest-reset` wipes the keychain entry, the cookie jar, the onboarding answers and the
  SwiftData store, and it runs from `ReCIT.init()` **before** `AuthService` is built — building it
  is what restores the cookies.

**Accessibility identifiers** — some forty `e2e.*` identifiers across the shipped screens
(`e2e.login.submit`, `e2e.sortShelf.<name>`, `e2e.book.menu`, …). Identifiers rather than labels
wherever one exists: a label is a translation, and a test that breaks when a word is reworded is a
test nobody keeps. The app is launched with `-AppleLanguages (fr)` all the same, because a handful
of system-drawn controls can only be found by their French title.

## Decisions worth knowing

**It writes to a real account, and cleans up after itself.** There is no fixture server and no
staging inventaire (`Env` points both cases at production — see CLAUDE.md), so the only honest
end-to-end test is one that really signs in and really writes. The cleanup is therefore *part of
the scenario*, reported step by step: a run that leaves books behind says so in its own report
instead of failing silently and poisoning the next run.

**The drag is a real drag.** Filing a book on the sorting surface is a `draggable`/`dropDestination`
pair, and the screen's only tap-free alternative is a VoiceOver custom action, which XCUITest
cannot invoke. So the step presses for 1.2 s, drags slowly, and holds for 1.2 s before releasing —
a plain swipe is read as a scroll and the book never leaves the carousel. It is the flakiest step
in the run by some distance, and it is marked non-critical for that reason: a drag that does not
take is one KO row, not a dead report.

**The report lands inside the simulator.** A UI test runs *in* the simulator and has no writable
path the host can see, so the report is written to the runner's container and pulled out
afterwards. `xcresulttool` would have been the other route; it changes shape between Xcode
versions, and a folder of PNGs beside a JSON does not.

## What Move 3 moved (2026-09-11)

ADR 0002's third move made a search result resolve straight to an edition, which changed two
things under the scenario's feet and added one step.

- **Step 5 opens the scanner from the inventory's toolbar** (`e2e.shelves.scan`) when the accueil
  is not presented, instead of the detour through the debug section. See the third bullet of
  *What iOS 26 cost* for why the detour existed and why its premise is gone.
- **`reachBookScreen` returns on the first look, most of the time.** A search result no longer
  lands on `WorkEditionPicker`; it lands on the book. The list-walking in that helper is now for
  the author screen and for the picker reached from a book — not for search.
- **A work with no edition backs out at once.** It draws `e2e.book.noEdition` instead of spinning
  forever, so the helper abandons that branch immediately rather than spending its full 18 s of
  `patience` on it.
- **A new step, « Autres éditions d'un livre ».** Since search stopped crossing the picker,
  nothing exercised `WorkEditionPicker` at all. The step opens the first book of the inventory,
  enters `e2e.book.otherEditions`, and counts the `e2e.workEdition` rows behind it. Not critical,
  and it reports **non joué** — through the new `E2EDriver.skip(_:because:)` — when the book on
  hand is the only edition of its work: that is inventaire.io's catalogue, not a defect.

Identifiers added for it: `e2e.book.otherEditions` (`BookDetailView`) and `e2e.book.noEdition`
(`BookAbsenceView`).

## What the Réseau graph added (2026-10-13), and took back (2026-10-25)

Issue 0111 gave the scenario a step between closing « Ranger mes livres » and creating the list:
« Réseau · Tout : un groupe ouvert depuis le graphe », which touched a group in the graph of
PRD 0019 and opened it from its sheet. It left with the graph itself
([feature 0048](0048-network-graph-removed.md)), and with it `E2EDriver.Tab.network` and
`E2EDriver.identifiers(startingWith:)`: the scenario no longer visits Réseau. Commit `432a6be` has
the step, should the graph come back.

## Réseau › Activité (2026-12-19)

Réseau came back into the scenario with Activité ([feature 0104](0104-reseau-activity-tab.md)). Between
« Vérification du contenu de la liste » and the links, `E2EScenarioTests+Network.swift` plays one non-critical
step, « Réseau › Activité »: it opens Réseau through `E2EDriver.Tab.network` (back), checks the segment
« Activité » is selected — found by its French title, the system draws the control — and waits up to
`E2EDriver.syncTimeout` for one of `e2e.activity.featured` (« Le livre du mois »), `e2e.activity.latestBook`,
`e2e.activity.podium.selection`, `e2e.activity.list`, or `e2e.searchFriends.invite` for an account with no
friend and no group. The row names what it saw. It stays on Activité, so its screenshot is Activité; the first
link step settles on Inventaire before anything else. No other step depends on Réseau opening on Ami·es.

## What iOS 26 cost

Four of the platform's own behaviours shaped the driver more than the app did, and they are
worth knowing before touching a step that looks over-defensive:

- **The floating tab bar, and the buttons at the foot of a full-screen cover, report
  `isHittable == false`** while sitting plainly on screen and answering a finger. So `tap` gives
  an element 1.5 s to become hittable and then taps the centre of its frame by coordinate.
- **Such a tap is sometimes swallowed** — the accueil's « Plus tard » needs two about half the
  time. Every tap that changes screen therefore goes through `tap(_:until:)`: tap, look, tap
  again, up to three times, and say so if the screen never changed.
- **`Tab(role: .search)` dissolved the tab bar into a search field at the foot of the screen and
  withdrew the navigation bar entirely** — toolbar included. The scan action `MainSearchView`
  declared in its toolbar was therefore unreachable from that tab, which is why the scenario
  opened the scanner from the accueil, with the debug section as a fallback. The search tab is
  recognised by its field *plus* the absence of a navigation bar.

  **That premise is gone, and the detour went with it (2026-09-11).** Issue 0074 deleted the
  search tab; the inventory inherited a toolbar of its own, always drawn, carrying
  `e2e.shelves.scan`. Step 5 now opens the scanner from there when the accueil is not presented —
  the way a user with a non-empty library actually does it. The old fallback had quietly stopped
  working, and nothing noticed until a run needed it: the accueil only appears on an empty
  inventory, so for as long as the account started clean the detour was never walked. The run of
  2026-09-11 found four books left over from an earlier one, took the fallback for the first time
  in a long time, and failed with « "Scanner mes livres" est introuvable » — carrying the other
  22 steps down with it. A path only exercised when something else has already gone wrong is a
  path that rots unobserved.
- **Asking `isHittable` about an element that is off screen fails the whole test** rather than
  answering `false`: "Activation point invalid and no suggested hit points based on element
  frame". The étagères carousel is where this bites — the second card sits three quarters past
  the right edge. `E2EDriver.isReachable(_:)` guards every hittability read, and the shelves are
  deleted in alphabetical order so the one being reached for is always the card on screen.

A fifth is not iOS's fault but is just as easy to trip over: **a cover does not remove the
screen behind it from the accessibility tree**. The étagères toolbar still `exists` while the
scanner runs on top of it, so `E2EDriver.isShowingRoot(of:)` tests for the flow's own markers
first — without that, the scenario walks on from inside the scanner, tapping at a tab bar
nobody can reach.

And one that belongs to the app's own view code: **an identifier put on a field *after* a
modifier that wraps it lands on the wrapper**, and resolves to the label rather than to the box.
Typing into a `StaticText` raises inside XCTest and kills the run, so `E2EDriver.type` refuses
anything that is not a field and `driver.textField(_:)` asks by type.

## What the first runs found

The scenario's first complete run reproduced the crash of issue 0065 — reported from a device on
2026-08-28, never reproduced since, and fixed on 2026-08-29 because this test could finally
produce it on demand. The stack named a culprit nobody had looked at: not `BookDetailView`, which
had been probed and cleared, but `InventoryCell` in the list *behind* it, reading
`InventoryItem.transaction` off a model whose row had just been deleted. The guard is
`PersistentModel.isStillInTheStore`; the issue is gone from `docs/issues/` and lives in git
history.

That is the argument for this test in one paragraph: two days of not being able to reproduce a
crash, against one run of a scenario that deletes its own books.

It then found a second one, on the same screen and with a different stack:
[issue 0067](https://github.com/oberni-luna/ReCIT/issues/8), a *write* to a
`Work` whose row has gone while two network round trips were in flight. That one is left open on
purpose — what removes the row is not established, and a guard that hides it would bury the
question. **So « Suppression des livres de l'inventaire » can still end KO with "elle a planté
pendant cette étape"**, roughly two minutes in. The driver notices the dead app, says so, relaunches
it without the signed-out wipe — the session lives in the keychain, so it comes back where it was —
and the steps after it are attempted for real.

## What iOS 18 changed (2026-10-23)

The first runs on an iOS 18.6 simulator ([0045](0045-running-on-ios-18.md)) met two screens the
scenario had never had to answer, and stood behind them for the rest of the run.

- **The bilan's way out depends on the phone.** Where Apple Intelligence cannot run — every phone
  below iOS 26 — the bilan after a scan says why and offers « Continuer sans ranger » instead of
  « Plus tard ». The button had no identifier, so « Fin de la session de scan » took the
  inventory's root for shown (the cover does not hide it from the accessibility tree) and the
  searches typed under the bilan. It is `e2e.onboarding.continue` now
  (`OnboardingTallyUnavailableActions`), counts as a flow over the tabs, and the step answers
  whichever of the two is there.
- **An empty inventory brings the first-launch cover back.** The deletion of the books empties it
  on purpose, so `E2EDriver.dismissFirstLaunchCover(within:)` answers « Plus tard » after each
  book, and once more before the sign-out.
- **The back button has no identifier.** iOS 26 names it `BackButton`; iOS 18 leaves it bare and
  labels it with the title of the screen below. The scenario asked for `BackButton` in five places,
  so on iOS 18 a search never saw its push and took the Recherche root for shown over the book it
  had opened: the three searches reported KO. `E2EDriver.backButton` answers on both, falling back
  to the bar's first button on its leading half that carries no identifier — not merely the
  first: an active search field's « Annuler » has no identifier either, and a first attempt that
  took it for the back button reported every push before tapping, then cancelled the search.

## The searches, by suggestion (2026-10-24)

The Recherche tab answers a query in two places before anything is sent: « Dans mes livres et chez
mes amis », from the local store, and « Chercher sur inventaire.io », three suggestions — books
whose title holds the query, people whose name does, and the query as typed (PRD 0012). The
scenario used to send every query with the keyboard's « rechercher » key, which is the third
suggestion and only that one. The searches now cover all four ways:

- **Recherche 1** types « Dans la forêt » and expects OlivierB's copy among the local results,
  found by its label (title and owner), then opens it. Nothing is added: the copy is a friend's.
- **Recherches 2 to 4** each tap one suggestion by its identifier,
  `e2e.searchSuggestion.<human|everything|work>`, and then walk to a book and add it as before.
  The suffix is the singular of the `types=` the row sends — `humans` and `works` until the
  request moved to inventaire.io's singular types in December 2026.

## The links (2026-11-17)

Between « Vérification du contenu de la liste » and the deletions, `E2EScenarioTests+Links.swift`
plays eight non-critical steps, each opening a `https://link.exlibris.lunabee.ovh/…` link with
`XCUIDevice.shared.system.open(_:)`: the system hands it to the app only if it has associated the
domain, as from Notes or Messages.

1. « Lien vers un livre » — `/entity/isbn:9782370493002` opens « Lucioles » on Recherche. **The step
   that says whether iOS read the `apple-app-site-association`**: a link that lands in Safari is a
   KO saying so, and every link step after it fails the same way.
2. « Lien vers un·e auteur·ice » — `/entity/wd:Q535`, Victor Hugo, read through `by-uris`.
3. « Lien vers un·e ami·e » — `/users/OlivierB`, his profile on Réseau.
4. « Lien vers mon profil » — the account's own name opens the Profil sheet, nothing pushed.
5. « Lien par-dessus le Profil » — the book link with the Profil open: the link sheet over it,
   « Fermer » gives the Profil back (0097).
6. « Partage de la liste, puis son lien » — the run's list set to « Mes ami·es » (a private list
   offers no « Partager »), « Partager » › « Copier », the link opened, the list on Listes.
7. The same for an étagère (« Visibilité » › « Ami·es »), opened on Inventaire: the first by name, the one
   the carousel centres, since the others' labels are off screen.
8. « Lien illisible, rendu à inventaire.io » — `/users/x/inventory` ends in Safari. Only meaningful
   when step 1 is OK: unassociated, Safari opens the link itself and the server's `302` lands on the
   same page.

The list's and the étagère's ids are on no screen, and OlivierB has no public list, étagère or copy
to point at: their links are taken from « Partager ». The runner cannot read the pasteboard — iOS
would raise its paste prompt over a blocked main thread — so the link is pasted into Recherche's
field through its edit menu (« Coller », a paste the user asked for, no prompt) and read from there.

Groups and `/items/` are not linked: the test account is in no group, and no screen shares a copy.

Four runs on 2026-11-17 (iPhone 17 Pro, iOS 27.0). The last, `build/e2e/20261117-153643/`, ended 31 OK / 6 KO:
seven of the eight link steps OK, the étagère's KO on a label off screen (fixed since, not replayed); the other
KOs are #24's list submenu (three) and Victor Hugo's works, with the drag that lacked the book it would have
added. What the runs taught:

- **iOS 26 closes an active search with a cross**, not « Annuler », **and on iOS 27 selecting Recherche activates its
  field**: left open, the keyboard covered the tab bar and every later step failed on « l'onglet … a été touché 3
  fois ». Every link step now closes an active search first, by any of « Annuler », « Fermer », « Close », « Cancel ».
- **A property read on a missing element ends the whole run**, not the step: `isSelected` on a tab of a hidden tab
  bar (0088), `label` on a title a push just replaced. The link steps ask one predicate query instead.
- **The searches leave a book pushed on Recherche**: the book link's step read that book's title before the link's
  arrived. It now walks Recherche back to its root first and waits for « Lucioles ».
- Copy, paste and reading the field worked: the run read `…/lists/<id>` back from Recherche.

Two fixes outside the links, from the same runs: « Déconnexion » scrolls the Profil to « Se déconnecter », now
below « Un café pour Ex-libris »; and the scan step waits on one query for an enabled « + », since `exists` then
`isEnabled` on a row that cleared in between raised inside XCTest and ended the whole run at step 6.

The run now takes longer than XCTest's default ten-minute allowance, which used to stop it around
its last step: `scripts/e2e.sh` passes `-default-test-execution-time-allowance 1800`.

## Known limits

- The scanner is exercised through the package's simulator placard, so the run proves the lookup,
  the already-owned gate, the add and the tally — but not the camera or the barcode decoding.
- The three searches through a suggestion depend on inventaire.io's own ranking, and the
  friend's book on the test account's network: « Dans la forêt » must stay on OlivierB's shelves. Plenty of works in that database have
  no edition behind them, and their gateway sits on a spinner for ever — so `reachBookScreen`
  backtracks, trying the next work in the list when a branch leads nowhere. It gives up after
  150 s, and that row is then a report about the data, not about the app.
- **inventaire.io rate-limits sign-ins.** Several runs in quick succession (or a run after a
  session of manual API calls) can meet a `429`, which surfaces as a KO on step 2. Wait a few
  minutes rather than retrying at once. Since [0083](0083-rate-limited-sign-in-message.md), that
  step's screenshot reads « Trop de tentatives. Réessayez dans quelques minutes. », not the generic error.
- The whole run is one test. Steps are not independently runnable; the state each one needs is
  built by the ones before it.
