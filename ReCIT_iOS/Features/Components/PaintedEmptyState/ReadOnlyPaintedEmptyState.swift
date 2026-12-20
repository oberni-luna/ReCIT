//
//  ReadOnlyPaintedEmptyState.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftData
import SwiftUI

/// The painted empty state of an étagère or a list someone else made: the same painting and title
/// as on mine, no button, and a sentence naming its maker as the app shows them, their username.
struct ReadOnlyPaintedEmptyState: View {
    private let painting: EmptyStatePainting
    private let title: LocalizedStringResource
    private let collection: ReadOnlyEmptyCollection

    @Query private var owners: [User]

    init(
        _ painting: EmptyStatePainting,
        title: LocalizedStringResource,
        collection: ReadOnlyEmptyCollection,
        ownerId: String?
    ) {
        self.painting = painting
        self.title = title
        self.collection = collection
        let ownerId: String = ownerId ?? ""
        _owners = Query(filter: #Predicate { $0._id == ownerId })
    }

    var body: some View {
        PaintedEmptyStatePage(
            PaintedEmptyStateView(
                painting,
                title: title,
                message: collection.message(ownerName: owners.first?.username)
            )
        )
    }
}

#Preview {
    ReadOnlyPaintedEmptyState(
        .sunbeams,
        title: "shelf.detail.empty",
        collection: .shelf,
        ownerId: nil
    )
}
