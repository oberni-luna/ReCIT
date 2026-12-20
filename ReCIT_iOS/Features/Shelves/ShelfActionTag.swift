//
//  ShelfActionTag.swift
//  ReCIT_iOS
//
//  One action on the empty shelf, written on a paper tag resting on the plank: a glyph and a
//  title on the first line, a few words of how on the second. It is the shelf's own kind of
//  button — the same paper as an étagère's name tag, so the empty card reads as a shelf
//  waiting for books rather than a form with buttons pasted on it.
//
//  The whole tag is the target and nothing around it.
//

import SwiftUI

struct ShelfActionTag: View {
    /// What the press does, on the first line.
    let title: LocalizedStringResource
    /// How, in a few words, on the second.
    let detail: LocalizedStringResource
    let systemImage: String
    let accessibilityIdentifier: String
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            VStack(spacing: .xSmall) {
                Label {
                    Text(title)
                        .textStyle(.content400Bold)
                        .lineLimit(1)
                        .minimumScaleFactor(0.8)
                } icon: {
                    Image(systemName: systemImage)
                }
                .foregroundStyle(ShelfPalette.labelInk)

                Text(detail)
                    .textStyle(.footnote200)
                    .foregroundStyle(ShelfPalette.labelInk)
                    .lineLimit(2)
                    .multilineTextAlignment(.center)
                    .accessibilityHidden(true)
            }
            .padding(.horizontal, .medium)
            .padding(.vertical, .sMedium)
            .shelfPaper(text: String(localized: title))
        }
        .buttonStyle(.plain)
        .accessibilityHint(Text(detail))
        .accessibilityIdentifier(accessibilityIdentifier)
    }
}
