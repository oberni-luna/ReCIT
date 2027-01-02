# The end-to-end scenario, on Android

Shipped on 2026-10-30. The iOS scenario ([0012](0012-end-to-end-scenario.md)) ported to `Recit_Android/`: one
command plays the whole app on an emulator, against the real `inventaire.io`, and leaves the same compte-rendu — one
row per step, a screenshot, what the step acted on, **OK / KO / non joué**.

```sh
scripts/e2e-android.sh
```

It asks for the test account's password, finds or starts an emulator, builds and installs the app — debug, or the
R8-minified `e2eRelease` with `E2E_BUILD=release` — and the runner, plays the scenario, and opens `build/e2e-android/<timestamp>/report.html`. The HTML is rendered by the iOS
run's own `scripts/e2e_report.py`: the Android runner writes `report.json` in the same shape.

## The journey

The iOS one, step for step, wherever Android has the screen:

1. launch on wiped data and sign in;
2. **kill the process and start it again — still signed in** (non-critical; a lost session is signed in again so
   the steps behind it are still played);
3. open the scanner and scan the iOS scenario's two books, « Lucioles » (`9782370493002`) and « Penss et les plis du
   monde » (`9782413013518`), then « Terminer » — answering the bilan with « Continuer sans ranger » when it shows;
4. four searches from Recherche: « Dans la forêt », a friend's copy among the local results, opened; then one per
   suggestion under « Chercher sur inventaire.io » — « Auteur·ices contenant » for Victor Hugo (into the author's
   works), the query as typed for Virginia Woolf, « Livres contenant » for « Des souris et des hommes » — each adding
   a book through the book screen's « … » › « Ajouter à l'inventaire »;
5. « Autres éditions » from the first book of the inventory;
6. « Ranger mes livres »: two new étagères, a book **dragged** onto each, « Enregistrer », the cross;
7. a list from the Listes tab's « + », two works put in it from their book screen's « … » › « Liste », its row
   checked for « 2 œuvres »;
8. « Réseau › Activité » (non-critical, [0105](0105-android-reseau-activity-tab.md)): Réseau opened, « Activité »
   checked as the segment selected, then one of its sections waited for by test tag (`e2e.activity.featured` for
   « Le livre du mois », the Nouveautés, the palmarès, the recent lists) or the invitation tag; the step names the
   ones it saw and leaves its screenshot;
9. Ex-libris links ([0092](0092-entity-deep-links.md)–[0097](0097-hidden-link-opening.md)), each opened from the
   shell (`am start -a VIEW -d <url>`) from a tab's root, all non-critical:
   - « Lien ouvert sans nommer l'app »: the book link with no package named, so Android chooses — KO unless the app
     takes it; the detail quotes `pm get-app-links` for `link.exlibris.lunabee.ovh`. Every other link names the
     app's package, so it reaches the app whether or not the emulator verified its App Links;
   - « Lien vers un livre » (`/entity/isbn:9782370493002`, « Lucioles » on Recherche), « Lien vers un·e auteur·ice »
     (`/entity/wd:Q535`, Victor Hugo with his works), « Lien vers un·e ami·e » (`/users/OlivierB`, his profile pushed
     on Réseau), « Lien vers mon profil » (`/users/<the account>`, the Profil, closed by « Fermer »);
   - « Lien par-dessus le Profil »: the book link with the Profil up opens the link dialog; its « Fermer » gives the
     Profil back;
   - « Partager une liste puis ouvrir son lien », « Partager une étagère puis ouvrir son lien »: the run's list, then
     its first étagère, made visible to friends in its own form (« Visible par › Mes ami·es », « Visibilité › Ami·es »:
     a private one has no « Partager »), its « Partager » touched, the link read from the system share sheet's text
     preview, the sheet closed, and the link opened from another tab — the list on Listes, the étagère on Inventaire;
   - « Lien illisible » (`/users/x/inventory`): handed to the browser, which must come in front; the app is then
     brought back (`am start -n`, its task kept);
10. delete all of it — the list by a swipe, each étagère from « Modifier » › « Supprimer l'étagère », **every** book
   of the inventory from its « … » — and sign out from the profile.

Names carry a timestamp (`E2E Romans 1030-130831`), as on iOS. The account defaults to `OlivierB_test4`.

The iOS step for the first-launch cover has no counterpart: Android has no accueil, the empty inventory draws its
first-steps card in the page.

## How to run it

