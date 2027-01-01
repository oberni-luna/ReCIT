//
//  ReCIT_iOSApp.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 11/08/2025.
//

import OSLog
import SwiftUI
import SwiftData
import TipKit

@main
struct ReCIT: App {
    private static let logger: Logger = .init(subsystem: "asso.recits", category: "appClip")

    /// `nil` while running unit tests: the app must not spin up its own
    /// on-disk `ModelContainer`, otherwise it coexists with the containers the
    /// tests create and SwiftData traps on duplicate schema registration.
    private let sharedModelContainer: ModelContainer?

    @State private var authModel: AuthModel

    init() {
        // First, and before the session is read: building `AuthService` restores the keychain's
        // cookies into the jar, so a scenario asking for a signed-out launch has to have wiped
        // them by now. Inert outside a `-uitest` run. See `UITestHooks`.
        UITestHooks.prepareLaunch()

        DesignSystem.start()
        Self.startTips()
        let authConfig: AuthService.Config = .init()
        // Before `AuthService` is built, which restores whatever session the app's key holds.
        if !Self.isRunningTests {
            Self.receiveAppClip(into: authConfig)
        }
        _authModel = State(
            initialValue: .init(
                authService: .init(config: authConfig),
                onSignOut: AppClipSignOut().request
            )
        )
        sharedModelContainer = Self.isRunningTests ? nil : Self.makeModelContainer()
    }

    var body: some Scene {
        WindowGroup {
            if let sharedModelContainer {
                RootView()
                    .environment(authModel)
                    .modelContainer(sharedModelContainer)
            } else {
                // Test host: no UI, no container, no startup networking.
                EmptyView()
            }
        }
    }

    /// Opens TipKit's datastore, once per launch, beside the design system's own start-up.
    ///
    /// `.immediate` rather than a cooldown: the surface's astuces are already rationed by
    /// `SortTipGate` and by the `TipGroup` they sit in — one card at a time, each ended for
    /// good by the gesture it teaches — so a frequency rule on top of that would only be a
    /// second, invisible opinion about when the first one may be shown (PRD 0013).
    ///
    /// Failures are swallowed. A datastore that will not open costs the user an astuce; it
    /// must not cost them the app.
    private static func startTips() {
        try? Tips.configure([
            .displayFrequency(.immediate),
            .datastoreLocation(.applicationDefault)
        ])
    }

    private static var isRunningTests: Bool {
        ProcessInfo.processInfo.environment["XCTestConfigurationFilePath"] != nil
            || NSClassFromString("XCTest") != nil
    }

    /// Takes over what the App Clip left behind when the app was installed from it.
    private static func receiveAppClip(into config: AuthService.Config) {
        AppClipSessionImport(into: config).run()
        logger.info("App Clip handoff present: \(AppClipHandoff.load() != nil, privacy: .public)")
    }

    private static func makeModelContainer() -> ModelContainer {
        let schema: Schema = .init([
            InventoryItem.self,
            User.self,
            Edition.self,
            Shelf.self,
            EntityList.self,
            EntityListItem.self,
            Author.self,
            Work.self,
            WpExtract.self,
            UserTransaction.self,
            TransactionMessage.self,
            // Added in issue 0103 (the groups, until then in memory). A new entity is a
            // lightweight migration SwiftData runs on its own, like the properties added since
            // 1.1.0 — no `VersionedSchema`. `ModelContainerMigrationTests` opens a store of the
            // previous schema with this one.
            StoredGroup.self
        ])
        do {
            return try ModelContainer(for: schema, configurations: [.appStore(schema: schema)])
        } catch {
            fatalError("Could not create ModelContainer: \(error)")
        }
    }
}
