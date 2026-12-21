//
//  View+invitationSheet.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import SwiftUI

extension View {
    /// The Feuille d'invitation over `user`'s profile, once, when their Lien d'invitation opened
    /// it — pushed on Réseau or in a link sheet, which reads the same router — or reached it
    /// again while it was on screen; not before my relations have landed.
    func invitationSheet(for user: User) -> some View {
        modifier(InvitationSheetPresenting(user: user))
    }
}

private struct InvitationSheetPresenting: ViewModifier {
    let user: User

    @State private var isPresented: Bool = false
    @State private var isOnScreen: Bool = false

    @Environment(TabRouter.self) private var router: TabRouter
    @Environment(SyncStatusStore.self) private var syncStatus: SyncStatusStore

    func body(content: Content) -> some View {
        content
            .onAppear {
                isOnScreen = true
                presentIfInvited()
            }
            .onDisappear {
                isOnScreen = false
            }
            .onChange(of: router.invitingUserId, initial: true) {
                presentIfInvited()
            }
            .onChange(of: syncStatus.hasCompletedFirstSync(.community)) {
                presentIfInvited()
            }
            .sheet(isPresented: $isPresented) {
                InvitationSheet(user)
            }
    }

    /// Only from the profile on screen: another one of the same reader, left on a tab not
    /// showing, would take the invitation and present the sheet where nobody sees it.
    private func presentIfInvited() {
        guard isOnScreen else { return }
        if router.consumeInvitation(from: user, relationsAreSynced: syncStatus.hasCompletedFirstSync(.community)) {
            isPresented = true
        }
    }
}
