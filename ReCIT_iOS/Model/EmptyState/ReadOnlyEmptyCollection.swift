//
//  ReadOnlyEmptyCollection.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 20/12/2026.
//

import Foundation

/// An étagère or a list someone else made, empty, and what its empty state says about it: in the
/// third person with its maker's name, or without a name when the maker is not in the store — a
/// list opened from a link whose creator never synced.
nonisolated enum ReadOnlyEmptyCollection {
    case shelf
    case list

    func message(ownerName: String?) -> LocalizedStringResource {
        switch (self, ownerName) {
        case let (.shelf, name?):
            "empty_state.shelf.friend_message \(name)"
        case (.shelf, nil):
            "empty_state.shelf.nobody_message"
        case let (.list, name?):
            "empty_state.list.friend_message \(name)"
        case (.list, nil):
            "empty_state.list.nobody_message"
        }
    }
}
