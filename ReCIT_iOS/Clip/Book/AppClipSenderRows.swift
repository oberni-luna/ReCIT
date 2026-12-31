//
//  AppClipSenderRows.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The « Partagé par » card's rows: who sent the link, and whether to ask them as a friend. The
/// request itself waits for the action, and the switch leaves with it.
struct AppClipSenderRows: View {
    private let sender: AppClipSender

    @Environment(AppClipModel.self) private var model: AppClipModel
    @Environment(AppClipActionModel.self) private var actionModel: AppClipActionModel

    init(_ sender: AppClipSender) {
        self.sender = sender
    }

    var body: some View {
        @Bindable var model: AppClipModel = model

        SenderCard(sender.username, avatarURL: sender.avatarURL) {
            if actionModel.progress.offersFriendRequest {
                Toggle(isOn: $model.isFriendRequestWanted) {
                    AccountToggleLabel(
                        title: "app_clip.friend_request.title",
                        detail: "app_clip.friend_request.detail"
                    )
                }
                .tint(.backgroundTintedInverse)
                .accessibilityIdentifier(AccessibilityID.friendRequest)
            }
        }
        .requestSent(actionModel.progress.isFriendRequestWaiting)
    }
}

private extension AppClipSenderRows {
    enum AccessibilityID {
        static let friendRequest: String = "appClip.sender.friendRequest"
    }
}

#Preview {
    let clip: AppClipModel = .init(
        reader: .init(apiService: APIService(env: .production, session: .cookieless))
    )
    List {
        AppClipSenderRows(.mock())
    }
    .environment(clip)
    .environment(
        AppClipActionModel(
            clip: clip,
            authModel: .init(authService: .init(config: .init(keychainKey: "preview"))),
            writer: .init(apiService: APIService(env: .production)),
            recommendationService: .init(apiService: APIService(env: .production))
        )
    )
}
