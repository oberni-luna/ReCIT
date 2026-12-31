//
//  AppClipActionButtons.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// A button per action left to do with the book, the first one put forward. Once one is done, the
/// other is only a way out, and steps back.
struct AppClipActionButtons: View {
    private let actions: [AppClipAction]

    @Environment(AppClipActionModel.self) private var actionModel: AppClipActionModel

    private var progress: AppClipProgress {
        actionModel.progress
    }

    init(_ actions: [AppClipAction]) {
        self.actions = actions
    }

    var body: some View {
        VStack(spacing: .small) {
            ForEach(actions, id: \.self) { action in
                AsyncButton(
                    action: { await actionModel.perform(action) },
                    isRunning: progress.runningAction == action,
                    label: {
                        Text(title(of: action))
                            .frame(maxWidth: .infinity)
                    }
                )
                .buttonStyle(isPutForward(action) ? .primary() : .secondary())
                .disabled(progress.runningAction != nil)
                .accessibilityIdentifier(identifier(of: action))
            }
        }
    }

    private func isPutForward(_ action: AppClipAction) -> Bool {
        progress.hasActed == false && action == actions.first
    }

    private func title(of action: AppClipAction) -> LocalizedStringKey {
        switch action {
        case .addToRecommendations: "app_clip.action.add_to_recommendations"
        case .addToInventory: "app_clip.action.add_to_inventory"
        }
    }

    private func identifier(of action: AppClipAction) -> String {
        switch action {
        case .addToRecommendations: AccessibilityID.addToRecommendations
        case .addToInventory: AccessibilityID.addToInventory
        }
    }
}

private extension AppClipActionButtons {
    enum AccessibilityID {
        static let addToRecommendations: String = "appClip.book.addToRecommendations"
        static let addToInventory: String = "appClip.book.addToInventory"
    }
}

#Preview {
    let clip: AppClipModel = .init(
        reader: .init(apiService: APIService(env: .production, session: .cookieless))
    )
    AppClipActionButtons(AppClipAction.allCases)
        .padding(.all, .medium)
        .environment(
            AppClipActionModel(
                clip: clip,
                authModel: .init(authService: .init(config: .init(keychainKey: "preview"))),
                writer: .init(apiService: APIService(env: .production)),
                recommendationService: .init(apiService: APIService(env: .production))
            )
        )
}
