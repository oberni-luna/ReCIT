//
//  EntityListItem+Sharing.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension EntityListItem {
    /// What « Partager » sends for the element: its book in a list of works, else the list opened
    /// on it. An element or a list inventaire.io has not created yet keeps the list's link, which
    /// has no URL, so that nothing is offered.
    /// - Parameters:
    ///   - list: The list holding the element.
    ///   - sender: My user; `nil` while unknown.
    func shareLink(
        in list: EntityList,
        sentBy sender: User?
    ) -> DeepLink {
        let elementLink: DeepLink = .list(id: list._id, elementId: _id)
        guard list.type == .work, elementLink.url != nil else { return elementLink }
        return .book(uri: uri, sentBy: sender)
    }
}
