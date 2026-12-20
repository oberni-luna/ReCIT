//
//  ShelfEmptyStateCaption.swift
//  ReCIT_iOS
//
//  The two lines above the empty shelf: the step the user is at, then one sentence saying
//  what the tag on the plank is for. Written on the screen rather than on paper — the paper
//  is kept for what can be pressed.
//

import SwiftUI

struct ShelfEmptyStateCaption: View {
    var body: some View {
        VStack(spacing: .xSmall) {
            Text("shelf.empty.sort.heading")
                .textStyle(.content400Bold)
                .foregroundStyle(.foregroundDefault)
                .accessibilityAddTraits(.isHeader)
            Text("shelf.empty.sort.body")
                .textStyle(.content300)
                .foregroundStyle(.foregroundSecondary)
        }
        .multilineTextAlignment(.center)
    }
}
