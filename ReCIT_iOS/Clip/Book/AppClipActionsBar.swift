//
//  AppClipActionsBar.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// What there is to do with the book, at the foot of its screen: the button, why it failed over
/// it, then the confirmation in its place.
struct AppClipActionsBar: View {
    @Environment(AppClipModel.self) private var model: AppClipModel
    @Environment(AppClipActionModel.self) private var actionModel: AppClipActionModel

    /// What to say of the sender, when something of theirs or mine really moved.
    private var friendRequestDetail: LocalizedStringKey? {
        guard let sender = model.sender else { return nil }
        return switch actionModel.progress.friendRequest {
        case .sent: "app_clip.confirmation.friend_request.sent \(sender.username)"
        case .accepted: "app_clip.confirmation.friend_request.accepted \(sender.username)"
        case .alreadySent, .unneeded, nil: nil
        }
    }

    var body: some View {
        VStack(spacing: .medium) {
            if let failure = actionModel.progress.failure {
                Text(failure.message)
                    .textStyle(.content300)
                    .foregroundStyle(.foregroundError)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.all, .medium)
                    .background(.backgroundError)
                    .clipShape(.rect(cornerRadius: DesignSystem.CornerRadius.medium))
                    .accessibilityIdentifier(AccessibilityID.failure)
            }

            if actionModel.progress.isBookInInventory {
                AppClipConfirmationCard("app_clip.confirmation.inventory", detail: friendRequestDetail)
            } else {
                AsyncButton(
                    action: { await actionModel.perform(.addToInventory) },
                    isRunning: actionModel.progress.runningAction == .addToInventory,
                    label: {
                        Text("app_clip.action.add_to_inventory")
                            .frame(maxWidth: .infinity)
                    }
                )
                .buttonStyle(.primary())
                .accessibilityIdentifier(AccessibilityID.addToInventory)
            }
        }
        .readableWidth()
    }
}

private extension AppClipActionsBar {
    enum AccessibilityID {
        static let addToInventory: String = "appClip.book.addToInventory"
        static let failure: String = "appClip.book.failure"
    }
}

#Preview {
    let clip: AppClipModel = .init(
        reader: .init(apiService: APIService(env: .production, session: .cookieless))
    )
    AppClipActionsBar()
        .padding(.all, .medium)
        .environment(clip)
        .environment(
            AppClipActionModel(
                clip: clip,
                authModel: .init(authService: .init(config: .init(keychainKey: "preview"))),
                writer: .init(apiService: APIService(env: .production))
            )
        )
}
