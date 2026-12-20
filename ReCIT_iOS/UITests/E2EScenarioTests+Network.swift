//
//  E2EScenarioTests+Network.swift
//  ReCIT_iOSUITests
//
//  Created by Olivier Berni on 19/12/2026.
//

import XCTest

extension E2EScenarioTests {

    // MARK: - What Activité shows

    /// What says Activité is drawn: its sections, or the empty state of an account with no
    /// friend and no group yet. The test account has a friend, so a section is expected; either
    /// answers the step.
    private static let activityMarkers: [(identifier: String, name: String)] = [
        (identifier: "e2e.activity.featured", name: "« Le livre du mois »"),
        (identifier: "e2e.activity.latestBook", name: "les nouveautés"),
        (identifier: "e2e.activity.podium.selection", name: "le palmarès"),
        (identifier: "e2e.activity.list", name: "les listes récentes"),
        (identifier: "e2e.activity.empty.addFriends", name: "l'état vide « Ajouter des ami·es »")
    ]

    // MARK: - The step

    /// Réseau opens on Activité, its segment selected, with something of the network on it.
    /// Left there, so the step's screenshot is Activité.
    @MainActor
    static func visitNetworkActivity(driver: E2EDriver, app: XCUIApplication) throws -> String {
        try driver.openTab(.network)
        try driver.popBack(to: .network)

        // The segmented control is drawn by the system: its segments are found by their French
        // title, as the app is launched in French.
        let activity: XCUIElement = app.segmentedControls.buttons["Activité"]
        try driver.waitFor(activity, "le segment « Activité » de Réseau")
        guard activity.isSelected else {
            throw E2EFailure("Réseau ne s'est pas ouvert sur « Activité ».")
        }

        try driver.waitUntil("le contenu d'Activité", timeout: E2EDriver.syncTimeout) {
            activityMarkers.contains { driver.exists($0.identifier) }
        }
        let shown: [String] = activityMarkers
            .filter { driver.exists($0.identifier) }
            .map(\.name)
        return "Réseau ouvert sur « Activité » : \(shown.formatted(.list(type: .and)))"
    }
}
