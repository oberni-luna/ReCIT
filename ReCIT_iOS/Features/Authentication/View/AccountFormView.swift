//
//  AccountFormView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// The fields of both tabs. The address comes and goes between the other two, which stay where
/// they are: picking a tab keeps what is typed and the keyboard.
struct AccountFormView: View {
    /// Where the failure that belongs to no field is, for the screen to scroll to. Each field goes
    /// by its `AccountField`.
    static let formMessageID: String = "formMessage"

    @Bindable var form: AccountFormModel
    @Binding var focus: AccountField?
    let onForgotPassword: () -> Void

    var body: some View {
        VStack(spacing: .medium) {
            VStack(spacing: .sMedium) {
                username

                if form.tab == .createAccount {
                    email
                        .transition(.opacity)
                }

                password
            }

            if let message = form.formMessage {
                Text(message)
                    .textStyle(.content200)
                    .foregroundStyle(VeiledField.errorColor)
                    .multilineTextAlignment(.center)
                    .accessibilityIdentifier(AccessibilityID.failure)
                    .id(Self.formMessageID)
            }

            switch form.tab {
            case .createAccount:
                Text("auth.signup.footnote")
                    .textStyle(.footnote200)
                    .foregroundStyle(.foregroundSecondary)
                    .tint(.foregroundTinted)
                    .multilineTextAlignment(.center)
                    .transition(.opacity)
            case .signIn:
                Button(action: onForgotPassword) {
                    Text("login.button.forgot_password")
                        .textStyle(.action200)
                        .foregroundStyle(.foregroundTinted)
                        .padding(.all, .small)
                        .contentShape(.rect)
                }
                .accessibilityIdentifier(AccessibilityID.forgotPassword)
                .transition(.opacity)
            }
        }
        // A message appearing pushes everything under it down in one movement.
        .animation(.snappy(duration: 0.2), value: messages)
        .task(id: AvailabilityQuery(text: form.username, tab: form.tab)) { await form.checkUsername() }
        .task(id: AvailabilityQuery(text: form.email, tab: form.tab)) { await form.checkEmail() }
    }

    /// Which fields have something to say, and whether the form does.
    private var messages: [Bool] {
        [
            form.message(for: .username) != nil,
            form.message(for: .email) != nil,
            form.message(for: .password) != nil,
            form.formMessage != nil
        ]
    }

    private var username: some View {
        VeiledField(
            "login.username",
            field: .username,
            contentType: .username,
            identifier: AccessibilityID.username,
            text: $form.username,
            focus: $focus
        )
        .status(isChecking: form.isChecking(.username), message: form.message(for: .username))
        .onReturn(.next, action: goToNextField)
        .id(AccountField.username)
    }

    private var email: some View {
        VeiledField(
            "signup.email",
            field: .email,
            contentType: .emailAddress,
            identifier: AccessibilityID.email,
            text: $form.email,
            focus: $focus
        )
        .keyboard(.emailAddress)
        .status(isChecking: form.isChecking(.email), message: form.message(for: .email))
        .onReturn(.next, action: goToNextField)
        .id(AccountField.email)
    }

    private var password: some View {
        VeiledField(
            "login.password",
            field: .password,
            contentType: form.tab == .createAccount ? .newPassword : .password,
            identifier: AccessibilityID.password,
            text: $form.password,
            focus: $focus
        )
        .secure()
        .status(isChecking: false, message: form.message(for: .password))
        .onReturn(.done, action: goToNextField)
        .id(AccountField.password)
    }

    private func goToNextField() {
        focus = focus?.next(in: form.tab)
    }
}

private extension AccountFormView {
    /// What a live check is about: asked again when the text changes, or the tab.
    struct AvailabilityQuery: Hashable {
        let text: String
        let tab: AccountTab
    }

    enum AccessibilityID {
        static let username: String = "auth.account.username"
        static let email: String = "auth.account.email"
        static let password: String = "auth.account.password"
        static let failure: String = "e2e.login.failure"
        static let forgotPassword: String = "auth.signIn.forgotPassword"
    }
}

#Preview {
    @Previewable @State var form: AccountFormModel = .init(
        authModel: .init(authService: .init(config: .init(keychainKey: "preview")))
    )
    @Previewable @State var focus: AccountField?

    AccountFormView(form: form, focus: $focus) { }
        .padding(.all, .medium)
        .background(.backgroundTinted)
        .preferredColorScheme(.dark)
}
