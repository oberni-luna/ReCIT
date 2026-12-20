//
//  KeyboardVisibilityModifier.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import SwiftUI

/// Keeps `isShown` in step with the software keyboard, changed with the keyboard's own animation
/// so whatever reads it moves with the keys.
struct KeyboardVisibilityModifier: ViewModifier {
    @Binding var isShown: Bool

    func body(content: Content) -> some View {
        content
            .task {
                for await _ in NotificationCenter.default.notifications(
                    named: UIResponder.keyboardWillShowNotification
                ) {
                    withAnimation(.easeInOut(duration: 0.25)) {
                        isShown = true
                    }
                }
            }
            .task {
                for await _ in NotificationCenter.default.notifications(
                    named: UIResponder.keyboardWillHideNotification
                ) {
                    withAnimation(.easeInOut(duration: 0.25)) {
                        isShown = false
                    }
                }
            }
    }
}

extension View {
    /// Sets `isShown` while the software keyboard is on screen.
    func keyboardVisibility(_ isShown: Binding<Bool>) -> some View {
        modifier(KeyboardVisibilityModifier(isShown: isShown))
    }
}
