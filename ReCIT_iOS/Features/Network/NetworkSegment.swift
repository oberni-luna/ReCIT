//
//  NetworkSegment.swift
//  ReCIT_iOS
//
//  The two halves of the Réseau tab: the readers I am close to one by one, and the groups I
//  share books with. See PRD 0016 and the `Réseau · Onglet & Groupes` Figma pass.
//

import SwiftUI

enum NetworkSegment: String, CaseIterable, Hashable {
    case activity
    case friends
    case groups

    var title: LocalizedStringKey {
        switch self {
        case .activity:
            "network.segment.activity"
        case .friends:
            "network.segment.friends"
        case .groups:
            "network.segment.groups"
        }
    }

    /// Activité sits on the white of the screen, the two lists of readers on the grouped grey.
    var listBackground: DesignSystem.Color {
        switch self {
        case .activity: .backgroundDefault
        case .friends, .groups: .backgroundGrouped
        }
    }

    /// Whether the « + » offers to find or invite a friend.
    var offersFriendActions: Bool {
        switch self {
        case .activity, .friends: true
        case .groups: false
        }
    }

    /// Whether the « + » offers to join or create a group.
    var offersGroupActions: Bool {
        switch self {
        case .activity, .groups: true
        case .friends: false
        }
    }
}
