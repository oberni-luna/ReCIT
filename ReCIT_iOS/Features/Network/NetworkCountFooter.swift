//
//  NetworkCountFooter.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import SwiftUI

/// The books and lists of my network, as the last row of Réseau's list, centred, on no cell.
/// Below iOS 26 only: there, the navigation bar has no subtitle to carry it.
struct NetworkCountFooter: View {
    @Environment(UserModel.self) private var userModel: UserModel

    var body: some View {
        NetworkCountReader(myUser: userModel.myUser) { text in
            if let text {
                Section {
                    text
                        .textStyle(.content200)
                        .foregroundStyle(.foregroundSecondary)
                        .multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity)
                }
                .listRowBackground(Color.clear)
                .listRowSeparator(.hidden)
            }
        }
    }
}

#Preview(traits: .modifier(ActivityPreviewStore())) {
    List {
        NetworkCountFooter()
    }
}
