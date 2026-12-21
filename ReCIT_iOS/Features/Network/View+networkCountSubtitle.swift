//
//  View+networkCountSubtitle.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import SwiftUI

extension View {
    /// Puts the books and lists of my network under the navigation title, from iOS 26. Before,
    /// `NetworkCountFooter` closes the list with the same line.
    func networkCountSubtitle() -> some View {
        modifier(NetworkCountSubtitle())
    }
}

private struct NetworkCountSubtitle: ViewModifier {
    @Environment(UserModel.self) private var userModel: UserModel

    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            NetworkCountReader(myUser: userModel.myUser) { text in
                content.navigationSubtitle(text ?? Text(verbatim: ""))
            }
        } else {
            content
        }
    }
}
