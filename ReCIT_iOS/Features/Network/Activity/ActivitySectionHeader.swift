//
//  ActivitySectionHeader.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftUI

/// The head of a section of Activité: its title, and what acts on the section at the trailing
/// edge — « Tout voir », or the palmarès' toggle.
struct ActivitySectionHeader<Trailing: View>: View {
    private let title: LocalizedStringKey
    private let trailing: Trailing

    init(
        _ title: LocalizedStringKey,
        @ViewBuilder trailing: () -> Trailing
    ) {
        self.title = title
        self.trailing = trailing()
    }

    var body: some View {
        HStack(alignment: .firstTextBaseline) {
            Text(title)
                .textStyle(.title50)
                .foregroundStyle(.foregroundDefault)
                .accessibilityAddTraits(.isHeader)

            Spacer()

            trailing
                .textStyle(.action200)
        }
    }
}

#Preview {
    ActivitySectionHeader("activity.latest.title") {
        Button("inventory.search.see_all") { }
            .foregroundStyle(.foregroundTinted)
    }
    .padding()
}
