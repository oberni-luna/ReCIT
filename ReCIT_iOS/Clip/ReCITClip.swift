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

    @State private var authModel: AuthModel

    init() {
        DesignSystem.start()
        _authModel = State(
            initialValue: .init(
                authService: .init(config: .init(keychainKey: Env.production.appClipKeychainKey))
            )
        )
    }

    var body: some Scene {
        WindowGroup {
            AppClipRootView()
                .environment(authModel)
                .onContinueUserActivity(NSUserActivityTypeBrowsingWeb, perform: keepLink)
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
