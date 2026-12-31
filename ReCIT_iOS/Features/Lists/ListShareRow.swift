//
//  ListShareRow.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 16/11/2026.
//

import SwiftData
import SwiftUI

/// « Partager » on the selected element: the link opens the book, or in a list of authors the list
/// on this element, with the element's title as subject. Absent on a list of mine visible to me
/// alone, and on an element the server has not created yet.
struct ListShareRow: View {
    let item: EntityListItem
    let list: EntityList
    let isMine: Bool

    @Environment(UserModel.self) private var userModel: UserModel

    var body: some View {
        if list.isShareable(isMine: isMine) {
            ListElementReader(uri: item.uri, listType: list.type) { entity in
                DeepLinkShareLink(item.shareLink(in: list, sentBy: userModel.myUser), subject: entity?.title ?? "")
                    .labelStyle(.titleOnly)
                    .textStyle(.action300)
                    .foregroundStyle(.foregroundTinted)
                    .accessibilityIdentifier(AccessibilityID.share)
            }
        }
    }
}

private extension ListShareRow {
    enum AccessibilityID {
        static let share: String = "e2e.listElement.share"
    }
}

#Preview {
    let list: EntityList = .mock(id: "88b00676d608d9d53c5974fd9bc1009a", visibility: [.friends])
    let item: EntityListItem = .init(
        _id: "88b00676d608d9d53c5974fd9bc8a871",
        uri: "wd:Q25338",
        ordinal: "1",
        created: .now,
        itemType: .work
    )
    DesignSystem.FormList {
        Section {
            ListShareRow(item: item, list: list, isMine: true)
        }
    }
    .environment(UserModel(apiService: APIService(env: .production)))
    .modelContainer(for: [Work.self, Author.self], inMemory: true)
}