```sh
scripts/e2e-android.sh                          # prompts for the password
E2E_PASSWORD=… scripts/e2e-android.sh           # non-interactive
E2E_AVD=Pixel_8_API_35 scripts/e2e-android.sh   # which AVD to start when none is running (NoGMS_API_35 by default)
E2E_RESET_ACCOUNT=0 scripts/e2e-android.sh      # keep what the account holds (emptied first by default)
E2E_SKIP_BUILD=1 scripts/e2e-android.sh         # reuse the APKs already installed
E2E_SERIAL=emulator-5556 scripts/e2e-android.sh # which device; by default the first emulator, never a phone
E2E_BUILD=release scripts/e2e-android.sh        # the R8-minified e2eRelease build instead of debug
```

**Every run starts on an empty account**, as on iOS: `scripts/e2e_reset_account.py` deletes every book, étagère and
list of `E2E_USERNAME` before the emulator is even looked for, so « E2E … » étagères left by a run that died halfway
no longer have to be swiped past. `E2E_RESET_ACCOUNT=0` skips it. With an `E2E_USERNAME` other than `OlivierB_test4`
the account is left alone unless `E2E_RESET_ACCOUNT=1` asks for it. A `429` on that extra sign-in is not fatal.

**The emulator.** With none running, the script cold-boots `NoGMS_API_35` (`-no-snapshot-load -no-snapshot-save
-no-audio`), an AOSP API 35 image without Google Play services; `E2E_AVD` names another. The app needs no Play
services: ML Kit's barcode model is bundled in the APK, the scenario reads its barcodes through `E2EHooks`, and the
first whole run on the minified build passed on that image (2026-11-17). Booted, the script does not trust
`sys.boot_completed` alone: it then waits until `pm list packages` answers and `sm list-volumes all` shows
`emulated;0 mounted`, for at most `E2E_SERVICES_TIMEOUT` seconds (180 by default), and stops saying which one never
came. On 2026-12-19 a saturated Pixel image had answered `sys.boot_completed` while it had lost both services, and
`adb install` failed with « Failure calling service package: Broken pipe ».

