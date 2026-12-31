//
//  EmptyStateView.Action+Inventaire.swift
//  ReCIT_Clip
//
//  Created by Olivier Berni on 30/12/2026.
//

import SwiftUI

extension EmptyStateView.Action {
    /// « Voir sur inventaire.io », which leaves the App Clip for the page at `url`.
    static func viewOnInventaire(
        at url: URL,
        openURL: OpenURLAction
    ) -> Self {
        .init(
            title: "app_clip.view_on_inventaire",
            accessibilityIdentifier: AccessibilityID.viewOnInventaire
        ) {
            openURL(url)
        }
    }
}

private extension EmptyStateView.Action {
    enum AccessibilityID {
        static let viewOnInventaire: String = "appClip.viewOnInventaire"
    }
}
