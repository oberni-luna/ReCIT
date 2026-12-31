//
//  LoginView.swift
//  ReCIT_iOS
//
//  « Se connecter » : a lead sentence saying whose account this is, two fields, and the way in.
//
//  It is no longer the app's root — `WelcomeView` is — so it has a navigation bar and a back
//  chevron, and it no longer carries the branding block that used to stand in for a welcome
//  screen. What it keeps is the note under the fields: a sign-in failure belongs to neither
//  field on its own, so it is written once under both rather than attributed to a guess.
//
//  "Créer un compte" **replaces** the stack rather than pushing onto it. From here it is a
//  change of mind, not a step forward, and pushing would let a user build accueil → connexion →
//  création → connexion without ever going back.
//
//  « Mot de passe oublié ? » is neither: it opens as a **sheet** `AuthFlowView` owns (issue 0059).
//  Asking for a link is an errand that interrupts signing in and hands the screen straight back,
//  so it never touches the stack at all — a pull down is the way out, and what is behind it is
//  the half-filled form it was called from.
//
//  The message shown on failure is always ours. `AuthFailure.message` is a catalogue resource in
//  every branch, so the English prose inventaire.io writes in its `message` field has no path to
//  this screen — see the suite on that type.
//
//  **The screen stands on the welcome screen's green** (`278:2`). It is the same doorstep seen
//  from one step further in, and a white form arriving over the wall of covers reads as another
//  app's screen borrowed for the occasion. The green is `backgroundTinted`, and it is the dark
//  value of that token — `AuthFlowView` pins the appearance for this screen as it does for the
//  welcome screen, so every token here resolves dark and the primary button comes out cream
//  without anything being said about it. The navigation bar is painted the same green rather
//  than left to its default material, which would lay a grey pane across the top of it, and the
//  green is drawn behind every safe area — the keyboard included, or its translucency shows the
//  window's black through it.
//
//  The bottom bar's own top edge is **faded in** (`AuthActionsBackground`) rather than drawn as a
//  line the form disappears behind.
//
//  What does *not* follow into the dark is the inside of the fields: `AuthField(isOnTinted:)`
//  pins its box back to the light appearance, so the paper stays white and the ink stays dark.
//
//  See PRD 0010, issues 0056, 0058 and 0059, and the `Se connecter` frames in the Figma library.
//

import SwiftUI

struct LoginView: View {
    let authModel: AuthModel
    var copy: AuthScreenCopy = .signIn
    var alternative: AuthAlternative?
    /// What « Mot de passe oublié ? » does; without it, the screen does not offer it.
    var onForgotPassword: (() -> Void)?

    @State private var username: String = ""
    @State private var password: String = ""
    @State private var failure: AuthFailure?

    var body: some View {
        // One arrangement, deliberately. The form scrolls when it does not fit and sits still
        // when it does, and the actions stay pinned either way.
        //
        // **Not `ViewThatFits`**, which the onboarding screens use for the problem that looks
        // like this one. On a screen with a keyboard it is a focus bug: raising the keyboard
        // shrinks the available height, `ViewThatFits` picks a different branch, and the
        // `TextField` is rebuilt at a different place in the view tree. SwiftUI reads that as a
        // different view, drops the focus and dismisses the keyboard — which made the username
        // field impossible to type into at all. The onboarding screens are safe because nothing
        // on them raises a keyboard.
        ScrollViewReader { proxy in
            ScrollView {
                form
            }
            // Under a raised keyboard the bar may stand over it: a failure is brought into sight.
            .onChange(of: failure) {
                withAnimation { proxy.scrollTo(AccessibilityID.failure) }
            }
        }
        .safeAreaInset(edge: .bottom, spacing: .zero) {
            actionsBar
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        // Behind the keyboard too. `background(_:ignoresSafeAreaEdges:)` ignores the *container*
        // safe area and stops at the keyboard's, which left the window's own black showing
        // through a raised keyboard — visible, because the keyboard is translucent.
        .background {
            DesignSystem.Color.backgroundTinted.color
                .ignoresSafeArea()
        }
        .navigationTitle(Text("login.button.signin"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(DesignSystem.Color.backgroundTinted.color, for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
    }

    private var form: some View {
        VStack(alignment: .leading, spacing: .large) {
            AuthLead(copy)

            AuthField(
                label: "login.username",
                contentType: .username,
                isSecure: false,
                isOnTinted: true,
                text: $username
            )

            AuthField(
                label: "login.password",
                contentType: .password,
                isSecure: true,
                isOnTinted: true,
                text: $password
            )

            if let failure {
                Text(failure.message)
                    .textStyle(.content300)
                    .foregroundStyle(.foregroundError)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    // Read back by the end-to-end scenario when the session never opens, so its
                    // report carries what the screen actually said instead of "rien ne s'est
                    // passé".
                    .accessibilityIdentifier(AccessibilityID.failure)
                    .id(AccessibilityID.failure)
            }

            // Under the password box, where somebody who has just failed to remember one is
            // already looking — and not in the bar below, which is where the two doors out of
            // this screen live and where a third choice would dilute both.
            if let onForgotPassword {
                Button(action: onForgotPassword) {
                    Text("login.button.forgot_password")
                        .textStyle(.action200)
                        .foregroundStyle(.foregroundTinted)
                }
                .accessibilityIdentifier(AccessibilityID.forgotPassword)
            }

            Spacer(minLength: .zero)
        }
        // Held to a readable column, centred, on a screen wider than a phone.
        .readableWidth()
        .padding(.horizontal, .medium)
        .padding(.vertical, .large)
    }

    private var actionsBar: some View {
        AuthActionsBar(
            copy: copy,
            alternative: alternative,
            // Held back until there is a name to sign in with, the way the create-account button is
            // held back. An empty form pressing a live button only ever earns a round trip and a
            // refusal — and inventaire.io rate-limits sign-ins, so that refusal is not free.
            canSubmit: username.isEmpty == false,
            submitIdentifier: AccessibilityID.submit,
            onSubmit: signIn
        )
    }

    private func signIn() async {
        do {
            try await authModel.login(username: username, password: password)
            failure = nil
        } catch {
            failure = error
        }
    }
}

private extension LoginView {
    enum AccessibilityID {
        static let submit: String = "e2e.login.submit"
        static let failure: String = "e2e.login.failure"
        static let forgotPassword: String = "auth.signIn.forgotPassword"
    }
}

#Preview {
    NavigationStack {
        LoginView(
            authModel: .init(authService: .init(config: .init(keychainKey: "preview"))),
            onForgotPassword: { }
        )
    }
    // As `AuthFlowView` pins it: this screen is green in both system appearances.
    .preferredColorScheme(.dark)
}
