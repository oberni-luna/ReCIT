//
//  ReCITClip.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import OSLog
import SwiftUI

@main
struct ReCITClip: App {
    private static let logger: Logger = .init(subsystem: "asso.recits", category: "appClip")

    /// How long the system is given to hand over the link before the App Clip opens without one.
    private static let linkGracePeriod: Duration = .milliseconds(500)

    @Environment(\.scenePhase) private var scenePhase: ScenePhase

    @State private var authModel: AuthModel
    @State private var model: AppClipModel
    @State private var actionModel: AppClipActionModel
    @State private var coverWall: CoverWallModel

    init() {
        DesignSystem.start()
        let authModel: AuthModel = .init(
            authService: .init(config: .init(keychainKey: Env.production.appClipKeychainKey))
        )
        Self.followAppSignOut(authModel)
        // The cookieless service: the book is read before there is anybody to read it for.
        let model: AppClipModel = .init(
            reader: .init(apiService: APIService(env: .production, session: .cookieless))
        )
        _authModel = State(initialValue: authModel)
        _coverWall = State(
            initialValue: .init(apiService: APIService(env: .production, session: .cookieless))
        )
        _model = State(initialValue: model)
        // This one carries the session: it only writes once there is somebody to write for.
        _actionModel = State(
            initialValue: .init(
                clip: model,
                authModel: authModel,
                writer: .init(apiService: APIService(env: .production)),
                recommendationService: .init(apiService: APIService(env: .production))
            )
        )
    }

    var body: some Scene {
        WindowGroup {
            AppClipRootView()
                .environment(authModel)
                .environment(model)
                .environment(actionModel)
                .environment(coverWall)
                .onContinueUserActivity(NSUserActivityTypeBrowsingWeb) { activity in
                    keepLink(of: activity)
                    if let url = activity.webpageURL {
                        model.open(url, isDone: actionModel.progress.hasActed)
                    }
                }
                .task {
                    try? await Task.sleep(for: Self.linkGracePeriod)
                    model.openWithoutLink(lastLink: AppClipHandoff.load()?.link)
                }
                .onChange(of: scenePhase) { _, phase in
                    guard phase == .active else { return }
                    Self.followAppSignOut(authModel)
                }
        }
    }

    /// Forgets the App Clip's session when the app has signed out since.
    private static func followAppSignOut(_ authModel: AuthModel) {
        guard AppClipSignOut().take() else { return }
        authModel.forgetSession()
        logger.info("App Clip signed out after the app")
    }

    /// Leaves the link the App Clip was opened with for the app, when it is one the app opens.
    private func keepLink(of activity: NSUserActivity) {
        guard
            let link = activity.webpageURL,
            DeepLink(url: link) != nil
        else {
            Self.logger.error("App Clip opened without an Ex-libris link")
            return
        }
        AppClipHandoff.open(link)
    }
}
