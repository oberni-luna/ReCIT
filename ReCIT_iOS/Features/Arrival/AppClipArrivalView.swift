//
//  AppClipArrivalView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The app's first screen when it was installed from the App Clip: my inventory being read, then
/// the book opens.
struct AppClipArrivalView: View {
    private let syncState: InventoryFirstSyncState

    private var username: String?
    private var coverURL: URL?

    @Environment(\.accessibilityReduceMotion) private var reduceMotion: Bool

    init(_ syncState: InventoryFirstSyncState) {
        self.syncState = syncState
    }

    var body: some View {
        ScrollView {
            VStack(spacing: .medium) {
                if let coverURL {
                    CachedAsyncImage(url: coverURL) { image in
                        image
                            .resizable()
                            .scaledToFill()
                    } placeholder: {
                        Color.clear
                    }
                    .frame(width: Metrics.coverWidth, height: Metrics.coverHeight)
                    .clipShape(.rect(cornerRadius: .minimal))
                    .accessibilityHidden(true)
                }

                VStack(spacing: .medium) {
                    EmptyStateView(title: greeting, message: "app_clip_arrival.message")

                    InventorySyncProgressBar(state: syncState)
                        .frame(maxWidth: Metrics.progressWidth)
                }
                // Moves as one when the cover takes its place above.
                .geometryGroup()
            }
            .padding(.vertical, .large)
            .frame(maxWidth: .infinity)
            .animation(reduceMotion ? nil : .default, value: coverURL)
            .accessibilityElement(children: .combine)
            .accessibilityIdentifier(AccessibilityID.screen)
        }
        .defaultScrollAnchor(.center, for: .alignment)
        .scrollBounceBehavior(.basedOnSize)
        .background(.backgroundForm)
        .onAppear {
            AccessibilityNotification.ScreenChanged().post()
        }
    }

    private var greeting: LocalizedStringKey {
        guard let username else { return "app_clip_arrival.greeting" }
        return "app_clip_arrival.greeting \(username)"
    }
}

extension AppClipArrivalView {
    /// Who is welcomed, once known.
    func username(_ username: String?) -> Self {
        var copy: Self = self
        copy.username = username
        return copy
    }

    /// The cover of the book about to open, once there is one to draw.
    func cover(_ url: URL?) -> Self {
        var copy: Self = self
        copy.coverURL = url
        return copy
    }
}

private extension AppClipArrivalView {
    enum Metrics {
        static let coverWidth: CGFloat = 120
        static let coverHeight: CGFloat = 180
        static let progressWidth: CGFloat = 240
    }

    enum AccessibilityID {
        static let screen: String = "appClipArrival.screen"
    }
}

#Preview("Prénom connu") {
    AppClipArrivalView(.running(.init(workUriItemsMap: ["wd:1": ["a", "b", "c", "d"]])))
        .username("alix")
}

#Preview("Avec la couverture") {
    AppClipArrivalView(.running(.init(workUriItemsMap: ["wd:1": ["a", "b", "c", "d"]])))
        .username("alix")
        .cover(URL(string: "https://inventaire.io/img/entities/ddaa92b1684f7ec459b8073da337423f51235c0d"))
}

#Preview("Avant mon compte") {
    AppClipArrivalView(.waiting)
}
