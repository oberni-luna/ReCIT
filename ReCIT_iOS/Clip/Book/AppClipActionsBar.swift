//
//  AppClipActionsBar.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// What there is to do with the book, at the foot of its screen: a button per action left, and over
/// them why one failed, or what was just done. Apple's banner, once up, floats between the two.
struct AppClipActionsBar: View {
    private let book: AppClipBook
    private let isAppOffered: Bool

    @Environment(AppClipModel.self) private var model: AppClipModel
    @Environment(AppClipActionModel.self) private var actionModel: AppClipActionModel

    private var progress: AppClipProgress {
        actionModel.progress
    }

    private var actions: [AppClipAction] {
        progress.actions(for: book)
    }

    /// What to say of the sender, when something of theirs or mine really moved.
    private var friendRequestDetail: LocalizedStringResource? {
        guard let sender = model.sender else { return nil }
        return switch progress.confirmedFriendRequest {
        case .sent: "app_clip.confirmation.friend_request.sent \(sender.username)"
        case .accepted: "app_clip.confirmation.friend_request.accepted \(sender.username)"
        case .alreadySent, .unneeded, nil: nil
        }
    }

    init(
        _ book: AppClipBook,
        isAppOffered: Bool = false
    ) {
        self.book = book
        self.isAppOffered = isAppOffered
    }

    var body: some View {
        VStack(spacing: .medium) {
            if let failure = progress.failure {
                FailureBanner(
                    title: failure.message,
                    accessibilityIdentifier: AccessibilityID.failure
                )
            } else if let confirmation = progress.confirmation {
                AppClipConfirmationCard(confirmation.message, detail: friendRequestDetail)
            }

            if isAppOffered || actions.isEmpty == false {
                ZStack(alignment: .bottom) {
                    if isAppOffered {
                        AppClipStoreBannerSpace()
                    }

                    AppClipActionButtons(actions)
                }
                .dynamicTypeSize(...(isAppOffered ? AppClipStoreBannerSpace.largestTextSize : .accessibility5))
            }
        }
        .readableWidth()
    }
}

private extension AppClipActionsBar {
    enum AccessibilityID {
        static let failure: String = "appClip.action.failure"
    }
}

#Preview {
    let clip: AppClipModel = .init(
        reader: .init(apiService: APIService(env: .production, session: .cookieless))
    )
    AppClipActionsBar(.mock())
        .padding(.all, .medium)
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
