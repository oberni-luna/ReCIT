//
//  AuthWallView.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 01/01/2027.
//

import SwiftUI

/// The signed-out screen: the wall of covers never moves, and what stands on it goes from the
/// welcome's two doors to the account form and back. The headline rises, the first button becomes
/// « Continuer », then the tabs and the fields fade in. With the keyboard up, the headline folds
/// to the app's name.
///
/// The App Clip shows it too, with the book the account is for in the bar at the top.
struct AuthWallView: View {
    /// Springs the headline up and the form in.
    private static let openAnimation: Animation = .smooth(duration: 0.36)

    let coverWall: CoverWallModel
    let isLinkWaiting: Bool
    let reason: AuthWallReason?
    let onForgotPassword: () -> Void

    @State private var form: AccountFormModel
    @State private var isFormShown: Bool
    /// Follows the keyboard rather than the focus, which moves before the keyboard does: the
    /// headline would fold on its own, ahead of everything under it.
    @State private var isFolded: Bool = false

    @State private var focus: AccountField?

    @Environment(\.accessibilityReduceMotion) private var reduceMotion: Bool

    /// Only a fade: the fields are carried up by the headline, at their distance from it.
    private var formTransition: AnyTransition {
        .asymmetric(
            insertion: .opacity.animation(.easeOut(duration: 0.2).delay(0.08)),
            removal: .opacity.animation(.easeIn(duration: 0.08))
        )
    }

    var body: some View {
        GeometryReader { proxy in
            ScrollViewReader { scroll in
                ScrollView {
                    content
                        .frame(
                            minHeight: proxy.size.height,
                            alignment: isFormShown ? .top : .bottom
                        )
                }
                // On a small screen the failure may land behind the keyboard or the button.
                .onChange(of: form.failure) { showFailure(with: scroll) }
            }
            .scrollBounceBehavior(isFolded ? .always : .basedOnSize)
            .scrollDismissesKeyboard(.interactively)
            .scrollIndicators(.hidden)
        }
        .safeAreaInset(edge: .bottom, spacing: .zero) {
            AuthWallActions(
                form: form,
                isFormShown: isFormShown,
                isLinkWaiting: isLinkWaiting,
                onOpen: open
            )
        }
        // The welcome has no field: on the way back to it, the room the keyboard took is given back
        // at once, in the same movement, rather than in a jump when the keyboard goes.
        .ignoresSafeArea(.keyboard, edges: isFormShown ? [] : .bottom)
        .overlay(alignment: .topLeading) {
            if isFormShown || reason != nil {
                AuthWallBar(
                    isFormShown: isFormShown,
                    reason: reason,
                    onBack: close
                )
                .transition(formTransition)
            }
        }
        // A sheet has no status bar to stand under.
        .safeAreaPadding(.top, reason == nil ? 0 : DesignSystem.Spacing.medium.rawValue)
        .background {
            ZStack {
                WelcomeWallBackground(coverPaths: coverWall.coverPaths, baseUrl: coverWall.baseUrl)

                AuthWallVeil(isFolded: isFolded)
                    .opacity(isFormShown ? 1 : 0)
            }
            .ignoresSafeArea()
        }
        .task { await coverWall.refresh() }
        .task { await followKeyboard(UIResponder.keyboardWillShowNotification, folding: true) }
        .task { await followKeyboard(UIResponder.keyboardWillHideNotification, folding: false) }
    }

    private var content: some View {
        VStack(spacing: .zero) {
            Spacer(minLength: .zero)
                .frame(maxHeight: headroom)
                .layoutPriority(1)

            block
        }
        .readableWidth()
    }

