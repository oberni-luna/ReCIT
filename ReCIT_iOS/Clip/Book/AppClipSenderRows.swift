//
//  AppClipSenderRows.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The « Partagé par » card's rows: who sent the link, and whether to ask them as a friend. The
/// request itself waits for the first action.
struct AppClipSenderRows: View {
    private let sender: AppClipSender

    @Environment(AppClipModel.self) private var model: AppClipModel

    init(_ sender: AppClipSender) {
        self.sender = sender
    }

    var body: some View {
        @Bindable var model: AppClipModel = model

        SenderCard(sender.username, avatarURL: sender.avatarURL) {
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
}

private extension AppClipSenderRows {
    enum AccessibilityID {
        static let friendRequest: String = "appClip.sender.friendRequest"
    }
}

#Preview {
    List {
        AppClipSenderRows(.mock())
    }
    .environment(AppClipModel(reader: .init(apiService: APIService(env: .production, session: .cookieless))))
}
