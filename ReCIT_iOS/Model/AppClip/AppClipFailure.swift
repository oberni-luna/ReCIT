//
//  AppClipFailure.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// Why the App Clip shows no book.
enum AppClipFailure: Error, CaseIterable, Equatable, Sendable {
    /// inventaire.io did not answer, or answered that it is in trouble.
    case unreachable
    /// inventaire.io knows no such book, or a work without an edition worth opening.
    case unknownBook
    /// The link opens something other than a book: an author, a reader, a list…
    case unsupportedLink

    /// Whether asking again may answer something else.
    var canRetry: Bool {
        self == .unreachable
    }

    /// What a request that failed says of the book: `400` and `404` refuse the uri itself, and
    /// asking again would be refused again.
    init(_ error: any Error) {
        switch error {
        case let failure as AppClipFailure:
            self = failure
        case NetworkError.badStatus(code: 400, _), NetworkError.badStatus(code: 404, _):
            self = .unknownBook
        default:
            self = .unreachable
        }
    }
}
