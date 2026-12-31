//
//  DeepLink+Book.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension DeepLink {
    /// The link to a book that says who sends it: the one link of a Fiche livre, an Œuvre or a
    /// list's book, whichever way it is handed over.
    /// - Parameters:
    ///   - uri: The uri of the edition or the work.
    ///   - sender: My user; `nil` while unknown, and the link names nobody.
    ///   - copy: My copy of the edition, if I have one. Named by the link only when it can be
    ///     borrowed (`InventoryItem.isBorrowable(from:)`).
    static func book(
        uri: String,
        sentBy sender: User?,
        copy: InventoryItem? = nil
    ) -> DeepLink {
        let borrowableCopy: InventoryItem? = copy.flatMap { $0.isBorrowable(from: sender) ? $0 : nil }
        return .entity(uri: uri, sentBy: sender?.username, copyId: borrowableCopy?._id)
    }
}
