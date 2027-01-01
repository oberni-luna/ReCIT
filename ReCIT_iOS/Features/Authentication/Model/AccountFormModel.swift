//
//  AccountFormModel.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import Foundation

/// What is typed in the account form, and what is wrong with it. One form for both tabs: a name
/// and a password already typed stay there when the other tab is picked.
@MainActor
@Observable
final class AccountFormModel {
    /// How long a field stays quiet before inventaire.io is asked about it: the availability
    /// endpoints allow one request a second.
    private static let checkDelay: Duration = .milliseconds(600)

    var username: String = "" {
        didSet { textChanged(from: oldValue, to: username) }
    }
    var email: String = "" {
        didSet { textChanged(from: oldValue, to: email) }
    }
    var password: String = "" {
        didSet { textChanged(from: oldValue, to: password) }
    }
    var tab: AccountTab = .signIn {
        didSet {
            if oldValue != tab {
                clearFailure()
            }
        }
    }

    private(set) var failure: AuthFailure?

    private let authModel: AuthModel
    /// Moves each time the failure is cleared: an answer to what was sent before is dropped.
    private var attempt: Int = 0
    private var usernameCheck: FieldAvailability = .init(field: .username)
    private var emailCheck: FieldAvailability = .init(field: .email)

    /// The failure that belongs to no field, said under all of them.
    var formMessage: LocalizedStringResource? {
        guard let failure else { return nil }
        return tab == .signIn || failure.signupField == nil ? failure.message : nil
    }

    /// The field the failure is said under, or `nil` when it is said under all of them.
    var failedField: AccountField? {
        guard tab == .createAccount else { return nil }
        return switch failure?.signupField {
        case .username: .username
        case .email: .email
        case .password: .password
        case nil: nil
        }
    }

    /// Only what is known to be wrong holds the button back, never a check that did not come back.
    var canSubmit: Bool {
        switch tab {
        case .signIn:
            username.isEmpty == false
        case .createAccount:
            usernameCheck.isFilled
                && usernameCheck.isRefused == false
                && emailCheck.isFilled
                && emailCheck.isRefused == false
                && password.isEmpty == false
        }
    }

    init(authModel: AuthModel) {
        self.authModel = authModel
    }

    /// What goes under a field: the submission's verdict when it names this one, else the live
    /// check's. Nothing when signing in, where the server does not say which field was wrong.
    func message(for field: AccountField) -> LocalizedStringResource? {
        guard tab == .createAccount else { return nil }
        switch field {
        case .username:
            return failure?.signupField == .username ? failure?.message : usernameCheck.message
        case .email:
            return failure?.signupField == .email ? failure?.message : emailCheck.message
        case .password:
            return failure?.signupField == .password ? failure?.message : nil
        }
    }

    func isChecking(_ field: AccountField) -> Bool {
        guard tab == .createAccount else { return false }
        return switch field {
        case .username: usernameCheck.state == .checking
        case .email: emailCheck.state == .checking
        case .password: false
        }
    }

    /// Asks inventaire.io about the name once typing pauses. Only when creating an account.
    func checkUsername() async {
        usernameCheck.edited(to: username)
        guard
            tab == .createAccount,
            let query = usernameCheck.pendingQuery,
            await pause()
        else {
            return
        }
        let outcome: FieldAvailability.Outcome = await authModel.usernameAvailability(query)
        // Cancelled by a tab change, the check has no answer: it is asked again on the way back.
        guard Task.isCancelled == false else { return }
        usernameCheck.apply(outcome, for: query)
    }

    /// Asks inventaire.io about the address once typing pauses. Only when creating an account.
    func checkEmail() async {
        emailCheck.edited(to: email)
        guard
            tab == .createAccount,
            let query = emailCheck.pendingQuery,
            await pause()
        else {
            return
        }
        let outcome: FieldAvailability.Outcome = await authModel.emailAvailability(query)
        guard Task.isCancelled == false else { return }
        emailCheck.apply(outcome, for: query)
    }

    /// The failure is kept only if nothing was typed, and no tab picked, while it was on its way.
    func submit() async {
        let attempt: Int = attempt
        do throws(AuthFailure) {
            switch tab {
            case .signIn:
                try await authModel.login(username: username, password: password)
            case .createAccount:
                try await authModel.signUp(username: username, email: email, password: password)
            }
            failure = nil
        } catch {
            if attempt == self.attempt {
                failure = error
            }
        }
    }

    /// Forgets the last failure, the one still on its way included.
    func clearFailure() {
        attempt += 1
        failure = nil
    }

    /// Waits for typing to pause. `false` when more was typed meanwhile.
    private func pause() async -> Bool {
        do {
            try await Task.sleep(for: Self.checkDelay)
            return true
        } catch {
            return false
        }
    }

    private func textChanged(from oldText: String, to text: String) {
        if oldText != text {
            clearFailure()
        }
    }
}
