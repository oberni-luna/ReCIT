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

    @State private var authModel: AuthModel
    @State private var model: AppClipModel

    init() {
        DesignSystem.start()
        _authModel = State(
            initialValue: .init(
                authService: .init(config: .init(keychainKey: Env.production.appClipKeychainKey))
            )
        )
        // The cookieless service: the book is read before there is anybody to read it for.
        _model = State(
            initialValue: .init(
                reader: .init(apiService: APIService(env: .production, session: .cookieless))
            )
        )
    }

    var body: some Scene {
        WindowGroup {
            AppClipRootView()
                .environment(authModel)
                .environment(model)
                .onContinueUserActivity(NSUserActivityTypeBrowsingWeb) { activity in
                    keepLink(of: activity)
                    if let url = activity.webpageURL {
                        model.open(url)
                    }
                }
                .task {
                    try? await Task.sleep(for: Self.linkGracePeriod)
                    model.openWithoutLink(lastLink: AppClipHandoff.load()?.link)
                }
        }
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
        AppClipHandoff(link: link).save()
    }
}
