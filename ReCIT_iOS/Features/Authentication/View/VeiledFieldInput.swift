//
//  VeiledFieldInput.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// The box's text input, a `UITextField` for the keyboard's sake: on the return key, a SwiftUI
/// `TextField` always gives the keyboard up before `onSubmit` can hand it to the next field, and
/// the keyboard falls and comes back. Here the next field takes it straight from this one.
///
/// It also shows or hides a password in place, with no second input.
struct VeiledFieldInput: UIViewRepresentable {
    let field: AccountField
    let label: String
    let identifier: String
    let contentType: UITextContentType
    let keyboardType: UIKeyboardType
    let returnKey: UIReturnKeyType
    let isMasked: Bool
    let onReturn: () -> Void

    @Binding var focus: AccountField?
    @Binding var text: String

    func makeCoordinator() -> Coordinator {
        .init(input: self)
    }

    func makeUIView(context: Context) -> UITextField {
        let textField: UITextField = .init()
        textField.delegate = context.coordinator
        textField.addTarget(
            context.coordinator,
            action: #selector(Coordinator.textChanged(_:)),
            for: .editingChanged
        )
        textField.autocorrectionType = .no
        textField.autocapitalizationType = .none
        textField.textColor = .init(DesignSystem.Color.foregroundDefault.color)
        textField.tintColor = .init(DesignSystem.Color.foregroundTinted.color)
        textField.accessibilityLabel = label
        textField.accessibilityIdentifier = identifier
        textField.setContentHuggingPriority(.required, for: .vertical)
        textField.setContentCompressionResistancePriority(.required, for: .vertical)
        textField.setContentCompressionResistancePriority(.defaultLow, for: .horizontal)
        return textField
    }

    func updateUIView(_ textField: UITextField, context: Context) {
        context.coordinator.input = self
        textField.font = DesignSystem.TextStyle.content300.uiFont(for: context.environment.dynamicTypeSize)

        if textField.text != text {
            textField.text = text
        }
        if textField.textContentType != contentType {
            textField.textContentType = contentType
        }
        if textField.keyboardType != keyboardType {
            textField.keyboardType = keyboardType
        }
        if textField.returnKeyType != returnKey {
            textField.returnKeyType = returnKey
        }
        if textField.isSecureTextEntry != isMasked {
            textField.isSecureTextEntry = isMasked
            if textField.isFirstResponder {
                textField.keepHiddenText()
            }
        }

        let hasKeyboard: Bool = textField.isFirstResponder
        if (focus == field && hasKeyboard == false) || (focus == nil && hasKeyboard) {
            context.coordinator.followFocus(textField)
        }
    }
}

extension VeiledFieldInput {
    @MainActor
    final class Coordinator: NSObject, UITextFieldDelegate {
        var input: VeiledFieldInput

        init(input: VeiledFieldInput) {
            self.input = input
        }

        /// Takes the keyboard or gives it up once SwiftUI is done updating. UIKit then asks the
        /// views around for the next responder, and during an update that question makes SwiftUI
        /// update again, without end: the app froze on it.
        func followFocus(_ textField: UITextField) {
            Task { @MainActor [weak self, weak textField] in
                guard let self, let textField else { return }
                if input.focus == input.field, textField.isFirstResponder == false {
                    textField.becomeFirstResponder()
                } else if input.focus == nil, textField.isFirstResponder {
                    // Only when no field is wanted: the next one takes the keyboard by itself, and
                    // giving it up first is what makes it fall.
                    textField.resignFirstResponder()
                }
            }
        }

        @objc func textChanged(_ textField: UITextField) {
            let text: String = textField.text ?? ""
            if input.text != text {
                input.text = text
            }
        }

        func textFieldDidBeginEditing(_ textField: UITextField) {
            textField.keepHiddenText()
            if input.focus != input.field {
                input.focus = input.field
            }
        }

        func textFieldDidEndEditing(_ textField: UITextField) {
            if input.focus == input.field {
                input.focus = nil
            }
        }

        func textFieldShouldReturn(_ textField: UITextField) -> Bool {
            input.onReturn()
            return false
        }
    }
}

private extension UITextField {
    /// iOS empties a hidden password at the first key pressed after it takes the keyboard or is
    /// hidden again. Typing the same text back in uses that up.
    func keepHiddenText() {
        guard isSecureTextEntry, let text, text.isEmpty == false else {
            return
        }
        self.text = nil
        insertText(text)
    }
}

#Preview {
    @Previewable @State var text: String = "secret"
    @Previewable @State var focus: AccountField?

    VeiledFieldInput(
        field: .password,
        label: "Mot de passe",
        identifier: "preview.password",
        contentType: .password,
        keyboardType: .default,
        returnKey: .done,
        isMasked: true,
        onReturn: { focus = nil },
        focus: $focus,
        text: $text
    )
    .padding(.all, .medium)
}