**On the release build.** R8 breaks nothing at compile time: a class it strips or renames under reflection, or a
serializer it drops, only shows when a screen decodes the server's answer. `E2E_BUILD=release` plays the journey on
`e2eRelease`, a build type of `:app` made with `initWith(release)` — R8, resource shrinking and `proguard-rules.pro`
(#123) as shipped — under the `.dev` package the runner targets, signed with the debug key, and with the scanner seam
on. `:e2e` has an `e2eRelease` build type of its own, so `:e2e:assembleE2eRelease` targets that variant; the runner
itself is not minified. The APKs are `app/build/outputs/apk/e2eRelease/app-e2eRelease.apk` and
`e2e/build/outputs/apk/e2eRelease/e2e-e2eRelease.apk`; the report's title ends in « build release ». Its session
store is the debug build's: both are the same package, so a session survives switching from one to the other.

**Working on the scenario itself** does not need the password, nor a sign-in each time — inventaire.io rate-limits
those. Once the app on the emulator is signed in (a first run, or by hand), play it on that session:

```sh
adb shell am instrument -w -r -e e2eKeepSession true \
  -e class studio.lunabee.nouveaurecit.e2e.E2EScenarioTest \
  studio.lunabee.nouveaurecit.e2e/androidx.test.runner.AndroidJUnitRunner
```

The data is not wiped, « Connexion » reports « déjà connecté·e », and « Déconnexion » is skipped. The report is then
at `/sdcard/Android/data/studio.lunabee.nouveaurecit.e2e/files/e2e-report/`, for `adb pull` — or, on an emulator
whose shared storage is unmountable (`sm list-volumes all` says `emulated;0 unmountable`), in the runner's internal
`files/e2e-report/`, read with `adb exec-out run-as studio.lunabee.nouveaurecit.e2e cat files/e2e-report/<file>`, which
`scripts/e2e-android.sh` falls back to.

Two more arguments play part of the journey. `-e e2eOnly <text>` plays only the steps whose title holds it (launching
and signing in are always played), and `-e e2eStamp <MMdd-HHmmss>` reuses a run's timestamp — together they finish
the cleanup of a run that died halfway: `-e e2eOnly "Suppression\ de\ l\'étagère" -e e2eStamp 1030-151056`.

## Technical surface

**Runner** — `Recit_Android/e2e/`, a `com.android.test` module, **self-instrumenting**: it runs in its own process
and drives the app from outside with UI Automator, the way XCUITest drives the iOS app. A test in
`app/src/androidTest` would live in the app's process and die with it, and step 2 kills the app.

- `E2EScenarioTest` — the journey, one `driver.step` per line of the report.
- `E2EDriver` — `step` (a throw is a KO with its reason; `critical` turns the rest into SKIP), `waitFor`,
  `waitForAny`, `waitUntil`, `tap`, `tapUntil`, `type`, `scrollTo`, `longPressDrag`, `launch`,
  `restartKeepingSession`, `openLink`, `bringToFront`, `appLinksState`. Nothing fails the JUnit test, as on iOS. After a KO with the app no longer on screen the
  message says it probably crashed, and the app is started again on its session.
- `E2EReport` — `report.json` and one PNG per step, rewritten after every step.

**Script** — `scripts/e2e-android.sh`. The password reaches the runner as an instrumentation argument, in an
`am instrument` line written to `adb shell`'s standard input: it is on no command line of the Mac, but it is in the
emulator's process list while the run lasts. The APKs go in with `adb install`, which streams them: Gradle's
`installDebug` pushes a copy to `/data/local/tmp` first, and a nearly full emulator refuses a 110 MB debug APK.

**App seams** — `app/…/e2e/E2EHooks.kt` and `E2EBarcodeFeed.kt`, inert unless the activity is started with the
`e2e.barcodes` extra, and whatever it is started with unless `BuildConfig.E2E_SEAMS` — on in `debug` and
`e2eRelease`, off in `release`:

- The emulator's camera films a virtual room. Under the scenario the scanner draws a black feed
  (`e2e.scan.feed`) instead of CameraX, and **a tap on it holds the next barcode in front of the camera** — reported
  over and over, as a barcode in frame is, until the next tap. The runner decides when, after it has read the row:
  a first version moved on by itself once a book was finished with, and on a slow emulator « Dans mon inventaire »
  (three seconds) came and went during the previous step's screenshot.
- The runner launches the app with `am start`, not `startActivity`: an app in the background may not start another
  app's activity. It wipes the data with `pm clear` and grants the camera with `pm grant`, since the scanner asks
  for it on entry even when it reads the seam.

**Test tags** — `MainActivity` sets `testTagsAsResourceId`, so a `testTag` reaches UI Automator as a resource id:
`e2e.inventory.item`, `e2e.searchSuggestion.<work|human|everything>`, `e2e.searchResult.<work|human>` (singular, as
the `types=` sent since December 2026; plural before),
`e2e.authorWork`, `e2e.workEdition`, `e2e.book.otherEditions`, `e2e.sortBook`, `e2e.sortShelf.<name>`,
`e2e.sortNewShelf`, `e2e.scan.feed`, `e2e.book`, `e2e.profile.account`. Everything else is found by the French on screen — the app has no other locale —
or by a `contentDescription` (« Plus », « Retour », « Fermer », « Ajouter », « Profil »). Dialogs, menus and sheets
are windows of their own, where `testTagsAsResourceId` does not reach: those are found by their words.

## What Compose and UI Automator cost

- **A button is found by its label, not by the clickable node holding it.** `By.clickable(true).hasDescendant(…)`
  also matches a sheet that holds the label, and the tap lands in the sheet's middle: « Créer » in « Créer une
  liste » was tapped that way three times without effect. The label's centre is on the button.
- **The selected tab is not clickable.** A `NavigationBarItem` reports `clickable = false` while selected, though a tap
  on it pops the stack to its root. Tabs are tapped by their label, the lowest of the words on screen with that text.
  The tab bar is recognised by « Réseau », the one tab no screen repeats.
- **A back press at the root of a tab leaves the app**, and back presses were behind most of the early runs' « l'app
  n'est plus à l'écran ». Navigation 3 keeps the screen being left in the tree while its exit animates, so « while
  there is a Retour, press back » pressed once too often. A tab's root is reached by tapping the selected tab, which
  pops its stack; back is only pressed to close something that covers the screen — the keyboard, a sheet (« Close
  sheet »), or a menu or dialog, recognised as a window smaller than the screen — and settles for a second after.
- **A swipe from the screen's edge is the system's back.** The list's swipe-to-delete started 20 px from the right
  edge, left the app, and was reported OK: the row was gone because the app was. It starts at four fifths of the
  row now, and `waitGone` fails when the app has left the screen.
- **Text goes in through accessibility, not the keyboard** (`UiObject2.setText`, no tap on the field), so the
  keyboard never hides the next target. Recherche still focuses its field as the tab opens, and Gboard's
  autocorrection then turned « Virginia Woolf » into « Virginia Wolf »: the query is typed again until the field
  holds it, and the suggestion is picked by the query in its description.
- **The étagères carousel only scrolls from its cards**, not from the paper labels under them, and only one card's
  label is exposed, the one snapped in the middle. A slow swipe over two thirds of the screen moves it by exactly one
  card; a short one does nothing, a fast one flings past several.
- **A pushed screen hides the tab bar** in Inventaire, Listes and Réseau (iOS 0088, on Android since 0091), the Profil
  covers it in the same window — the bar is still read beneath it, out of reach — and the link dialog covers it as a
  window of its own. A tab change first leaves them by their own « Retour » or « Fermer », the Profil first; back is
  still only pressed for what back closes.
- **A shell command is not a shell.** `executeShellCommand` splits its line on spaces and reads no quotes: a URL in
  quotes reaches `am` with them. The links go in bare.
- **A menu left open hides everything else.** A `DropdownMenu` is a window of its own and UI Automator then reads
  only it; a step that failed with its « … » open took every later step down. Each tab change first closes what
  covers the tab bar.
- **An ANR is said as such.** When Android shows « Ex-libris isn't responding », the KO says so, and the app is
  force-stopped and started again on its session. When it is « Process system isn't responding » — the emulator
  starved, not the app — the KO says that instead, and the dialog is answered « Wait » (`aerr_wait`), after a failed
  step and before every launch: left up, it hides the app from UI Automator and fails every later step. Both read the
  focused window from `dumpsys window displays`: on API 35 `dumpsys window windows` no longer prints `mCurrentFocus`,
  so until 2026-12-19 no ANR was ever recognised and each read as « l'app n'est plus à l'écran ».
- **The welcome wall of covers never settles**, so UI Automator's default ten seconds of waiting for the screen to
  go idle would precede every lookup there. The runner sets `waitForIdleTimeout` to 500 ms. `uiautomator dump` fails
  on that screen for the same reason.
- **The drag is a real drag**: down, 1.2 s still (`detectDragGesturesAfterLongPress`), a slow move, 1 s over the
  card, up — injected as `MotionEvent`s. The tap-free « Ranger dans … » menu is not used: what is tested is the
  gesture.

## Known limits

- **First whole run on the minified build** (2026-11-17, `build/e2e-android/20261117-113243/`, `NoGMS_API_35`):
  37 OK / 1 KO. Sign-in, restart, the scan (ML Kit's registrars kept by #123's rule), the searches, sorting, the
  list, all nine link steps and the cleanup passed under R8. The KO was « Recherche 2 · Victor Hugo », a
  `StaleObjectException` from UI Automator on a list redrawn under it — the step was already the flakiest, not R8.
  The share sheet's text preview is Android 10+; the App Links step depends on the emulator having fetched
  `assetlinks.json` for the debug key of the Mac that built the APK.

- **First full runs.** On 2026-10-30 the steps were played on the app's session (`e2eKeepSession`): 25 of 27 OK
  in the best full run, and « Suppression de l'étagère » OK on its own (`e2eOnly`) once its carousel swipes were
  fixed — never yet inside a full run. The run through `scripts/e2e-android.sh` with signing in and out
  (`build/e2e-android/20261030-170619/`) ended 21 OK / 7 KO: sign-in, restart, scan, sorting, the list and sign-out
  passed; the four cleanup steps fell while an iOS 27.1 simulator booted beside it and the Mac's load average reached
  464 (the app, then Settings, Calendar and the clock raised ANRs at 17:20); the friend's book, Victor Hugo and
  « Autres éditions » timed out earlier in the same run. The emulator kept going down all afternoon for the same
  reason: run it on a Mac that is not also running simulators.
- **2027-01-02, on the merged `sprint/android-1-7`** (`build/e2e-android/20270102-173020/`): 37 OK / 1 KO in four
  minutes, sign-in and sign-out included. The KO, « Lien par-dessus le Profil », was a defect of the app: the Profil
  opened scrolled to its end ([0125](0125-android-transactions.md)). Fixed, not replayed.
- The scanner is exercised through the seam: the lookup, the already-owned gate, the add and the bilan are tested,
  not CameraX nor ML Kit.
- « Suppression des livres » removes **every** book of the account, as on iOS: the account is a test account.
- The searches depend on inventaire.io's ranking, and « Dans la forêt » on OlivierB's shelves and friendship with the
  test account. inventaire.io ranks Adèle and Georges Victor-Hugo above Victor Hugo: for a person, a result titled
  exactly as typed is tried first, looked for further down the list. His works open « Éditions de … », and the first
  with an edition leads to a book.
- **The emulator can buckle.** A Pixel 8 API 35 AVD with 4 cores ran the app at 158 % CPU during a drag, raised an
  ANR, and its `system_server` died a minute later (`INSTRUMENTATION_ABORTED: System has crashed`). A cold boot
  (`-no-snapshot-load`, now how the script always starts it) brought it back. It went down twice more on 2026-10-30 while iOS simulators ran beside it and
  the Mac's load average stood above 200: run it on a machine that is not also running Xcode.
- Runs that die halfway leave « E2E … » étagères and lists behind; the next run's reset removes them. By hand,
  `E2E_RESET_ONLY_PREFIX='E2E ' scripts/e2e_reset_account.py` removes only those, and keeps the books.
- inventaire.io rate-limits sign-ins: run with `e2eKeepSession` when iterating.
