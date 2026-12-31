//
//  AppClipArrivalHandling.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// Covers the tabs with the arrival screen while the book left by the App Clip waits for this
/// session's inventory sync. The sync runs in the tabs underneath, and goes on after the screen.
///
/// On `RootView`, around both branches: signed out, nothing shows, and the wait starts with the
/// session.
struct AppClipArrivalHandling: ViewModifier {
    private static let fadeDelay: TimeInterval = 0.15

    @Environment(AppClipArrivalModel.self) private var arrival: AppClipArrivalModel
    @Environment(AuthModel.self) private var authModel: AuthModel
    @Environment(UserModel.self) private var userModel: UserModel
    @Environment(InventoryModel.self) private var inventoryModel: InventoryModel
    @Environment(SyncStatusStore.self) private var syncStatus: SyncStatusStore

    private var isScreenUp: Bool {
        authModel.isAuthenticated && arrival.phase != .over
    }

    private var hasNothingToWaitFor: Bool {
        isScreenUp && syncStatus.hasMyInventorySyncEnded
    }

    /// An inventory synced by an earlier installation is still being read again: the bar is empty,
    /// not full.
    private var syncState: InventoryFirstSyncState {
        guard let myUser = userModel.myUser else { return .waiting }
        let isReadAgain: Bool = syncStatus.hasMyInventorySyncEnded == false
            && inventoryModel.firstSyncProgress[myUser._id] == nil
        return isReadAgain ? .waiting : inventoryModel.firstSyncState(for: myUser)
    }

    func body(content: Content) -> some View {
        content
            .accessibilityHidden(isScreenUp)
            .overlay {
                ZStack {
                    if isScreenUp {
                        AppClipArrivalView(syncState)
                            .username(userModel.myUser?.username)
                            .cover(arrival.coverURL)
                            // In at once, or the tabs would show through; out once the book's screen
                            // has taken the place of Inventaire underneath.
                            .transition(.asymmetric(insertion: .identity, removal: .opacity))
                            .task(id: arrival.phase) {
                                await arrival.enforceLimit { userModel.myUser != nil }
                            }
                            .task {
                                await arrival.loadCover()
                            }
                    }
                }
                .animation(.default.delay(Self.fadeDelay), value: isScreenUp)
            }
            .onChange(of: hasNothingToWaitFor, initial: true) {
                if hasNothingToWaitFor {
                    arrival.stopWaiting(isMyUserKnown: userModel.myUser != nil)
                }
            }
    }
}
