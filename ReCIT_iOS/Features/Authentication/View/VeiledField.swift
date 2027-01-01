//
//  VeiledField.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// A field of the account form, standing on the wall of covers: its label inside the box, black
/// laid over the green, a pale outline that lights up with the keyboard and turns coral on an
/// error, which is said under the box.
struct VeiledField: View {
    /// Lighter than `foregroundError`, which does not read on the green (2.3:1).
    static let errorColor: Color = .init("color/red/200")

    let label: LocalizedStringResource
    let field: AccountField
    let contentType: UITextContentType
    let identifier: String

    private var keyboardType: UIKeyboardType = .default
    private var isSecure: Bool = false
    private var isChecking: Bool = false
    private var message: LocalizedStringResource?

    private var returnKey: UIReturnKeyType = .default
    private var onReturn: () -> Void = { }

    @State private var isRevealed: Bool = false

    @Binding private var focus: AccountField?
    @Binding private var text: String

    private var isFocused: Bool {
        focus == field
    }

    private var outline: Color {
        if message != nil {
            return Self.errorColor
        }
        return DesignSystem.Color.foregroundTinted.color.opacity(isFocused ? 1 : 0.5)
    }

    private var outlineWidth: CGFloat {
        isFocused || message != nil ? 2 : 1
    }

    var body: some View {
        VStack(alignment: .leading, spacing: .xSmall) {
            box

            if let message {
                Text(message)
                    .textStyle(.footnote200)
                    .foregroundStyle(Self.errorColor)
                    .padding(.horizontal, .sMedium)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .transition(.opacity)
            }
        }
        // One block: its box, label and text take their places from it, so whatever moves the
        // field moves them together.
        .geometryGroup()
    }

    private var box: some View {
        VStack(alignment: .leading, spacing: Layout.labelSpacing) {
            HStack(spacing: .small) {
                Text(label)
                    .textStyle(.footnote200)
                    .foregroundStyle(isFocused ? .foregroundTinted : .foregroundSecondary)
                    .accessibilityHidden(true)

                if isChecking {
                    ProgressView()
                        .controlSize(.mini)
                }
            }

            HStack(spacing: .small) {
                VeiledFieldInput(
                    field: field,
                    label: String(localized: label),
                    identifier: identifier,
                    contentType: contentType,
                    keyboardType: keyboardType,
                    returnKey: returnKey,
                    isMasked: isSecure && isRevealed == false,
                    onReturn: onReturn,
                    focus: $focus,
                    text: $text
                )

                if isSecure {
                    Button {
                        isRevealed.toggle()
                    } label: {
                        Text(isRevealed ? "auth.password.hide" : "auth.password.reveal")
                            .textStyle(.action200)
                            .foregroundStyle(.foregroundTinted)
                            .padding(.vertical, .small)
                            .contentShape(.rect)
                    }
                    .padding(.vertical, -DesignSystem.Spacing.small.rawValue)
                    .accessibilityLabel(
                        isRevealed ? "auth.password.hide.accessibility" : "auth.password.reveal.accessibility"
                    )
                    .accessibilityIdentifier(AccessibilityID.reveal)
                }
            }
        }
        .padding(.all, .sMedium)
        .background(Color.black.opacity(Layout.veilOpacity), in: .rect(cornerRadius: Layout.cornerRadius))
        .overlay {
            RoundedRectangle(cornerRadius: Layout.cornerRadius)
                .strokeBorder(outline, lineWidth: outlineWidth)
        }
        // The whole box takes the touch, label included.
        .contentShape(.rect)
        .onTapGesture { focus = field }
    }

    init(
        _ label: LocalizedStringResource,
        field: AccountField,
        contentType: UITextContentType,
        identifier: String,
        text: Binding<String>,
        focus: Binding<AccountField?>
    ) {
        self.label = label
        self.field = field
        self.contentType = contentType
        self.identifier = identifier
        _focus = focus
        _text = text
    }
}

extension VeiledField {
    /// Dots in place of the text, and a button that shows it.
    func secure() -> Self {
        var copy: Self = self
        copy.isSecure = true
        return copy
    }

    func keyboard(_ keyboardType: UIKeyboardType) -> Self {
        var copy: Self = self
        copy.keyboardType = keyboardType
        return copy
    }

    /// What the keyboard's return key says and does. It leaves the keyboard up: `action` moves the
    /// focus.
    func onReturn(_ returnKey: UIReturnKeyType, action: @escaping () -> Void) -> Self {
        var copy: Self = self
        copy.returnKey = returnKey
        copy.onReturn = action
        return copy
    }

    /// Whether a live check is out, and what is wrong with the field.
    func status(isChecking: Bool, message: LocalizedStringResource?) -> Self {
        var copy: Self = self
        copy.isChecking = isChecking
        copy.message = message
        return copy
    }
}

private extension VeiledField {
    /// Read off the « S2 » mockup: no token has these values.
    enum Layout {
        static let veilOpacity: Double = 0.35
        static let cornerRadius: CGFloat = 18
        static let labelSpacing: CGFloat = 6
    }

    enum AccessibilityID {
        static let reveal: String = "auth.password.reveal"
    }
}

#Preview {
    @Previewable @State var text: String = "alix"
    @Previewable @State var focus: AccountField?

    VStack(spacing: .sMedium) {
        VeiledField(
            "login.username",
            field: .username,
            contentType: .username,
            identifier: "preview.username",
            text: $text,
            focus: $focus
        )
        .status(isChecking: false, message: AuthFailure.usernameTaken.message)

        VeiledField(
            "login.password",
            field: .password,
            contentType: .password,
            identifier: "preview.password",
            text: $text,
            focus: $focus
        )
        .secure()
    }
    .padding(.all, .medium)
    .background(.backgroundTinted)
    .preferredColorScheme(.dark)
}
