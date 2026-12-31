//
//  EntityAuthorLabel.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// An author's round photo and their name. Plain values only, with neither the store nor a model:
/// the App Clip draws it too.
struct EntityAuthorLabel: View {
    private let name: String
    private let imageUrl: String?

    init(_ name: String, imageUrl: String?) {
        self.name = name
        self.imageUrl = imageUrl
    }

    var body: some View {
        HStack(alignment: .center, spacing: .small) {
            CellThumbnail(imageUrl: imageUrl, cornerRadius: .full)

            Text(name)
                .textStyle(.content400Bold)
                .multilineTextAlignment(.leading)
        }
    }
}

#Preview {
    List {
        EntityAuthorLabel("Albert Camus", imageUrl: nil)
    }
}
