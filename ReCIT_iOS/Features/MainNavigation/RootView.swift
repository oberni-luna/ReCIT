//
//  ContentView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 11/08/2025.
//

import SwiftUI
import SwiftData

struct RootView: View {
    @Environment(AuthModel.self) var authModel
    @State var userModel: UserModel
    @State var listModel: ListModel
    @State var entityModel: EntityModel
    /// Duplicate editions on inventaire.io: their merge tasks, merging them, declaring them
    /// different (PRD 0028).
    @State var editionDuplicatesModel: EditionDuplicatesModel
    @State var searchModel: SearchModel
    @State var inventoryModel: InventoryModel
    @State var shelfModel: ShelfModel
    @State var transactionModel: TransactionModel
    /// The groups of readers I belong to, am invited to, or asked to join (PRD 0016). Mine are
    /// in the store since issue 0103; the ones opened from a search stay in its memory — see
    /// `GroupModel`.
    @State var groupModel: GroupModel
    /// Writing into inventaire.io's open database (PRD 0015). Shared like every other model,
    /// and reached from inside the sorting flow's cover, where the scanner lives.
    @State var entityCreationModel: EntityCreationModel
    @State var genreEnrichmentModel: GenreEnrichmentModel
    @State var autoSortModel: AutoSortModel
    @State var sortSessionModel: SortSessionModel
    /// Whether the sorting flow's cover is up. App-scoped so the four entry points raise one
    /// flag rather than four (PRD 0009).
    @State var sortFlowPresentation: SortFlowPresentation = .init()
    @State var errorReporter: AppErrorReporter
    @State var syncStatus: SyncStatusStore
    @State var onboardingStore: OnboardingStore
    /// What each account has been taught by doing it (PRD 0013). Built here like every other
    /// shared model, and injected below — the astuces belong to the person signed in, so the
    /// store has to outlive the screen that shows them.
    @State var tipsStore: TipsStore
    /// What each account has actually searched for (PRD 0012). Built here like every other
    /// shared model, and injected below — the history belongs to the person signed in, so it
    /// has to outlive the field that writes it.
    @State var recentSearchStore: RecentSearchStore
    /// The welcome screen's wall of covers (PRD 0011). Built here like every other model, and
    /// injected into the signed-out branch — it is the one model that runs before there is a
    /// user, so it is also the one that never reaches `MainTabView`.
    @State var coverWallModel: CoverWallModel
    /// Donations to Ex-libris, through the App Store. Built here rather than by the sheet that
    /// sells them: the transactions it has to finish can arrive at any time from launch on.
    @State var donationModel: DonationModel
    /// The tab on screen and the requests between tabs. Owned here rather than by `MainTabView`
    /// for an Ex-libris link opened signed out, which waits in it for the session (issue 143);
    /// replaced by a fresh one on signing out, so a new session opens on Inventaire, keeping
    /// only a link still waiting.
    @State var router: TabRouter
    /// The book the App Clip left, which waits in the router as a link opened signed out does.
    @State var arrival: AppClipArrivalModel

    @Environment(\.modelContext) var modelContext

    /// Composition root: a single `APIService` is shared by every app model so
    /// dependencies are wired in one place and a mock can be injected for tests.
    ///
    /// Two services rather than one, since issue 0068. `apiService` carries the session, the
    /// way everything that talks about a user has to. `publicAPIService` is for the calls made
    /// before there is a user — today, the cover wall's — and it goes through
    /// `URLSession.cookieless`: every public endpoint on inventaire.io answers with an
    /// *anonymous* session under the two names a real one uses, and the app has no use for one.
    init(
        apiService: APIServicing = APIService(env: .production),
        publicAPIService: APIServicing = APIService(env: .production, session: .cookieless)
    ) {
        let errorReporter: AppErrorReporter = .init()
        _errorReporter = State(initialValue: errorReporter)
        _userModel = State(initialValue: UserModel(apiService: apiService, errorReporter: errorReporter))
        _listModel = State(initialValue: ListModel(apiService: apiService, errorReporter: errorReporter))
        let entityModel: EntityModel = .init(apiService: apiService)
        _entityModel = State(initialValue: entityModel)
        _editionDuplicatesModel = State(
            initialValue: EditionDuplicatesModel(
                apiService: apiService,
                entityModel: entityModel,
                errorReporter: errorReporter
            )
        )
        _searchModel = State(initialValue: SearchModel(apiService: apiService))
        _inventoryModel = State(initialValue: InventoryModel(apiService: apiService, errorReporter: errorReporter))
        let shelfModel: ShelfModel = .init(apiService: apiService, errorReporter: errorReporter)
        _shelfModel = State(initialValue: shelfModel)
        _transactionModel = State(initialValue: TransactionModel(apiService: apiService, errorReporter: errorReporter))
        _groupModel = State(initialValue: GroupModel(apiService: apiService, errorReporter: errorReporter))
        _entityCreationModel = State(initialValue: EntityCreationModel(apiService: apiService, publicAPIService: publicAPIService))
        let genreEnrichmentModel: GenreEnrichmentModel = .init(apiService: apiService, entityModel: entityModel, errorReporter: errorReporter)
        _genreEnrichmentModel = State(initialValue: genreEnrichmentModel)
        _autoSortModel = State(
            initialValue: AutoSortModel(
                genreEnrichment: genreEnrichmentModel,
                errorReporter: errorReporter
            )
        )
        // App-scoped rather than owned by the sorting screen: the writes it will run
        // (PRD 0008) have to outlive the screen, and so does the draft the user built
        // by dragging — leaving mid-session and coming back must find the stack.
        _sortSessionModel = State(initialValue: SortSessionModel())
        _syncStatus = State(initialValue: SyncStatusStore())
        _onboardingStore = State(initialValue: OnboardingStore())
        _tipsStore = State(initialValue: TipsStore())
        _recentSearchStore = State(initialValue: RecentSearchStore())
        _coverWallModel = State(initialValue: CoverWallModel(apiService: publicAPIService))
        _donationModel = State(initialValue: DonationModel())
        let arrival: AppClipArrivalModel = .init(apiService: publicAPIService)
        _arrival = State(initialValue: arrival)
        _router = State(initialValue: .init(waitingLink: arrival.link))
    }

