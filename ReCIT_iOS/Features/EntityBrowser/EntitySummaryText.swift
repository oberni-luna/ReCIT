//
//  EntitySummaryText.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// « Résumé » over the first three lines of a summary, which a tap opens whole in a sheet. Plain
/// text only, with neither the store nor a model: the App Clip draws it too.
struct EntitySummaryText: View {
    private let summary: String

    @State private var showMore: Bool = false

    init(_ summary: String) {
        self.summary = summary
    }

    var body: some View {
        Text(summary)
            .textStyle(.content300)
            .foregroundStyle(.foregroundDefault)
            .lineLimit(3)
            .withLabel(label: String(localized: "entity.summary.label"))
            .onTapGesture {
                showMore = true
            }
            .sheet(isPresented: $showMore) {
                ScrollView {
                    Text(summary)
                        .textStyle(.content400)
                        .foregroundStyle(.foregroundDefault)
                        .padding(.all, .large)
                }
                .presentationDetents([.medium, .large])
            }
    }
}

#Preview {
    List {
        EntitySummaryText("Meursault, employé de bureau à Alger, apprend la mort de sa mère.")
    }
}
