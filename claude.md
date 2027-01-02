# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

**Ex-libris** — iOS app (SwiftUI + SwiftData) that tracks personal books and lets users give, lend, or sell them to friends. Status: pre-1.0, headed for production. App data is sourced from and synced to the third-party [`inventaire.io`](https://inventaire.io) backend (a CouchDB-backed open-data book inventory), so most server entities carry CouchDB-style `_id` / `_rev` string identifiers.

Key features: physical-book inventory, search across editions/works/authors, curated book lists, transactions (give/lend/sell), and a community/friends view.

## Repository layout

```
ReCIT_iOS/                       # Xcode project root (also where you `cd` to build)
├── ReCIT_iOS.xcodeproj          # only project — no workspace
├── ReCIT.swift                  # @main App, builds the shared SwiftData ModelContainer
├── Env.swift                    # API base URL + keychain key per env (currently both → inventaire.io)
├── App/                         # (reserved, currently empty)
├── AppModels/                   # Reference-type "models" injected via env (network + cache layer)
│   ├── Service/                 # APIService + NetworkError (URLSession wrapper, JSON in/out)
│   ├── Entity/                  # EntityModel — author/work get-or-fetch + SwiftData insert
│   ├── List/                    # ListModel + ListDTO — book-list CRUD against /api/lists/*
│   ├── Inventory/, Search/, Transaction/, User/, Common/
│   └── …                        # one *Model.swift + paired *DTO.swift per domain
├── Model/                       # SwiftData @Model types + Codable DTOs + value types
│   ├── UserData/                # EntityList, EntityListItem, InventoryItem, User, UserGroup, …
│   ├── Books/                   # Author, Work, Edition, Entity protocol, WpExtract (Wikipedia)
│   ├── SearchResult/, Transaction/, Utils/
├── Features/                    # One folder per screen/flow (the bulk of the SwiftUI code)
│   ├── MainNavigation/          # RootView, MainTabView — top-level entry + tab host
│   ├── Authentication/          # AuthModel/AuthService/AuthWallView (session cookies in Keychain)
│   ├── EntityBrowser/           # NavigationDestination enum + Author/Work/Edition detail screens
│   ├── Lists/, Inventory/, Transactions/, Search/, Community/, Profile/, Works/
│   └── Components/              # Cross-feature widgets (AsyncButton, CachedAsyncImage, SnackBar…)
├── DesignSystem/                # Tokens (Color/Spacing/CornerRadius/TextStyle), fonts, button + label styles
├── Assets.xcassets, Localizable.xcstrings
└── Tests/, UITests/             # Swift Testing (@Suite/@Test) + XCUITest targets
```

### Where documents live

Everything written about the project lives under `docs/`, nowhere else. Tasks live on GitHub.

```
docs/
├── wiki/                        # project knowledge — whackagent's {wiki}, index in docs/wiki/index.md
│   ├── adr/                     # architecture decisions
│   ├── features/                # what a feature turned out to be, once shipped
│   ├── prd/                     # what a feature is meant to be, before it is built —
│   │                            # deleted once its feature doc exists (see docs/wiki/prd/README.md)
│   ├── design-system/           # the Figma library and its divergences from code
│   ├── integrations/
│   └── grill-me/                # decisions of the Réseau graph grilling (graph removed in 0048)
├── conventions/                 # whackagent's {conventions}: code, wording, glossary rules
└── tasks/                       # whackagent task files, one per task, on its `wa/<n>-…` branch
```

**Work is tracked with [whackagent](https://github.com/bpisano/whackagent)** (`.whackagent/config.md`):
one GitHub issue per task on the [Ex-Libris board](https://github.com/users/oberni-luna/projects/2),
`/wa-board` to see it, `/wa-task` to clarify, `/wa-code` to build, `/wa-close` to land. Open work
used to be Markdown files in `docs/issues/`; they were migrated to issues #7–#16 on 2026-11-04 and
the folder deleted (git keeps them). `docs/conventions/glossary.md` holds one word per thing:
use it in code, strings, tasks and PRs.

`issues/` and `prd/` used to exist at the repository root as well; both root copies were deleted
on 2026-08-29. The `toml-skills:*` and `olive-skills:to-issues` skills write Markdown issues: use
`/wa-draft` and `/wa-task` instead.

## Build, run, test

All `xcodebuild` invocations expect you to run from the repo root (or pass `-project ReCIT_iOS/ReCIT_iOS.xcodeproj`). There is no Fastlane and no Makefile — Xcode/SPM is the whole toolchain.

**SwiftLint runs on every build** (the `SwiftLintBuildToolPlugin` from `SwiftLintPlugins`, on all three targets) and every violation is an error. Config in `ReCIT_iOS/.swiftlint.yml` (plus `Tests/` and `UITests/` overrides); the code that predates it is frozen in `ReCIT_iOS/.swiftlint.baseline`, which only ever shrinks (issue #17). Never add `swiftlint:disable`. Command-line builds need `-skipPackagePluginValidation`; in Xcode, click **Trust & Enable** once.

```sh
# List schemes / targets / configs
xcodebuild -project ReCIT_iOS/ReCIT_iOS.xcodeproj -list

# Build the app for the simulator
xcodebuild -project ReCIT_iOS/ReCIT_iOS.xcodeproj \
  -scheme ReCIT_iOS \
  -destination 'platform=iOS Simulator,name=iPhone 17' \
  -skipPackagePluginValidation \
  build

# Run the full test target (ReCIT_iOSTests — Swift Testing)
xcodebuild -project ReCIT_iOS/ReCIT_iOS.xcodeproj \
  -scheme ReCIT_iOSTests \
  -destination 'platform=iOS Simulator,name=iPhone 17' \
  -skipPackagePluginValidation \
  test

# Run a single test (Swift Testing identifier = TypeName/methodName)
xcodebuild test \
  -project ReCIT_iOS/ReCIT_iOS.xcodeproj \
  -scheme ReCIT_iOSTests \
  -destination 'platform=iOS Simulator,name=iPhone 17' \
  -skipPackagePluginValidation \
  -only-testing:ReCIT_iOSTests/InventoryIntegrationTests/inventoryScenario
```

### The end-to-end scenario

One command plays the whole app on a simulator, against the real `inventaire.io`, and opens a
compte-rendu — one row per step, with a screenshot, what it acted on, and OK / KO / non joué:

```sh
scripts/e2e.sh
```

It asks for the test account's password (`OlivierB_test4` by default; `E2E_PASSWORD` and
`E2E_USERNAME` override, `E2E_SIMULATOR` picks the device, `E2E_RESET_ACCOUNT=1` empties the
account first). The report lands in `build/e2e/<timestamp>/report.html`. **inventaire.io
rate-limits sign-ins**, so several runs in quick succession will meet a `429` and report a KO on
the connexion step — wait a few minutes rather than retrying at once. The scheme is `ReCIT_iOSE2E`; the scenario itself is
`UITests/E2EScenarioTests.swift`, and it signs in, **restarts the app and checks it is still
signed in**, scans, searches, sorts, lists, opens eight Ex-libris links, **deletes everything it created**, and signs out. Its first complete run reproduced — and so got fixed —
a crash that had been unreproducible for two days (issue 0065, now in git history), and turned up
a second one still open
([issue 0067](https://github.com/oberni-luna/ReCIT/issues/8)), which is
what it is for. Read
[docs/wiki/features/0012-end-to-end-scenario.md](docs/wiki/features/0012-end-to-end-scenario.md) before
touching it — in particular the `e2e.*` accessibility identifiers it depends on, and the two
seams it needs in the app (`AppModels/UITest/UITestHooks.swift`).

Android has the same scenario: `scripts/e2e-android.sh` (account `OlivierB_test4` by default, an emulator,
report in `build/e2e-android/<timestamp>/`, rendered by the same `scripts/e2e_report.py`). It is the
self-instrumenting UI Automator module `Recit_Android/e2e/`; its seams are in
`Recit_Android/app/…/e2e/` and its `e2e.*` test tags in the screens. To iterate on it without
signing in each time, run it with `-e e2eKeepSession true` — read
[docs/wiki/features/0065-android-end-to-end-scenario.md](docs/wiki/features/0065-android-end-to-end-scenario.md) first.

**Heads-up on the test target:** `Tests/ReCIT_iOSTests.swift` is an *integration* suite that logs into the real `inventaire.io` production server with hard-coded credentials (`OlivierB_test`) and mutates that account's data. It is now gated behind `.enabled(if: IntegrationConfig.isEnabled)`, so a normal run skips it — but the credentials are still in the repo. Do not add it to automated pipelines without first stubbing the network or moving them out. Everything else is a pure or `MockURLProtocol`-backed suite and is safe to run anywhere.

## Architecture (the parts that span files)

### App entry & dependency injection

`ReCIT.swift` (the `@main`) does three things:

1. Builds a single `ModelContainer` covering every SwiftData `@Model`: `InventoryItem`, `User`, `Edition`, `EntityList`, `EntityListItem`, `Author`, `Work`, `WpExtract`, `UserTransaction`, `TransactionMessage`, `StoredGroup`. Persistence is on-disk, **not** CloudKit.
2. Creates the long-lived `AuthModel` and attaches it to the scene via `.environmentObject`.
3. Calls `DesignSystem.start()` to register custom fonts (Alegreya, OpenSans) and configure `UINavigationBar` appearance.

`RootView` then instantiates the rest of the shared app models (`UserModel`, `ListModel`, `EntityModel`, `SearchModel`, `InventoryModel`, `TransactionModel`) as `@StateObject` and re-injects them as `EnvironmentObject` into `MainTabView`. Any new shared model belongs in `AppModels/<Domain>/` and must be added in **both** places (`@StateObject` + `.environmentObject`).

Note: every shared model is `@Observable @MainActor`. `AuthModel` was the last Combine `ObservableObject` and was converted in issue 0055 — `@Published`, `@StateObject`, `@EnvironmentObject` and `.environmentObject` now return zero hits across the codebase. Keep it that way.

### Networking

Everything that talks to `inventaire.io` goes through `AppModels/Service/APIService.swift`. It exposes generic `send<T,U>(toEndpoint:method:payload:)` and `fetchData<T>(fromEndpoint:)` over `URLSession.shared`, with errors funnelled through `NetworkError`. `APIService.absoluteImageUrl(_:)` resolves three image-URL shapes (absolute, `/img/...` on inventaire, and Wikimedia `Special:FilePath`).

Every request names the app — `User-Agent: Ex-libris/<version> (iOS)`, which is how inventaire.io measures our traffic. Send through `URLSession.identifiedData(for:)` / `identifiedData(from:)` (`AppModels/Service/URLSession+UserAgent.swift`), never `data(for:)` / `data(from:)`. Two calls to other servers stay unnamed on purpose: the preview of a cover's pasted address and the Gravatar photo.

Authentication is cookie-based: `AuthService` performs `POST /api/auth/login`, captures the `inventaire:session*` cookies from the response, and persists them to the Keychain under `Env.keychainKey` so subsequent `URLSession.shared` requests stay authenticated.

**Read [ADR 0008](docs/wiki/adr/0008-session-login-signup-keychain.md) before touching anything about sessions** — signing in, signing up, the two copies of the session (jar and keychain) and which one answers `isLoggedIn()`, why public traffic goes through `URLSession.cookieless`, and what a `401` is allowed to do. Two releases have already been broken by changing one of those pieces without the others (issues 0068 and 0069). Short version: nothing outside `AuthService` reads or writes cookies or the keychain, every server answer worth a sentence is a case on a pure type in `Model/Authentication/`, and a call made before there is a user goes through `publicAPIService`.

### Server entities ↔ SwiftData

The pattern repeated across `AppModels/*/<Domain>Model.swift` is:

1. Hit an `inventaire.io` endpoint → decode a DTO (`*DTO.swift` in the same folder).
2. Map the DTO to a SwiftData `@Model` via a `convenience init(<dto>:baseUrl:)` defined on the model itself (see `EntityList(listDTO:baseUrl:)`).
3. `modelContext.insert(...)` and `try modelContext.save()`.

Because the server already owns identity, every persisted model exposes `_id: String` (server doc id) and `_rev: String` (CouchDB revision). `_id` is marked `@Attribute(.unique)`. Treat the local store as a cache of server state, not the source of truth.

### Data architecture — reactive UI, background sync, optimistic writes (see `docs/wiki/adr/0001`)

This is the standard for all new data flows. Three invariants:

1. **UI is bound to SwiftData and reactive.** Views render from `@Query` (preferred) or a passed `@Model`; they never read a model method's return value for display. `*Model` methods return `Void`/`throws`.
2. **Server → App is UPSERT-in-place, never delete+reinsert.** Update existing objects by `_id`, insert only the new ones. Object identity must survive a sync or open views go stale. Use `ModelContext.upsert(...)` (`AppModels/Common/RemoteUpsert.swift`); each `@Model` gets `init(dto:)` + `update(from dto:)` (idempotent, non-nil-guarded merge — a sparse payload must not wipe good local data).
3. **App → Server is optimistic, via `OptimisticMutating.optimistic(_:apply:revert:request:reconcile:)`** (`AppModels/Common/OptimisticMutating.swift`): mutate+save locally first (instant UI), run the WS call in a model-owned background `Task`, `reconcile` on success / `revert` on failure. Failures surface through the shared `AppErrorReporter`, observed once in `MainTabView` → SnackBar. Optimistic placeholders use the `optimistic:` id prefix. Only user-initiated writes are optimistic; pure syncs just upsert.

Reference implementations: `TransactionModel` (messages + state changes), `EntityModel` (entity refresh), `ListModel.syncLists` (upsert). Migration of the rest is incremental — see the ADR.

### Navigation

Each tab root (`ShelvesView`, `EntityListView`, `NetworkView`, `ProfileView`) owns its `NavigationStack` and `@State` `NavigationPath`; modal flows (`SortFlowView`, `AuthFlowView`) own theirs; detail screens never add one. `Features/EntityBrowser/NavigationDestination.swift` is the single enum dispatching to detail screens. To add a new destination:

1. Add a case to `NavigationDestination` (and a stable `id` string).
2. Add a `case` to `viewForDestination(_:)` returning the detail view.
3. Push by appending `NavigationDestination.<case>(...)` onto the path.

`path: Binding<NavigationPath>` is threaded through every detail view so deep links can stack further pushes.

### Lists feature note

`EntityList` owns `@Relationship(deleteRule: .cascade) var elements: [EntityListItem]` with `EntityListItem.list: EntityList?` as the inverse. When mutating list contents (`ListModel.addEntitiesToList` / `deleteElementsInList`), the SwiftData side and the server side are kept in lockstep — the server is called first, and SwiftData is only mutated on success.

### Design system

`DesignSystem/Tokens/` defines `Color`, `Spacing`, `CornerRadius`, `TextStyle`. UI code should consume these via the provided modifiers (`.textStyle(.content300)`, `.foregroundStyle(.foregroundDefault)`, `.buttonStyle(.primary())`, `.applyListBackground()`) rather than literal `Color` / `Font` / `padding(8)` values. Fonts are loaded at launch from `DesignSystem/Fonts/` — adding a font means dropping the `.ttf` in that folder *and* adding a case to `TextStyle.CustomFont`.

The design system is mirrored into Figma (variables, text styles, shadow styles, a `Tokens` page). Read [docs/wiki/design-system/figma-library.md](docs/wiki/design-system/figma-library.md) **before** touching that file — it carries the `fileKey`, the node ids, the token tables with their Swift symbols, and the list of code/Figma divergences. Code is the source of truth; divergences get documented there, not silently fixed.

## Swift / SwiftUI conventions

Target: **iOS 18.0+** (since 1.5.0; it was iOS 26.0 before), **Swift 6.2+**, strict concurrency, SwiftUI-only (no UIKit unless asked). Do not add third-party SPM packages without confirming first — current deps are `LBSnackBar`, `Nuke`, `CodeScanner`, `swift-async-algorithms`, `swift-collections`.

Anything from iOS 26 goes behind `#available(iOS 26.0, *)`. Glass and the per-edge list insets already have wrappers that do it — `glassButtonStyle()` and `interactiveGlassCircle()` in `DesignSystem/Extensions/View+glass.swift`, `listRowVerticalInsets(_:)` and `listSectionHorizontalMargins(_:)` in `DesignSystem/List/View+listMargins.swift` — and auto-sort (Foundation Models) reports `.deviceNotEligible` before iOS 26, which hides its entry points. To try the app on an iOS 18 simulator, **build for that simulator**, not for an iOS 26+ one and then install: Xcode only embeds `libswiftCompatibilitySpan.dylib` when the build's destination lacks `Span`, and without it the app dies at launch with `Library not loaded: @rpath/libswiftCompatibilitySpan.dylib`. A generic-device or archive build embeds it.

### Swift

- `@Observable` classes are always `@MainActor`.
- Prefer Swift-native string/collection APIs over Foundation equivalents (`replacing(_:with:)` over `replacingOccurrences`, `URL.documentsDirectory` + `appending(path:)`, etc.).
- Filter user-typed text with `localizedStandardContains()`, never `contains()`.
- No C-style format strings — use `Text(value, format: .number.precision(.fractionLength(2)))`.
- Prefer static member lookup (`.circle`, `.borderedProminent`) over initializing the struct.
- Modern concurrency only — no `DispatchQueue.main.async`, no `Task.sleep(nanoseconds:)` (use `Task.sleep(for:)`).
- Avoid `try!` / `!` outside truly unrecoverable code paths.

### SwiftUI

- `foregroundStyle()` over `foregroundColor()`; `clipShape(.rect(cornerRadius:))` over `cornerRadius()`.
- `Tab` API over `tabItem()`; `NavigationStack` + `navigationDestination(for:)` — never `NavigationView`.
- `@Observable` only — no `ObservableObject` anywhere; none remains.
- Two-arg `onChange(_:_:)` or zero-arg variant; never the deprecated single-arg form.
- `Button` over `onTapGesture()` unless tap location / count is genuinely needed.
- Buttons with an image must also carry text: `Button("Tap me", systemImage: "plus", action: …)`.
- Split sub-views into new `View` structs, not computed properties.
- No `UIScreen.main.bounds`; no `GeometryReader` if `containerRelativeFrame()` / `visualEffect()` will do.
- Wrap enumerated sequences for `ForEach`: `ForEach(Array(x.enumerated()), id: \.element.id)`. `EnumeratedSequence` is a `RandomAccessCollection` only from iOS 26, and the app runs from iOS 18; the targets are in the Swift 5 language mode, so the compiler only warns.
- Hide scroll indicators with `.scrollIndicators(.hidden)`, not the initializer flag.
- `.bold()` instead of `.fontWeight(.bold)`; don't force font sizes — use Dynamic Type.
- Avoid `AnyView`. Avoid hard-coded padding / spacing values unless asked.
- Use `ImageRenderer` (not `UIGraphicsImageRenderer`) for SwiftUI → image.
- No UIKit colors in SwiftUI code.

### SwiftData

This project does **not** use CloudKit, so the standard SwiftData rules apply: `@Attribute(.unique)` is fine, properties don't have to be optional, and relationships don't have to be optional. Keep each `@Model` in its own file under `Model/`.

### Code style

- Always declare the type on `let` / `var` (not on `if let` / `guard let`).
- On `if let` / `guard let`, when the new binding has the same name as the optional, use the shorthand: `guard let myProperty else { ... }`.
- Prefer `.init(...)` over explicit type names when initializing (except array / dictionary / set literals).
- Omit `return` in single-expression functions and computed properties.
- No type annotation on SwiftUI environments (`@Environment(\.dismiss) var dismiss`).
- Multi-parameter function signatures and `.init(...)` calls go vertical, one argument per line, closing paren on its own line.
- No trailing whitespace on blank lines.
- One type per file; new code lives under the matching `Features/<Feature>/` or `Model/<Subdomain>/` folder.

## Things that look weird but are intentional

- **`AppModels/` vs `Model/`** — `Model/` is SwiftData + DTOs + value types (data). `AppModels/` is the reference-type service layer (`*Model.swift` classes that wrap `APIService` + `ModelContext`). The split is consistent across every domain.
- **Both `Env.development` and `Env.production` point at `https://inventaire.io`** — there is no staging server; `Env` exists mainly to switch the Keychain namespace between dev and prod builds.

## Shipped features

- [0001 The shelf carousel, and making a shelf from inside the app](docs/wiki/features/0001-shelf-carousel-and-creation.md) — étagères as a snapping horizontal carousel, a shelf created optimistically from the app, the layout maths lifted into a testable module
- [0002 Cover-strip spines, reliable scrub, shelf margin](docs/wiki/features/0002-spine-strip-scrub-margin.md) — spines from cover art, UIKit scrub, 24pt book margin
- [0003 Tap-to-select shelves, spines for lying books](docs/wiki/features/0003-shelf-tap-selection.md) — tap grows the nearest book, tap again opens it; quarter-turned cover for pile books (supersedes the scrub in 0002)
- [0004 Press-and-hold book selection with a focus overlay](docs/wiki/features/0004-shelf-press-selection.md) — press grows a book ×2, the screen recedes behind a half-strength veil, the book's cell fades in above it, slide picks, release opens (supersedes the tapping in 0003)
- [0005 Paper labels, header add button, edit in the detail screen](docs/wiki/features/0005-shelf-label-and-add.md) — the shelf name becomes a tilted paper tag, "Ajouter" moves to the section header, editing moves to the étagère's navigation bar (supersedes the card-level pencil in 0003)
- [0006 Adding and removing books from étagères](docs/wiki/features/0006-shelf-membership.md) — file a book from its "..." menu, swipe it off the shelf you're looking at
- [0007 Batch scanning books into the inventory](docs/wiki/features/0007-batch-scanner.md) — the camera stays open and books accumulate; supersedes the single-shot scanner
- [0008 Automatic shelving with on-device AI](docs/wiki/features/0008-ai-auto-sort.md) — proposes étagères sized to the collection; its review-and-apply half is superseded by 0009
- [0009 Sorting books into étagères, by hand and with help](docs/wiki/features/0009-manual-shelf-sorting.md) — drag books between étagères and « À ranger », nothing written until you apply; its surface is superseded by 0010
- [0010 Ranger mes livres, in a grid](docs/wiki/features/0010-grid-shelf-sorting.md) — étagères as cards over an anchored panel of books to file, drag both ways, one modal flow
- [0011 Ex-libris — pre-login welcome and native account flow](docs/wiki/features/0011-ex-libris-pre-login-onboarding.md) — the app says what it is for before asking who you are
- [0012 The end-to-end scenario, and the compte-rendu it leaves behind](docs/wiki/features/0012-end-to-end-scenario.md) — `scripts/e2e.sh` plays the whole app on a simulator and reports every step with a screenshot and an OK / KO
- [0013 The welcome screen's wall of covers](docs/wiki/features/0013-welcome-cover-wall.md) — the pre-login screen opens on a drifting wall of the books inventaire.io just published, painted jackets underneath, dark in both appearances
- [0014 Unified search, in the inventory screen](docs/wiki/features/0014-unified-inventory-search.md) — one field for my books, my friends' and inventaire.io; the Recherche tab retires (it came back in 0037)
- [0015 The tips of « Ranger mes livres »](docs/wiki/features/0015-sorting-tips.md) — three TipKit cards, each killed by the gesture it teaches; device pass still owed
- [0016 Creating a list or an étagère from a book](docs/wiki/features/0016-create-a-list-or-shelf-from-a-book.md) — the "…" menu stops going silent when you own nothing yet
- [0017 Supprimer son compte, depuis le bas du Profil](docs/wiki/features/0017-deleting-your-account.md) — `DELETE /api/user` behind a screen that counts what it costs and an alert that acts; the local store is wiped whole, and only after the server says `ok`
- [0017 Signaler un membre ou un échange](docs/wiki/features/0017-report-user-generated-content.md) — a « … » on a profile and on a transaction opens a pre-filled report mail; the blocking half of guideline 1.2 is still owed
- [0018 Se faire un réseau de lecteurs](docs/wiki/features/0018-reader-network.md) — chercher un lecteur, lui demander, répondre à une invitation, retirer un ami ; les quatre états de `/api/relations`
- [0019 Les étagères qu'un ami partage](docs/wiki/features/0019-a-friends-shared-shelves.md) — le carrousel du profil d'un ami, posé sur rien, consultable et pas modifiable ; et la portée de suppression qui manquait à `upsert`
- [0020 Créer un livre qu'inventaire.io n'a pas](docs/wiki/features/0020-creating-a-book-that-inventaire-lacks.md) — un scan sans résultat devient une contribution : titre, auteur, couverture photographiée, et deux écrans qui empêchent le doublon d'auteur et d'œuvre
- [0021 The empty shelf says what the first step is](docs/wiki/features/0021-empty-shelf-first-steps.md) — a sentence above the plank, and one paper tag per way in: scan, search, or sort
- [0022 The empty Lists tab says what a list is for](docs/wiki/features/0022-empty-lists-tab-explains-a-list.md) — a paper tag setting a list beside an étagère, and one that creates the first list
- [0023 A list's type, named in words](docs/wiki/features/0023-list-type-labels.md) — the list form's picker says Œuvre, Auteur·ice, Maison d'édition instead of inventaire.io's raw values
- [0024 A list's row shows what it holds](docs/wiki/features/0024-list-rows-show-their-covers.md) — the Lists tab fans out each list's first covers and counts its elements in words
- [0025 Signing out forgets the user, and keeps the books](docs/wiki/features/0025-sign-out-forgets-the-user.md) — every way a session ends empties users, items, étagères, lists and transactions; editions, works and authors stay
- [0026 The Profil says the app is inventaire.io underneath](docs/wiki/features/0026-profile-says-it-is-inventaire.md) — a dismissable paper tag under the account, linking inventaire.io and its open data
- [0027 How far a first sync has got](docs/wiki/features/0027-first-sync-progress.md) — a determinate bar over items received / announced for my inventory, each friend's cell and their profile; friends show before their books, which sync last, one by one
- [0028 Un onglet Réseau, et les groupes d'inventaire.io](docs/wiki/features/0028-network-tab-and-groups.md) — Amis | Groupes in a tab of their own with a badge; join, answer, leave, invite, run and create groups, every gesture optimistic but creation (groups persisted since 0035)
- [0029 A book's cover, full screen](docs/wiki/features/0029-full-screen-cover.md) — tap the header's cover to see it fitted to the whole screen; double-tap between fit and fill, pinch, drag, swipe down to close
- [0030 Works, authors and editions upserted in place](docs/wiki/features/0030-entities-upserted-in-place.md) — one way into the store for entities, so a sync stops wiping genres and colours; what removed issue 0067's row; writes after a round trip re-read or skip what has gone
- [0031 Ex-libris on Android](docs/wiki/features/0031-android-app.md) — `Recit_Android/`, Room + Compose + Navigation 3: account, inventory and shelves, search, book, lists, friends, profile; scanner, sorting, transactions and groups left out then, ported in 0042, 0046, 0072 and 0125; first run signed in during 0036
- [0032 « Enregistrer », and a question before leaving « Ranger mes livres » unsaved](docs/wiki/features/0032-sorting-save-and-leave.md) — the primary button renamed; the cross asks « Quitter sans enregistrer ? » over unsaved changes until answered « Quitter » once
- [0033 The group the Réseau badge is about](docs/wiki/features/0033-group-pending-dot.md) — a red dot after the name of each group with requests to join waiting on me as its admin
- [0034 À propos d'inventaire.io, la version, et un café pour Ex-libris](docs/wiki/features/0034-profile-about-and-support.md) — a white À propos screen whose étagère carries my three latest books; the version at the foot of the Profil; a dismissable card and a StoreKit 2 donation sheet (3 / 5 / 10 €, half to inventaire.io); the paper tag of 0026 retired; products not yet on App Store Connect
- [0035 The Réseau network as a graph](docs/wiki/features/0035-network-graph.md) — « Tout » draws me, my groups and friends; pinch, touch, answer; DEBUG only; removed in 0048, its groups-in-store kept
- [0036 Authors on every row, one gap under a group's header, a press that locks before it ends](docs/wiki/features/0036-inventory-authors-group-gap-press-lock.md) — snapshot names fill editions first met as entities, with the works' authors as fallback; the group screen's empty actions section dropped and its gaps set to `medium`; selection arms halfway through the hold, same total length
- [0037 A Recherche tab, and what my friends just shelved](docs/wiki/features/0037-search-tab.md) — the search leaves the inventory for a tab with the system's search role; at rest, the recent searches and my friends' ten latest books in « Ranger mes livres »'s cards, gone at the first character; `TabRouter` for the cross-tab asks; e2e not run
- [0038 The Profil leaves the tab bar, behind my avatar](docs/wiki/features/0038-profile-behind-the-avatar.md) — a round button at the top left of Inventaire, Listes and Réseau, the icon in the bar's glass or the account's picture, opens the profile as a sheet; `TabRouter` holds the flag; e2e not run
- [0039 Black behind the tabs' lists, a step above it in the Profil](docs/wiki/features/0039-dark-mode-list-backgrounds.md) — in dark, Listes, Réseau and Recherche on `backgroundGrouped` (black), the Profil sheet on `backgroundGroupedElevated` (`gray/900`); Recherche inset grouped in every phase, « Chez mes amis » edge to edge; the coffee card aligned on the cells; light unchanged, Figma owed (D-R8)
- [0040 Recherche's field always there, a list's detail on black](docs/wiki/features/0040-search-field-pinned-list-detail-on-black.md) — on iOS 27 the search tab sits in the bar and its field is pinned under the title (`.navigationBarDrawer(.always)`), iOS 26 unchanged; `EntityListDetail` on `backgroundGrouped`; real app unseen on iOS 27, list detail unseen
- [0041 Android catches up with iOS](docs/wiki/features/0041-android-catches-up-with-ios.md) — on `Recit_Android/`: authors on every row, À propos and the version (donations came in 0130), the Profil behind the avatar as a full-height overlay, a Recherche tab with « Chez mes amis », black behind the tabs' lists with a third token for the cells; never seen signed in
- [0042 Scanning and sorting books, on Android](docs/wiki/features/0042-android-scan-and-sort.md) — CameraX + ML Kit batch scanner and « Ranger mes livres » by hand in one full-screen flow, the bilan between them; the drag is the app's own; no proposal, no book creation; never run on a device
- [0043 Creating a book inventaire.io lacks, on Android](docs/wiki/features/0043-android-create-a-missing-book.md) — the scanner's unknown row opens « Nouveau livre »: title, author picked or created, cover by the camera app, dry run then `resolve`, filed and counted; drafts by ISBN; never run on a device
- [0044 Ex-libris on Android, reviewed and redressed](docs/wiki/features/0044-android-visual-review.md) — a screen-by-screen review, 46 fixes: books from search open again (`lastrevid` is a `Long`), Wikimedia images load (a named user agent), the cache shows before the network; an app icon, one surface per screen, one book row, one search field, one sheet; the welcome wall of covers; an étagère filled from itself
- [0045 Ex-libris on iOS 18](docs/wiki/features/0045-running-on-ios-18.md) — 1.5.0 runs from iOS 18.0; no Apple Intelligence proposal below iOS 26, glass and per-edge list insets through wrappers, `ForEach` over `Array(x.enumerated())` again; e2e on iOS 18.6 at 22 OK / 5 KO, not yet diagnosed
- [0046 Groups on Android](docs/wiki/features/0046-android-groups.md) — Réseau gets Amis | Groupes: invitations, my groups with the admin tag and the red dot, sent requests; a group's screen by role, members, invite, find, create, settings; held in memory like iOS 0028, synced after the relations; never seen signed in
- [0047 Nouveau livre, l'œuvre d'abord](docs/wiki/features/0047-new-book-work-first.md) — a scan inventaire.io does not know opens on a search for the work: a work found leaves only the edition to describe, none found creates the work with its authors and the edition in one form; covers from the camera, Photos, Files or an address; a notice and a « ? » about bibliographic data; a known work now named in `resolve`, an uploaded cover sent absolute; seen on the simulator up to « Nouvelle œuvre », never published, e2e not run
- [0048 The Réseau graph removed, Amis | Groupes as before](docs/wiki/features/0048-network-graph-removed.md) — « Tout », the graph and its e2e step deleted; the segmented control back as the list's first row, opening on Amis; groups in the store, sync order and avatar fallback kept
- [0049 Modifier une édition, depuis la fiche livre](docs/wiki/features/0049-edit-an-edition.md) — « Données bibliographiques › Modifier » at the foot of the book screen, for every edition but a Wikidata one: cover, title, subtitle, the work (picked through `V2`'s search or created) and authors added to it, read fresh from `by-uris`, one `update-claim` per claim that moved, not optimistic, a retry sends only what has not landed; seen on the simulator, never saved, e2e not run
- [0050 Toutes les données bibliographiques d'une édition, de la fiche livre et du scanner](docs/wiki/features/0050-every-bibliographic-datum.md) — the book screen ends on one tinted « Données bibliographiques » row; « Modifier l'édition » shows and edits every property inventaire.io accepts on an edition (publisher, collection, date, language, format, counts, six contributor roles, 22 catalogue ids, ten links; ISBN read-only, « Différente de » not done), lists its works — added, detached with a swipe, changed in « Modifier l'œuvre », the only place authors are added —, pins « Enregistrer »; the scanner's « Nouvelle édition » is the same form through `resolve`; never saved for real, e2e not run
- [0051 Doublons : l'écran « Éditions » repère les doublons, et les fusionne sur inventaire.io](docs/wiki/features/0051-edition-duplicates.md) — each edition row shows « éditeur · collection · année » and its ISBN or « Sans ISBN »; the screen tags « Même ISBN » / « Doublon probable » / « Doublon signalé » (open merge tasks) and heads the list with a banner; « Les comparer » reviews one pair at a time — the one kept checked (Wikidata always), « Ce qui diffère », « Fusionner » server-first through `PUT /api/entities/merge` (merged or handed to inventaire.io's team), « Ce ne sont pas les mêmes » as an optimistic `wdt:P1889`; no merge ever made for real, never seen on a simulator, e2e not run
- [0052 The cover full screen, editions added and edited, a book row's long press — on Android](docs/wiki/features/0052-android-cover-zoom-edition-editing-context-menu.md) — on `Recit_Android/`: iOS 0029's cover zoom from the entity header; the book's « … » menu on a long press of every `InventoryItemRow`; « Données bibliographiques › Modifier l'édition » with every property, works and « Modifier l'œuvre », saved server-first, a retry sending only the rest; the scanner's « Nouveau livre » work-first with the same form in creation; `_score` read at last; never run on a device, nothing written to inventaire.io
- [0053 Ex-libris sur iPhone Duo](docs/wiki/features/0053-iphone-duo.md) — covers always 2:3 and extra columns past 200/120 pt cards in « Ranger mes livres » and « Chez mes amis »; the shelf carousel capped at 370 pt; `DesignSystem.ReadableWidth` (540 pt) through `readableWidth()` / `readableContentMargins()` on welcome, auth, book, author, editions and every form; forms' titles inline; « Tous les livres » on two columns past 700 pt; phones unchanged; the system rail on the right accepted; seen unfolded on the simulator, auth screens and scanner unseen, e2e not run
- [0054 Forms on the book screen's dark cards, through `background/shade`](docs/wiki/features/0054-forms-on-the-book-screens-dark-cards.md) — in dark, a form's cards sit a step below a `gray/800` ground, a veil of black at 40 % (`.backgroundShade`, Figma's new `background/shade`) instead of grey on black; the book screen reads the same two tokens; light unchanged; « Modifier l'édition » and a swipe on a card unseen, e2e not run
- [0055 Modifier son profil, son compte et ses notifications](docs/wiki/features/0055-profile-editing.md) — « Modifier le profil » (photo, nom vérifié en tapant, bio, position sur une carte arrondie au kilomètre), « Compte et connexion » (adresse, mot de passe, langue, fédivers, anonymat) et « Notifications par e-mail » ; un `PUT /api/user` par attribut, espacés d'une seconde par `RequestPacer` ; jamais vu sur simulateur, e2e not run
- [0056 Supprimer un groupe, quand on en est le seul admin](docs/wiki/features/0056-deleting-a-group.md) — the « … » menu's last entry for the sole admin: inventaire.io has no deletion, so the group is read afresh, each member kicked, then left, and the server drops it; greyed with another admin; server-first, a refusal halfway stops with the kicked members gone; never run against inventaire.io, e2e not run
- [0057 Modifier une œuvre et un·e auteur·ice, chacun avec son « Enregistrer »](docs/wiki/features/0057-edit-works-and-authors.md) — an inventaire.io work of « Édition de » opens the whole of « Modifier l'œuvre » (type, form, original language, date, authors and every role, series and rank, genres and subjects, relations, 20 catalogues, links, « À ne pas confondre avec »), an inventaire.io person « Modifier l'auteur·ice » (names, pseudonyms, languages, dates, movement, influences, 29 catalogues, links); each saved alone, not optimistic, « Quitter sans enregistrer ? » on the way back; `EditionProperty.Catalogue` per entity type, `EntityEdit`; nothing saved for real, e2e not run
- [0058 « Éditions » par langue, et une œuvre de 7 742 éditions qui ne gèle plus](docs/wiki/features/0058-editions-language-filter.md) — the language shown at the right of « Éditions de … », a menu of the languages by number of editions, the phone's by default, « Langue non renseignée » for editions without `wdt:P407`; the banner and « Les comparer » follow it; the book screen stops inserting every edition, the duplicate detection stops comparing every pair, editions held are refetched once a day; seen on the simulator in dark only, e2e not run
- [0059 A spinner after « Œuvres de … » and « Éditions de … » while they are fetched](docs/wiki/features/0059-section-loading-indicator.md) — the author and the « Éditions » screens show the cache, then a small grey `SectionLoadingIndicator` after the section header's label for as long as `load` runs; one spinner at a time on an empty « Éditions »; seen on the simulator in dark only, e2e not run
- [0060 A list as a cover flow, and adding a book from it](docs/wiki/features/0060-list-cover-flow.md) — a list of works or authors opens on its covers in a snapping, turned strip over the selected element, which cross-fades: title, « Mon commentaire » saved optimistically, « Voir la fiche », « Retirer de la liste », the day added; « Ajouter un livre » replaces the tab bar — « Scanner » and « Rechercher », one book at a time; inventaire.io refuses duplicates, so « déjà dans la liste » shows it rather than adding; seen on the simulator in light, collection dialog unseen, e2e not run
- [0061 Moving a book to another list](docs/wiki/features/0061-move-to-another-list.md) — « Déplacer dans une autre liste » replaces « Voir la fiche » under the comment: a menu of the other lists of the type, those already holding the book greyed; add, comment, remove, server-first, a SnackBar either way; seen on the simulator up to the menu, no move made, e2e not run
- [0062 Android catches up with iOS 1.7.0](docs/wiki/features/0062-android-catches-up-with-1-7-0.md) — on `Recit_Android/`: red removal swipes, an ISBN in Recherche opening its edition, « Éditions » by language and filled batch by batch, the section spinner, a list as a cover flow with its comment, « Ajouter un livre » by search and by scan, « Déplacer dans une autre liste »; seen only in a throwaway harness, never signed in, nothing written to inventaire.io
- [0063 Names, titles and descriptions in the phone's language](docs/wiki/features/0063-content-in-the-phones-language.md) — every `lang=fr` becomes `ContentLanguage.preferred`, read from `Locale.preferredLanguages`; `EntityLabel` and the new `EntityDescription` put it first; the store is not migrated, an entity turns on its next fetch; Android followed in 0118; not seen on a simulator, e2e not run
- [0064 A friend's profile: their picture at the head, their étagères, Inventaire | Listes](docs/wiki/features/0064-a-friends-profile-with-tabs.md) — the Contacts card of Messages: a header held under the navigation bar, picture, name and glass tabs, folding as the page scrolls, never half folded; a friend's lists synced as the profile opens, `EntityList.creatorId` keeping them out of mine, opened read-only; never seen running, e2e not run
- [0065 The end-to-end scenario, on Android](docs/wiki/features/0065-android-end-to-end-scenario.md) — `scripts/e2e-android.sh`: the iOS journey played by UI Automator from a self-instrumenting `:e2e` module, the same `report.json` and HTML; the scanner reads its barcodes through `E2EHooks`, the drag is injected; `e2eKeepSession` to iterate without signing in
- [0066 A friend's profile: Inventaire and Listes as pages, changed by a swipe](docs/wiki/features/0066-a-friends-profile-tabs-as-pages.md) — each tab its own inset grouped `List` (`UserProfilePage`), side by side in a `UIPageViewController` (`UserProfilePager`) bound to the tab, as the Contacts card of Messages; each page keeps its scroll, the header folds by the page on screen and the capsule follows the finger; seen in a harness and installed on a phone, e2e not run
- [0067 A friend's profile: a Présentation tab, counts in the tabs, étagères under Inventaire](docs/wiki/features/0067-a-friends-profile-presentation-tab.md) — a third tab holds the bio; « Inventaire • 540 » and « Listes • 4 » replace the count under the name; capsules at 12 pt, no gap; the étagères under Inventaire only; the fold blended over any number of pages; installed on a phone, e2e not run
- [0068 Lists in my network, in the Lists tab](docs/wiki/features/0068-lists-in-my-network.md) — « Mes listes » by name, then « Dans mon réseau », every friend's lists the most recently changed first, read-only, synced at launch in one `by-creators` request per fifty friends; a line above each name with the count, headed by the friend's picture and name; `content200` added; seen only through `ImageRenderer`, e2e not run
- [0069 A book of « Tous les livres » lifts as a card on a long press](docs/wiki/features/0069-inventory-row-long-press-card.md) — the inventory's `LazyVStack` row gave its context menu no margins and no ground, a `List` cell does; `InventoryCell.standsAlone` pads it, lays `backgroundDefault` under it and cuts the preview at 12 pt; built, not seen running, e2e not run
- [0070 Linking a Wikidata account, and editing Wikidata works and authors](docs/wiki/features/0070-wikidata-account-and-editing.md) — « Compte et connexion » ends on « Wikidata »: link through `GET /api/auth/wikidata-oauth` in a `WKWebView` handed the session, `enabledOAuth` says it worked; Wikidata works and people open the whole « Modifier l'œuvre » / « Modifier l'auteur·ice », which inventaire.io sends on to Wikidata under the reader's account or its bot; their pickers name Wikidata entities only; never linked or saved for real, not seen on a simulator, e2e not run; the in-app link removed in #114 (never worked on iOS), editing kept
- [0071 A request names what it asks for](docs/wiki/features/0071-a-request-names-what-it-asks-for.md) — the request sheet loses its « Type » picker, which inventaire.io ignored; title, sentence, button and message hint follow the copy's status (« Emprunter / Acheter / Récupérer »), and so do the menus that open it; not seen on a simulator, e2e not run
- [0072 Asking a friend for a book, on Android](docs/wiki/features/0072-android-transaction-request.md) — « Emprunter à / Acheter à / Récupérer de X » on a friend's copy, in the book's « … » and a row's long press; a full-height form with one sentence for the type and a required message; `POST /api/transactions/request` with `{ item, message }`; the rest of the transactions ported in 0125; never sent for real, not seen running
- [0073 A list's description, under a Présentation tab](docs/wiki/features/0073-a-lists-presentation-tab.md) — « Livres • 8 » | « Présentation » pinned under a list's navigation bar, changed by a touch; the description whole, then type, « Visible par », created and updated; the add bar only on Livres; friends' lists alike; not seen on a simulator, e2e not run
- [0074 Who may see a list, chosen in its form](docs/wiki/features/0074-a-lists-visibility-in-its-form.md) — « Visible par » in the list form on iOS and Android, in its three modes: Moi seul·e, Mes amis, Mes groupes, Mes amis et mes groupes, Tout le monde, read and written by `ListVisibility`; `group:<id>` keys not offered; not seen running, e2e not run
- [0075 Tabs picked up as a lens, and a list's pages turned by a swipe](docs/wiki/features/0075-lens-tabs-and-a-lists-pager.md) — the capsule of a reader's profile and of a list lifts, magnifies, follows the finger, rubber-bands past the ends and bounces as it settles (`LensTabPicker`, `LensTabTrack`, public API only); `UserProfilePager` becomes the generic `TabPager`, and a list's Livres | Présentation sit in it, the covers keeping their swipe; seen in a harness only, my lists unseen, e2e not run
- [0076 French labels written inclusively](docs/wiki/features/0076-inclusive-french-labels.md) — no masculine generic left in the French UI on iOS and Android: épicène phrasing first (« Ouvert à tout le monde »), else point médian with one point in the plural (« Ami·es », « lecteur·ices », « Nom d'utilisateur·ice »); the glossary's `Ami` becomes `Ami·e`; seen on an iPhone, e2e not run
- [0077 Android catches up with iOS 1.9.0](docs/wiki/features/0077-android-catches-up-with-1-9-0.md) — on `Recit_Android/`: a friend's profile with a folding header and Inventaire | Listes | Présentation as swiped pages, lists stamped by creator and pruned per creator (Room 1 → 2 by AutoMigration), a friend's list read-only, « Dans mon réseau » in the Lists tab, a list's Livres | Présentation pager, full « Modifier l'œuvre » and « Modifier l'auteur·ice », dark form cards; no lens, Wikidata came in 0120; never seen running, e2e 12 OK / 16 KO on an overloaded Mac
- [0078 A book row names three authors at most](docs/wiki/features/0078-book-row-names-three-authors.md) — past three names, `InventoryCell` shows the first three then « et N autres » / « and N others » through `AuthorNamesSummary`; no `lineLimit`; on Android too since #155 (see 0062); installed on an iPhone, e2e not run
- [0079 The lists a book is in, on the Fiche livre](docs/wiki/features/0079-the-lists-a-book-is-in.md) — « Dans les listes » on the book screen: my lists and my friends' lists of works holding it, mixed by last update, absent when none; a tap opens the Liste springing from its first book to this one, a tinted halo fading in 1.2 s, one haptic; Reduce Motion opens on it; `NavigationDestination.entityList` gains `focusURI`; installed on an iPhone, e2e not run
- [0080 A private note on my copy of a book](docs/wiki/features/0080-a-private-note-on-my-copy.md) — « Ce que je garde pour moi » in « Dans mon inventaire » writes the item's private `notes`, saved like the Commentaire and optimistic; writes of one field on one book leave one after the other; English Commentaire reads « What I think »; installed on an iPhone, e2e not run
- [0081 A friend's photo and a group's photo, full screen](docs/wiki/features/0081-a-friends-and-a-groups-photo-full-screen.md) — the header's photo opens the Plein écran: sliding up on a friend's profile (a zoom source over `TabPager` hides the photo), zooming on a group's; swipe down closes; the folded friend's photo does not open; seen on the simulator, e2e not run
- [0082 A group's photo, set from its settings](docs/wiki/features/0082-a-groups-photo-from-its-settings.md) — Réglages du groupe sets, replaces or removes the photo through the edition cover's source menu, now `ImageSourceMenu`; sent on « Enregistrer », upload then `update-settings picture`, server-first; `GroupModel`'s write helpers left internal by the length baseline; nothing saved for real, e2e not run
- [0083 A sign-in refused for too many attempts says to wait](docs/wiki/features/0083-rate-limited-sign-in-message.md) — a `429` on sign-in or sign-up becomes `AuthFailure.rateLimited`, « Trop de tentatives. Réessayez dans quelques minutes. » instead of the generic sentence, under both fields; no view changed; Android in 0091; not seen on a real `429`, e2e not run
- [0084 One prominent « OK » over the keyboard, on the Liste and the Fiche livre](docs/wiki/features/0084-keyboard-ok-button.md) — the shared `KeyboardOKButton`, prominent through `glassProminentButtonStyle()`, on the Liste's comment and on the Fiche livre's Commentaire and Note privée, one « OK » from a toolbar on `BookDetailView`'s `List` (a cell's toolbar never reached the keyboard); no `Spacing.small` padding, which made iOS 26 drop the item; seen on the simulator for the Fiche livre only, iOS 18 unseen, e2e not run
- [0085 An author's photo full screen, over the Regular material](docs/wiki/features/0085-author-photos-full-screen.md) — the Auteur·ice screen's round photo zooms out into the Plein écran, the clip radius capped at half the photo; every Plein écran's black becomes the Regular material, light or dark with the appearance; seen on the simulator in light only, dark, iOS 18 and the zoom unseen, e2e not run
- [0086 A friend's profile: an Échanges tab](docs/wiki/features/0086-a-friends-transactions-tab.md) — « Échanges • N » between Listes and Présentation on a friend's profile, not on mine: « En cours » then « Terminés », read from the store, a tinted dot while one is unread; `TransactionSections` and `TransactionsSection` shared with « Toutes les transactions »; the tab row scrolls only when it overflows (`ViewThatFits`), the capsule then picked by a tap; `isRead` possibly inverted; seen on the simulator with one Échange, e2e not run
- [0087 Nouveau livre from Recherche, with an optional ISBN](docs/wiki/features/0087-book-creation-from-search.md) — the « Sur inventaire.io » absence offers « Ajouter ce livre », opening « Nouveau livre » on the query; the ISBN optional (`resolve` validates it only when given), a wrong check digit disables « Publier »; drafts kept per query in memory; `\.openNewBook` because the baseline pins `SearchContent.swift`; the Scanner unchanged; never published, ISBN field unseen, e2e not run
- [0088 The tab bar leaves with the push, in Réseau and Listes](docs/wiki/features/0088-tab-bar-hidden-on-pushed-screens.md) — every screen pushed in Réseau and Listes hides the tab bar, fading with the push and the pop, set once per stack by `hidesTabBarWhenPushed(on:)` from the path; a friend's list loses its tab bar, Inventaire and Recherche keep theirs; per-destination visibility and UIKit's `hidesBottomBarWhenPushed` tried and dropped; seen on the simulator for a friend's profile and list, iOS 18 unseen, e2e not run
- [0089 An étagère in two tabs, and books added to it in one go](docs/wiki/features/0089-tabbed-shelf-screen.md) — the étagère screen, from my carousel or a friend's, becomes « Livres • N » | « Présentation » in a `TabPager`, « Ajouter des livres » pinned on Livres for mine; the sheet « Ajouter à « … » » lists my books to tick, searched by title or author without losing ticks, filed in one optimistic `add-items`; the old plain list and the « Étagères (v2) » trial section are gone; the Inventaire stack now hides the tab bar on push (amends 0088); pinned button, search and friend's étagère unseen on the simulator, e2e not run
- [0090 Where to find a book, on a Liste](docs/wiki/features/0090-where-to-find-a-book.md) — a Liste of works ends on « Où trouver ce livre ? »: my friends' copies of the work (a touch opens their profile, a long press asks for it, or says « Ce livre est dans votre inventaire ») and Safari links to Recyclivre and Chez mon libraire on a title + author search; « Ajouté le … » under the title; the Fiche livre shares the row, the menu and `TransactionRequestRule`; tested on an iPhone, e2e not run
- [0091 Android catches up with iOS 1.10.0](docs/wiki/features/0091-android-catches-up-with-1-10-0.md) — Android 1.4.0 on `Recit_Android/`: the `429` sentence, a private note on my copy (Room 2 → 3), the tab bar leaving pushed screens, an étagère in Livres | Présentation filled several books at once, « Dans les listes » on the Fiche livre, photos full screen with a blurred ground on Android 12+, a group's photo, Nouveau livre from Recherche with an optional ISBN, « Modifier le profil » (osmdroid map), « Compte et connexion » and « Notifications par e-mail »; the Échanges tab came in 0125, Wikidata in 0120; launched on a Galaxy S22, e2e not run on the final build
- [0092 Links to a book or an author, on link.exlibris.lunabee.ovh](docs/wiki/features/0092-entity-deep-links.md) — `https://link.exlibris.lunabee.ovh/entity/<uri>` opens the Fiche livre or the Auteur·ice on Recherche (iOS universal link, Android App Link), else a `302` to the same page on inventaire.io; one `isbn:`/`wd:`/`inv:` uri only; server in `scripts/deeplinks/`, `assetlinks.json` with the upload and Play signing keys (#145), a Play build still to be seen opening a link; Android never run on an emulator
- [0093 Links to a reader or a group, on link.exlibris.lunabee.ovh](docs/wiki/features/0093-network-deep-links.md) — `/users/<username>` opens the reader's profile, `/groups/<slug>` the group, pushed on Réseau; my own name opens the Profil sheet; usernames and slugs whole-matched on inventaire.io's own rules; `TabRouter` pushes a link on the tab it names; a new AASA path takes up to 6 h through Apple's CDN; Android never run on an emulator
- [0094 Links to a list, or to one of its books, on link.exlibris.lunabee.ovh](docs/wiki/features/0094-list-deep-links.md) — `/lists/<id>` opens the list on Listes, `/lists/<id>/element/<elementId>` springs to that book with 0079's halo; a list the store lacks read through `by-ids`, stored with its creator (none → not stored), read-only and shown nowhere else; one `upsertLists` for sync and link; Android never run on an emulator
- [0095 Links to a copy or an étagère, on link.exlibris.lunabee.ovh](docs/wiki/features/0095-inventory-deep-links.md) — `/items/<id>` opens the Fiche livre on a stored copy, else its edition read through `by-ids` and never stored; `/shelves/<id>` mine or a friend's on Inventaire (fetched, books read first, saved once), a stranger's on inventaire.io; `ShelfModel.swift` pinned at 578 lines by its baseline; Android never run on an emulator
- [0096 « Partager », with an Ex-libris link](docs/wiki/features/0096-share-links.md) — the system share sheet with the object's `link.exlibris.lunabee.ovh` link and its name, from the « … » of the Fiche livre, the Œuvre, a profile and a group, the bar of the Auteur·ice, a list and an étagère, a row under a list's book; a book shares its edition; `DeepLink.url` returns only what parses back; hidden for my private list or étagère; Fiche livre seen on the simulator only, Android never run on an emulator
- [0097 A link opens signed out, and over any sheet](docs/wiki/features/0097-hidden-link-opening.md) — signed out, the link waits in memory (welcome line « Connectez-vous pour ouvrir ce lien. ») and opens once signed in and `myUser` known; under any modal it opens in a sheet over it with « Fermer », presented by `LinkSheetPresenter`, the one UIKit exception; `TabRouter` owned by `RootView`, `AppEnvironment` shared by both; a refused URL on the domain goes to inventaire.io; Android `IncomingLinks`, `LinkDialog`, `CoversTabs()` on every overlay; signed-out flow never run, Android never run on an emulator
- [0098 Lists, friends and groups in Recherche, and « Ajouter une édition » under every answer](docs/wiki/features/0098-lists-friends-and-groups-in-search.md) — Listes, Ami·es and Groupes after the books from three characters, three rows each and « Tout voir » through `localSearchResults(query:kind:)`; my friends only, my groups only, lists by name; « Ajouter une édition » closes inventaire.io's answer, results or none, never on failure (amends 0087); `LocalSearchMatches` holds the cap rule; Android in 0124; e2e not run
- [0099 Link previews: a book's cover, everything else its name](docs/wiki/features/0099-link-previews.md) — link-preview robots on `link.exlibris.lunabee.ovh` get `og:` tags from a Python service (`scripts/deeplinks/preview/`, Compose `exlibris-preview`, `127.0.0.1:8620`): a book's cover on night green, one static Ex-libris image for the rest, the name in `og:title` / `og:description`; people still get the `302`; nginx caches pages 1 h; fixtures anonymized, the repo is public; server only
- [0100 Inviting a friend, or someone into a group, by email](docs/wiki/features/0100-email-invitations.md) — « Pas encore sur inventaire.io ? » closes « Ajouter des ami·es lecteur·ices » and a group's « Inviter des ami·es » from the first character; the « Inviter par e-mail » sheet sends `POST /api/invitations/by-emails`, server-first, addresses checked on the phone (50 max), a SnackBar from `{ users, emails }`, a resync when an address was already an account, `429` named; `EmailInvitationTarget` decides friend or group; installed on an iPhone, e2e not run
- [0101 A link opened without the app lands on a download page](docs/wiki/features/0101-app-download-page.md) — the seven app paths on `link.exlibris.lunabee.ovh` show the object, the App Store and Google Play badges and « Continuer sur inventaire.io → » instead of the `302`; one page for people and robots, `og:` tags unchanged; Smart App Banner; nginx's user-agent `map` gone, the `302` kept as fallback and for other paths; deployed, phone tests owed; server only
- [0102 My groups' lists, in « Dans mon réseau »](docs/wiki/features/0102-group-lists-in-my-network.md) — the lists of my groups' admins and members join my friends' in the Lists tab, one `by-creators` request per fifty readers, me excluded, each counted once; a friend's list still shows the friend, else the `person.2` glyph and the first group by name I share with the maker (inventaire.io sends no `group:` key); read-only; gone with the group once I leave it; Recherche and the Fiche livre unchanged; iOS only, not seen signed in with a group list, e2e not run
- [0103 My groups' lists, in « Dans mon réseau », on Android](docs/wiki/features/0103-android-group-lists-in-my-network.md) — the Android port of 0102: my groups' admins' and members' lists join my friends' in Listes, one `by-creators` request per fifty readers, me excluded, each counted once; a friend's list still shows the friend, else the groups glyph and the first group by name I share with the maker; read-only; gone with the group once I leave it; groups in memory, so stored group lists show once they have synced; no Room change; never run signed in, e2e not run
- [0104 Activité, the home of Réseau](docs/wiki/features/0104-reseau-activity-tab.md) — Réseau opens on « Activité | Ami·es | Groupes », read from the store: « Le livre du mois » (best score over 30 days, the days written under it) over its blurred cover, Nouveautés with only the covers leaning, the palmarès of works or authors as spines on a plank (tap selects, tap again opens, press and slide scrubs), Listes récentes in two columns; palmarès and lists on white cards (`backgroundGroupedCell`, `CornerRadius.listSection`); score `NetworkPopularity` = friends holding + network lists citing; « + » menu ami·e / groupe; tested on an iPhone, e2e step « Réseau › Activité » built, not run
- [0105 Activité, the home of Réseau, on Android](docs/wiki/features/0105-android-reseau-activity-tab.md) — the Android port of 0104 on `Recit_Android/`: Réseau always opens on « Activité | Ami·es | Groupes » (the remembered segment of 0046 dropped); Le livre du mois with the days it counts, Nouveautés with only the covers leaning, the palmarès as painted spines on a plank (tap selects with a haptic, tap again opens, press and slide scrubs), Listes récentes in two columns on white cards with group lists from 0103; `NetworkPopularity` in pure Kotlin, the feed built once per store change; blurred cover behind Réseau from Android 12, none below; validated by the user on Android, e2e step « Réseau › Activité » played once
- [0106 Painted empty screens](docs/wiki/features/0106-painted-empty-screens.md) — every empty screen on iOS shows a framed Vilhelm Hammershøi painting (oak in light, walnut in dark, a SwiftUI mat), its credits, a title, a sentence in tutoiement and its buttons; touching it opens the painting full screen with its caption; Inventaire, Listes, Activité, Ami·es, Groupes, Recherche (no button, gone under the keyboard), Étagère, Liste, « Ajouter à « … » », a friend's étagère or liste named and read-only; « Chez mes ami·es » leaves Recherche's rest state; « Inviter des ami·es » shares my profile link instead of the e-mail invitation; tested by the user on an iPhone, e2e not run
- [0107 Adding a book to my inventory from the book screen](docs/wiki/features/0107-add-to-inventory-from-the-book-screen.md) — when neither I nor any friend has the edition, a primary « Ajouter à l'inventaire » sits under the Fiche livre's summary and authors; not optimistic, the copy and « Dans mon inventaire » appear once inventaire.io has it; one `BookInventoryAddition` shared with the « … » menu; « Ajouté à ton inventaire »; tested by the user on an iPhone, e2e not run
- [0111 A shared book says who sent it](docs/wiki/features/0111-sender-of-a-shared-book.md) — every book link carries `from=<username>`, and `item=<id>` for my copy to lend; the Fiche livre it opens shows « Partagé par » with « Ajouter à mes ami·es », for that opening only; a list's selected book shares the book, no longer the list; `from` proves nothing; tested by the user on an iPhone, e2e not run
- [0113 A book in an App Clip, without installing the app](docs/wiki/features/0113-app-clip.md) — a book link on an iPhone without the app opens the book and its sender, no account needed; « Ajouter aux recommandations » and « Ajouter à mon inventaire » ask for an account only then, the friend request leaves with the first; the session passes to the app at install (ADR 0008); tested on TestFlight, link server not deployed
- [0114 The App Clip's book, once the app is installed](docs/wiki/features/0114-shared-book-after-install.md) — the first launch opens signed in on the App Clip's book after a waiting screen of 10 s at most; the store stays in the app's container (`ModelConfiguration.appStore`), never ship #214 without it; every add asks inventaire.io first, so no second copy; tested on TestFlight, e2e not run
- [0112 A book's QR code](docs/wiki/features/0112-book-qr-code.md) — « Montrer le QR code » under « Partager » opens a sheet with the link of « Partager » as a code, always dark on white; CoreImage, no package; Android in 0122; e2e not run
- [0115 One account screen, on the wall of covers](docs/wiki/features/0115-one-account-screen-on-the-wall.md) — welcome, sign-in and sign-up in one screen over a wall that stays still, « Créer un compte » | « Se connecter » in lens tabs, « Continuer » pinned; the App Clip shows it too, with the book and why an account is needed; a `UITextField` keeps the keyboard still, its focus never changed inside `updateUIView`; tested by the user on an iPhone, e2e not run
- [0116 Where to find a book, on a Liste, on Android](docs/wiki/features/0116-android-where-to-find-a-book.md) — a Liste of works ends on « Où trouver ce livre ? » on `Recit_Android/`: my friends' copies of the work (a tap opens their profile, a long press asks for it or says why not), then Recyclivre and Chez mon libraire in the browser on a title + author search; « Ajouté le … » under the title; the Fiche livre shares the row and its long press (`FriendItemRow`, `TransactionRequestRule`); seen on an emulator, no request sent, e2e not run
- [0117 Adding a book to my inventory from the book screen, on Android](docs/wiki/features/0117-android-add-to-inventory-from-the-book-screen.md) — the Android port of 0107 on `Recit_Android/`: « Ajouter à l'inventaire » under the summary and the authors when neither I nor anyone in the store has the edition; waits for my inventory's first sync, so it never flashes; not optimistic, one add shared with the « … » menu (`BookAdditionRule`); inventaire.io not asked first whether I hold a copy; no copy added for real, not a step of the e2e
- [0118 Ex-libris in English, and content in the phone's language, on Android](docs/wiki/features/0118-android-in-english.md) — `values-en/` for every text, French still the default, both offered per app from Android 13; names, descriptions, summaries and search asked in the phone's first language (`ContentLanguage`, `EntityDescription`, port of 0063), the store not migrated; no `android:defaultLocale`, which turned a French app to English on Android 15; `TranslationsTest` fails on a missing translation; played in the e2e of 2027-01-02
- [0119 A personal invite link, on Android](docs/wiki/features/0119-android-personal-invite-link.md) — the Android port of 0108: « Inviter un·e ami·e » shares `/invite/<me>`; the link, or `exlibris://invite/<u>`, opens the profile then the Feuille d'invitation, decided once the relations have synced in this launch, so late on a cold start; no Play Install Referrer, no email invitation; no friend request sent, not a step of the e2e
- [0120 Editing Wikidata works and authors, on Android](docs/wiki/features/0120-android-wikidata-editing.md) — the Android port of what is left of 0070: `wd:` works and people open the whole form from « Modifier l'édition », under a notice saying whose name publishes; pickers name Wikidata entities only, without « Créer »; read without `lang`, the rank follows its series, a lost answer is read again before anything is resent (`EntityEdit.unconfirmed`); no account linking, editions read-only; no edit ever sent, not a step of the e2e
- [0121 Deleting a group, when I am its only admin, on Android](docs/wiki/features/0121-android-deleting-a-group.md) — the Android port of 0056: « Supprimer le groupe » last in the « … », greyed with its reason when there is another admin; a fresh read, each member removed, then I leave, in the application's scope; a refusal halfway stops with the removed members gone; mock server only, not a step of the e2e
- [0122 Who shared a book, and its QR code, on Android](docs/wiki/features/0122-android-book-sender-and-qr-code.md) — the Android port of 0111 and 0112: every book link carries `from=<username>`, and `item=<id>` for my copy to lend; « Partagé par » on the Fiche livre with « Ajouter à mes ami·es », for that opening only; a list's selected book shares the book; « Montrer le QR code » through `com.google.zxing:core`, always dark on white; no code scanned with a phone, not a step of the e2e
- [0123 Reporting a reader or an Échange, on Android](docs/wiki/features/0123-android-reporting.md) — the Android port of 0017: « Signalement » in the « … » of someone else's profile and of an Échange opens a pre-filled mail to `ex-libris@lunabee.com`; the app sends nothing; without a mail app, a snackbar gives the address; `ReportMailDraft` is pure; no draft opened for real, not a step of the e2e
- [0124 Lists, friends and groups in Recherche, on Android](docs/wiki/features/0124-android-lists-friends-and-groups-in-search.md) — the Android port of 0098: Listes, Ami·es and Groupes after the books from three characters, three rows each and « Tout voir »; « Ajouter une édition » closes inventaire.io's answer, results or none, never on failure; « Chez mes ami·es » leaves Recherche at rest; matching off the main thread (`LocalSearchMatches`, `LocalSearchFeed`); groups in memory, missing until they sync; not a step of the e2e
- [0125 Following an Échange, on Android](docs/wiki/features/0125-android-transactions.md) — the rest of the Échanges after 0072: stored in Room (3 → 4), listed in the Profil and under « Tous les échanges », a screen with messages and the steps my side can take, optimistic, and « Échanges • N » on a friend's profile (port of 0086); `read.<role>` followed as the server means it, where iOS has it inverted; a gift or a sale ends at « Confirmé »; migration compared by schema, never acted on for real, not a step of the e2e
- [0126 Counts and menus in Réseau, on Android](docs/wiki/features/0126-android-network-counts-and-menus.md) — the Android port of 0109 and 0110: « 1 236 livres • 17 listes » under Réseau's title, each reader once (`NetworkCount`); « Ami·es • N » and « Mes groupes • N », no number during the first sync; a « + » menu per segment, and a card to find or invite one more friend; groups in memory, so the count jumps once they load; not a step of the e2e
- [0127 Painted empty screens, on Android](docs/wiki/features/0127-android-painted-empty-screens.md) — the Android port of 0106: nine Hammershøi paintings in WebP (1.9 MB with the frames), oak in light, walnut in dark, credits, a sentence and buttons on every empty screen, the painting full screen on a tap; a friend's étagère or Liste named and read-only; fades in after 150 ms and waits for the first sync, so nothing is called empty too soon; a Liste of publishers keeps the plain state; not a step of the e2e
- [0128 Duplicate editions, found and merged, on Android](docs/wiki/features/0128-android-edition-duplicates.md) — the Android port of 0051: « Même ISBN » / « Doublon probable » / « Doublon signalé » on each edition's row, a banner, « Les comparer » one pair at a time, « Fusionner » server-first and never resent by itself (`ApiService.sendOnce`), « Ce ne sont pas les mêmes » optimistic; editions read again once a day; Room 4 → 5, compared by schema; no merge ever sent, not a step of the e2e
- [0129 One account screen, on the wall of covers, on Android](docs/wiki/features/0129-android-one-account-screen.md) — the Android port of 0115 without the App Clip: two doors, then « Créer un compte » | « Se connecter » in capsule tabs, name and password kept, « Continuer » above the keyboard, errors under their field; folds further on a small phone (`AuthWallFold`); no session code changed (ADR 0008); seen signed out on an emulator before the review fixes, no sign-in tried, played in the e2e of 2027-01-02
- [0130 Donations to Ex-libris, on Android](docs/wiki/features/0130-android-donations.md) — the Android port of 0034's donations through Google Play Billing: the card on the Profil, the 50 / 50 and three amounts; shown only once Google Play answers with the three products, which are not in the Play Console yet; one donation at a time, never called failed when Google Play may have taken it, leftovers consumed at launch; no purchase ever made, nothing seen on screen, not a step of the e2e