    /// The headline and what stands under it, moved as one piece: nothing that stays on screen
    /// changes place relative to the rest.
    private var block: some View {
        VStack(spacing: .zero) {
            // Its full height first: the room over it is what gives way, never a line of text.
            AuthWallHeadline(isFolded: isFolded, keepsName: reason == nil)
                .padding(.bottom, .medium)

            if isFormShown {
                VStack(spacing: .medium) {
                    LensTabPicker(selection: tab, pagePosition: form.tab == .createAccount ? 0 : 1) { tab in
                        Text(tab == .createAccount ? "login.button.create_account" : "login.button.signin")
                    }
                    .accessibilityIdentifier(AccessibilityID.tabs)

                    AccountFormView(form: form, focus: $focus, onForgotPassword: onForgotPassword)
                }
                .geometryGroup()
                .padding(.horizontal, .medium)
                .padding(.bottom, .large)
                .transition(formTransition)
            }
        }
        .fixedSize(horizontal: false, vertical: true)
        .geometryGroup()
    }

    /// The tab, its fields moving to their new places as it changes.
    private var tab: Binding<AccountTab> {
        .init(
            get: { form.tab },
            set: { tab in
                // The address leaves with its tab: the keyboard goes to the field that stays.
                if focus == .email {
                    focus = .username
                }
                animate(.smooth(duration: 0.22)) { form.tab = tab }
            }
        )
    }

    /// The most room kept over the headline: a part of the wall when the form is there, none
    /// under a raised keyboard. The welcome needs none, standing on its buttons.
    private var headroom: CGFloat {
        isFormShown && isFolded == false ? Layout.formHeadroom : 0
    }

    init(
        authModel: AuthModel,
        coverWall: CoverWallModel,
        isLinkWaiting: Bool,
        reason: AuthWallReason? = nil,
        openingOn tab: AccountTab? = nil,
        onForgotPassword: @escaping () -> Void
    ) {
        self.coverWall = coverWall
        self.isLinkWaiting = isLinkWaiting
        self.reason = reason
        self.onForgotPassword = onForgotPassword
        let form: AccountFormModel = .init(authModel: authModel)
        if let tab {
            form.tab = tab
        }
        _form = .init(initialValue: form)
        _isFormShown = .init(initialValue: tab != nil)
    }

    private func open(_ tab: AccountTab) {
        form.tab = tab
        form.clearFailure()
        animate(Self.openAnimation) {
            isFormShown = true
        }
    }

    private func close() {
        focus = nil
        form.clearFailure()
        animate(Self.openAnimation) {
            isFormShown = false
            isFolded = false
        }
    }

    /// Folds or unfolds the headline each time the keyboard leaves, along with it. The reset
    /// sheet's own keyboard, with no field of this screen in use, folds nothing.
    private func followKeyboard(_ name: Notification.Name, folding: Bool) async {
        for await _ in NotificationCenter.default.notifications(named: name).map({ _ in true }) {
            guard
                isFolded != folding,
                folding == false || (isFormShown && focus != nil)
            else {
                continue
            }
            animate(.smooth(duration: 0.25)) {
                isFolded = folding
            }
        }
    }

    private func showFailure(with scroll: ScrollViewProxy) {
        guard form.failure != nil else { return }
        // Centered: at the top of the screen, the bar would stand over it.
        animate(.smooth(duration: 0.25)) {
            if let field = form.failedField {
                scroll.scrollTo(field, anchor: .center)
            } else {
                scroll.scrollTo(AccountFormView.formMessageID, anchor: .center)
            }
        }
    }

    /// With Reduce Motion, the change is made at once: nothing travels across the screen.
    private func animate(_ animation: Animation, _ change: () -> Void) {
        withAnimation(reduceMotion ? nil : animation, change)
    }
}

private extension AuthWallView {
    enum Layout {
        static let formHeadroom: CGFloat = 148
    }

    enum AccessibilityID {
        static let tabs: String = "auth.tabs"
    }
}

#Preview {
    AuthWallView(
        authModel: .init(authService: .init(config: .init(keychainKey: "preview"))),
        coverWall: .init(apiService: APIService(env: .production)),
        isLinkWaiting: false
    ) { }
        .preferredColorScheme(.dark)
}
