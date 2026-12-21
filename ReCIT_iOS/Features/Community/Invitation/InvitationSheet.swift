//
//  InvitationSheet.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import LBSnackBar
import SwiftData
import SwiftUI

/// The Feuille d'invitation: what a reader's Lien d'invitation shows over their profile. Their
/// picture, who invites me, what friendship gives, and « Ajouter à mes ami·es ». No other button:
/// a swipe down closes it and sends nothing. As tall as what it holds.
struct InvitationSheet: View {
    private let user: User

    @State private var contentHeight: CGFloat = 0

    @Environment(\.dismiss) private var dismiss: DismissAction
    @Environment(\.modelContext) private var modelContext: ModelContext
    @Environment(\.snackBar) private var snackBar: SnackBarAction
    @Environment(UserModel.self) private var userModel: UserModel

    init(_ user: User) {
        self.user = user
    }

    var body: some View {
        VStack(spacing: .medium) {
            AvatarThumbnail(
                .reader(username: user.username),
                imageUrl: user.avatarURLValue,
                side: Metrics.photoSide
            )

            Text("invitation.title \(user.username)")
                .textStyle(.title50)
                .foregroundStyle(.foregroundDefault)
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)

            Text("invitation.message")
                .textStyle(.content300)
                .foregroundStyle(.foregroundSecondary)
                .multilineTextAlignment(.center)

            Button {
                befriend()
            } label: {
                Text("invitation.add")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.primary())
            .accessibilityIdentifier(AccessibilityID.add)
        }
        .padding(.horizontal, .large)
        .padding(.top, .xLarge)
        .padding(.bottom, .medium)
        .fixedSize(horizontal: false, vertical: true)
        .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height in
            contentHeight = height
        }
        .frame(maxHeight: .infinity, alignment: .top)
        .presentationDetents([.height(contentHeight)])
        .presentationDragIndicator(.visible)
        .presentationBackground(DesignSystem.Color.backgroundDefault.color)
        .accessibilityIdentifier(AccessibilityID.sheet)
    }

    /// Asks for the friendship, or accepts theirs: inventaire.io makes it either way, and the
    /// acceptance also syncs their books. Both optimistic, so the profile behind already says so.
    private func befriend() {
        switch user.relation {
        case .none:
            userModel.requestRelation(with: user, modelContext: modelContext)
        case .requestReceived:
            InvitationAnswer(userModel: userModel, modelContext: modelContext, snackBar: snackBar)
                .accept(user)
        case .friend, .requestSent:
            break
        }
        dismiss()
    }
}

private extension InvitationSheet {
    enum Metrics {
        static let photoSide: CGFloat = 96
    }

    enum AccessibilityID {
        static let sheet: String = "e2e.invitation.sheet"
        static let add: String = "e2e.invitation.add"
    }
}

#Preview("Sans relation") {
    Color.clear
        .sheet(isPresented: .constant(true)) {
            InvitationSheet(.mock(username: "Olivier"))
                .environment(UserModel(apiService: APIService(env: .production)))
        }
}

#Preview("Demande reçue") {
    Color.clear
        .sheet(isPresented: .constant(true)) {
            InvitationSheet(.mock(username: "Olivier", relation: .requestReceived))
                .environment(UserModel(apiService: APIService(env: .production)))
        }
}
