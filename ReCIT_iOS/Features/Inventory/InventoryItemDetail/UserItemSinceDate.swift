//
//  UserItemSinceDate.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 02/01/2027.
//

import SwiftUI

/// Since when a reader has had their copy, on one line.
struct UserItemSinceDate: View {
    let date: Date

    var body: some View {
        Text("inventory.item.since_date \(date.formatted(date: .abbreviated, time: .omitted))")
            .textStyle(.content300)
            .foregroundStyle(.foregroundSecondary)
            .lineLimit(1)
    }
}

#Preview {
    UserItemSinceDate(date: .now)
}
