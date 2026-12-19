//
//  ActivityInvitationSection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// Activité for a reader with no friend and no group: the paper tag of « Chez mes amis », alone.
struct ActivityInvitationSection: View {
    let onInvite: () -> Void

    var body: some View {
        Section {
            SearchFriendsInvitationTag(onTap: onInvite)
                .frame(maxWidth: .infinity)
                .padding(.vertical, .large)
                .listRowBackground(Color.clear)
                .listRowSeparator(.hidden)
        }
    }
}

#Preview {
    List {
        ActivityInvitationSection { }
    }
    .applyListBackground(.backgroundDefault)
}