    /// The sorting flow's flag as a binding: a cover needs one, and an observable is not one.
    private var presentsSortFlow: Binding<Bool> {
        .init(
            get: { sortFlowPresentation.isPresented },
            set: { sortFlowPresentation.isPresented = $0 }
        )
    }

    var body: some View {
        Group {
            if !authModel.isAuthenticated {
                // The signed-out branch owns its own navigation stack (PRD 0010): the welcome
                // screen is its root, so a logged-out launch opens on what the app is for rather
                // than on a form. Signing out lands back here for the same reason.
                AuthFlowView(authModel: authModel, coverWall: coverWallModel)
            } else {
                MainTabView(authModel: authModel)
                    // **Innermost, on purpose.** Pull-to-refresh belongs to the tabs and to
                    // nothing else: an action set here reaches every `ScrollView` *inside*
                    // `MainTabView`, and stops short of the cover declared above it. Applied
                    // outside the cover it would reach the sorting flow's scroll views too, where a
                    // downward drag is a book being filed and not a refresh — and
                    // `EnvironmentValues.refresh` is read-only, so it cannot be cleared from within.
                    .refreshable {
                        refreshUserData()
                    }
                    // The sorting flow: **above the refreshable, below the models.** Above, so the
                    // flow's scroll views keep their downward drags; below, so its screens actually
                    // find the models — a cover's content inherits what its ancestors inject, and a
                    // cover attached outside `AppEnvironment` sees none of them (which is a crash,
                    // not a degradation).
                    //
                    // One presentation for every entry point (PRD 0009): the étagères toolbar, the
                    // empty-shelf card, the settings row and its debug twin open it at the surface,
                    // the scan buttons open it at the camera, all through one app-scoped flag.
                    .fullScreenCover(isPresented: presentsSortFlow) {
                        SortFlowView(start: sortFlowPresentation.start)
                    }
                    .onAppear {
                        refreshUserData()
                    }
            }
        }
        // Around both branches: a link opened signed out waits for the session, and the
        // welcome screen says so.
        .modifier(DeepLinkHandling(sheetEnvironment: appEnvironment))
        .modifier(AppClipArrivalHandling())
        .modifier(appEnvironment)
        // `initial`, so a launch that finds no session empties the store as a sign-out would:
        // a session can end while the app is not running to see it go.
        .onChange(of: authModel.isAuthenticated, initial: true) { wasAuthenticated, isAuthenticated in
            guard isAuthenticated == false else { return }
            if wasAuthenticated {
                router = .init(waitingLink: router.waitingLink)
            }
            Task { await forgetSignedOutUser() }
        }
    }

    /// The models this view owns, and the rest of what the app's screens read, for the app and
    /// for the sheet a link opens over a modal.
    private var appEnvironment: AppEnvironment {
        .init(
            authModel: authModel,
            router: router,
            arrival: arrival,
            userModel: userModel,
            listModel: listModel,
            entityModel: entityModel,
            editionDuplicatesModel: editionDuplicatesModel,
            searchModel: searchModel,
            inventoryModel: inventoryModel,
            shelfModel: shelfModel,
            transactionModel: transactionModel,
            groupModel: groupModel,
            entityCreationModel: entityCreationModel,
            genreEnrichmentModel: genreEnrichmentModel,
            autoSortModel: autoSortModel,
            sortSessionModel: sortSessionModel,
            sortFlowPresentation: sortFlowPresentation,
            errorReporter: errorReporter,
            syncStatus: syncStatus,
            onboardingStore: onboardingStore,
            tipsStore: tipsStore,
            recentSearchStore: recentSearchStore,
            donationModel: donationModel,
            syncUserData: .init { refreshUserData() },
            modelContext: modelContext
        )
    }
}
