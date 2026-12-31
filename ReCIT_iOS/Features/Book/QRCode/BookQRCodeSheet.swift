//
//  BookQRCodeSheet.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

/// The « QR code » sheet: a book's link for the person facing me to scan. As tall as what it
/// holds, and scrolling once the screen is not tall enough for it.
struct BookQRCodeSheet: View {
    private let book: BookQRCode

    @State private var height: CGFloat?

    @Environment(\.dismiss) private var dismiss: DismissAction
    @Environment(\.displayScale) private var displayScale: CGFloat

    init(_ book: BookQRCode) {
        self.book = book
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: .large) {
                    Text(book.title)
                        .textStyle(.title50)
                        .foregroundStyle(.foregroundDefault)

                    QRCodeView(book.code, label: Text("book.qr_code.label \(book.title)"))
                        .containerRelativeFrame(.horizontal) { width, _ in
                            book.code.side(
                                codeSide: Metrics.codeSide,
                                availableSide: width,
                                displayScale: displayScale
                            )
                        }
                        .accessibilityIdentifier(AccessibilityID.code)

                    Text("book.qr_code.hint")
                        .textStyle(.content300)
                        .foregroundStyle(.foregroundSecondary)
                }
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.vertical, .large)
            }
            .contentMargins(.horizontal, DesignSystem.Spacing.large.rawValue, for: .scrollContent)
            .scrollBounceBehavior(.basedOnSize)
            .onScrollGeometryChange(for: CGFloat.self) { geometry in
                geometry.contentSize.height + geometry.contentInsets.top
            } action: { _, contentHeight in
                height = contentHeight
            }
            .background(.backgroundDefault)
            .navigationTitle("book.qr_code.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("action.close", systemImage: "xmark") {
                        dismiss()
                    }
                    .accessibilityIdentifier(AccessibilityID.close)
                }
            }
        }
        .presentationDetents([height.map { .height($0) } ?? .medium])
    }
}

private extension BookQRCodeSheet {
    enum Metrics {
        static let codeSide: CGFloat = 240
    }

    enum AccessibilityID {
        static let code: String = "e2e.bookQRCode.code"
        static let close: String = "e2e.bookQRCode.close"
    }
}

#Preview {
    if let book: BookQRCode = .init(link: .entity(uri: "isbn:9782070612758"), title: "Le Petit Prince") {
        BookQRCodeSheet(book)
    }
}
