//
//  AuthFlowView.swift
//  ReCIT_iOS
//
//  The signed-out branch: one screen, `AuthWallView`, where the welcome and the account form
//  follow each other over the same wall of covers, and the sheet that asks for a reset link.
//  Nothing is persisted about having seen the welcome: being signed out is the state that needs
//  the pitch.
//
//  The appearance is **pinned to dark** (PRD 0011): the wall is green in both, and the status
//  bar's glyphs only turn white if the scene asks for a dark appearance.
//
//  See PRD 0010, PRD 0011, and issues 0056, 0058 and 0059.
//

import SwiftUI

struct AuthFlowView: View {
    let authModel: AuthModel
    /// The welcome screen's wall of covers. Built by the composition root like every other
    /// model, and held here rather than inside `AuthWallView`, which only draws it.
    let coverWall: CoverWallModel

    @State private var isAskingForResetLink: Bool = false

    @Environment(TabRouter.self) private var router: TabRouter

    var body: some View {
        AuthWallView(
            authModel: authModel,
            coverWall: coverWall,
            isLinkWaiting: router.waitingLink != nil
        ) {
            isAskingForResetLink = true
        }
        .sheet(isPresented: $isAskingForResetLink) {
            NavigationStack {
                ForgotPasswordView(authModel: authModel)
            }
            // Full height: the sheet carries a keyboard and a pinned button, and a medium
            // detent that grows as the keyboard rises moves the button mid-tap.
            .presentationDetents([.large])
            .presentationDragIndicator(.visible)
            // Sheets are presented outside this view, so its pin does not reach them.
            .preferredColorScheme(.dark)
        }
        .preferredColorScheme(.dark)
    }
}

#Preview {
    AuthFlowView(
        authModel: .init(authService: .init(config: .init(keychainKey: "preview"))),
        coverWall: .init(apiService: APIService(env: .production))
    )
    .environment(TabRouter())
}
