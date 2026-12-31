//
//  DeepLink.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 15/11/2026.
//

import Foundation

/// An Ex-libris link, `https://link.exlibris.lunabee.ovh/<path>`, read off the URL the system hands
/// the app when it opens one. The paths are inventaire.io's own, so that the link's server only has
/// to send the same path to inventaire.io when the app is not installed (`scripts/deeplinks/`); all
/// but `/invite/<username>`, which inventaire.io knows as `/users/<username>`.
///
/// An invitation also comes as `exlibris://invite/<username>`, the one URL of the app's own scheme:
/// the download page links to it, because Safari does not hand the app a link to the page it shows.
///
/// A path segment is decoded before it is read, and ends up in a query string: a segment that is
/// not a whole match of what inventaire.io allows makes the URL no link at all. A query parameter
/// is held to the same rules, but one that fails them is only left out: the page still opens.
enum DeepLink: Equatable, Sendable {
    /// A book, a work or an author, by its inventaire.io uri: `isbn:…`, `wd:…`, `inv:…`.
    /// `from` is the username of who sent the link, `item` the id of their copy of the book.
    /// Anyone can write either one in a link: they prove nothing about who sent it.
    case entity(uri: String, from: String? = nil, item: String? = nil)
    /// A reader, by their username, in whatever case it was typed.
    case user(username: String)
    /// A group, by its slug.
    case group(slug: String)
    /// A list, opened on its first element, or on the element `elementId` names when it has one.
    case list(id: String, elementId: String?)
    /// A copy of a book, mine, a friend's or a stranger's, by its id.
    case item(id: String)
    /// An étagère, by its id.
    case shelf(id: String)
    /// A reader's invitation to befriend them, by their username, in whatever case it was typed.
    case invite(username: String)

    /// The domain the links live on. The app claims it in its entitlements, and the server sends
    /// the two files that tie it to the iOS and Android apps.
    static let host: String = "link.exlibris.lunabee.ovh"
    /// The app's own URL scheme, declared in its Info.plist, which carries invitations only.
    static let scheme: String = "exlibris"

    /// The link itself, `https://link.exlibris.lunabee.ovh/<path>`: what « Partager » hands the
    /// share sheet. `nil` when the case holds a value no link can carry — an id inventaire.io has
    /// not given yet, a username outside its rule —, which `init?(url:)` would not open either.
    var url: URL? {
        var components: URLComponents = .init()
        components.scheme = "https"
        components.host = Self.host
        components.path = path
        components.queryItems = queryItems
        guard let url = components.url, DeepLink(url: url) == self else { return nil }
        return url
    }

    /// The same page on inventaire.io: where the link goes when the app cannot open it. Without the
    /// link's parameters, which only the app reads.
    var webURL: URL? {
        URL(string: "https://inventaire.io\(Self.inventairePath(of: path))")
    }

    /// `nil` for any URL that is not one of the app's links, or one of a shape it does not open.
    init?(url: URL) {
        let components: [String] = url.pathComponents.filter { $0 != "/" }
        let link: DeepLink? = switch (url.scheme, url.host()) {
        case ("https", Self.host):
            Self.list(at: components) ?? Self.page(at: components, of: url)
        case (Self.scheme, "invite"):
            Self.page(at: ["invite"] + components, of: url)
        default:
            nil
        }
        guard let link else { return nil }
        self = link
    }

    /// The entity `uri` names, with the parameters a link can carry: one that is not a whole match
    /// of inventaire.io's rule is left out, alone.
    /// - Parameters:
    ///   - uri: The entity's inventaire.io uri, kept as it is.
    ///   - sender: The username of who sends the link.
    ///   - copyId: The id of their copy of the book.
    static func entity(
        uri: String,
        sentBy sender: String?,
        copyId: String?
    ) -> DeepLink {
        .entity(
            uri: uri,
            from: sender.flatMap { $0.wholeMatch(of: username) == nil ? nil : $0 },
            item: copyId.flatMap { isCouchId($0) ? $0 : nil }
        )
    }

    /// The same page on inventaire.io for a URL on the app's domain, link or not: its path and
    /// query as they came, which is what the link's server answers when the app is not installed.
    /// Where a URL the app claims but does not open goes.
    /// - Parameter url: The URL the system handed the app.
    /// - Returns: `nil` for a URL on any other domain.
    static func inventaireURL(for url: URL) -> URL? {
        guard
            url.scheme == "https",
            url.host() == host,
            let linked = URLComponents(url: url, resolvingAgainstBaseURL: false)
        else {
            return nil
        }
        var components: URLComponents = .init()
        components.scheme = "https"
        components.host = "inventaire.io"
        components.percentEncodedPath = inventairePath(of: linked.percentEncodedPath)
        components.percentEncodedQuery = linked.percentEncodedQuery
        return components.url
    }
}

private extension DeepLink {
    /// inventaire.io's rule, `Username` in `server/lib/regex.ts`: two to twenty letters, digits or
    /// `_`, in any script, counted by code point as JavaScript counts them.
    static var username: Regex<Substring> {
        /[\p{Letter}\p{Number}_]{2,20}/.matchingSemantics(.unicodeScalar)
    }

    /// What inventaire.io's `slugify` leaves of a group's name — letters in any script and `-` —
    /// then the `.1`, `.2`… it appends when the slug is taken. Digits as well, as in the uris.
    static var slug: Regex<Substring> {
        /[\p{Letter}0-9-]+(?:\.[0-9]+)?/.matchingSemantics(.unicodeScalar)
    }

    /// The page's path, the same on the app's domain and on inventaire.io.
    var path: String {
        switch self {
        case let .entity(uri, _, _):
            "/entity/\(uri)"
        case let .user(username):
            "/users/\(username)"
        case let .group(slug):
            "/groups/\(slug)"
        case let .list(id, nil):
            "/lists/\(id)"
        case let .list(id, elementId?):
            "/lists/\(id)/element/\(elementId)"
        case let .item(id):
            "/items/\(id)"
        case let .shelf(id):
            "/shelves/\(id)"
        case let .invite(username):
            "/invite/\(username)"
        }
    }

    /// The link's parameters, `from` then `item`; `nil` when it has none, so that the URL ends on
    /// its path.
    var queryItems: [URLQueryItem]? {
        guard case let .entity(_, from, item) = self else { return nil }
        let parameters: [(name: String, value: String?)] = [("from", from), ("item", item)]
        let queryItems: [URLQueryItem] = parameters.compactMap { name, value in
            value.map { .init(name: name, value: $0) }
        }
        return queryItems.isEmpty ? nil : queryItems
    }

    /// The path of the same page on inventaire.io: an invitation is the inviting reader's page.
    static func inventairePath(of path: String) -> String {
        path.replacing(/^\/invite\//, with: "/users/", maxReplacements: 1)
    }

    /// `lists/<id>`, or `lists/<id>/element/<elementId>`: the two paths inventaire.io's web client
    /// gives a list.
    static func list(at components: [String]) -> DeepLink? {
        guard components.first == "lists", components.count > 1, isCouchId(components[1]) else { return nil }

        switch components.count {
        case 2:
            return .list(id: components[1], elementId: nil)
        case 4 where components[2] == "element" && isCouchId(components[3]):
            return .list(id: components[1], elementId: components[3])
        default:
            return nil
        }
    }

    /// `entity/<uri>`, `users/<username>`, `groups/<slug>`, `items/<id>`, `shelves/<id>`,
    /// `invite/<username>`: a page named by one segment. An entity also takes the parameters of
    /// `url`'s query, the first of each name.
    static func page(
        at components: [String],
        of url: URL
    ) -> DeepLink? {
        guard components.count == 2 else { return nil }

        let value: String = components[1]
        switch components[0] {
        case "entity" where value.wholeMatch(of: /(?:isbn|wd|inv):[A-Za-z0-9-]+/) != nil:
            return .entity(
                uri: value,
                sentBy: parameter("from", of: url),
                copyId: parameter("item", of: url)
            )
        case "users" where value.wholeMatch(of: Self.username) != nil:
            return .user(username: value)
        case "groups" where value.wholeMatch(of: Self.slug) != nil:
            return .group(slug: value)
        case "items" where isCouchId(value):
            return .item(id: value)
        case "shelves" where isCouchId(value):
            return .shelf(id: value)
        case "invite" where value.wholeMatch(of: Self.username) != nil:
            return .invite(username: value)
        default:
            return nil
        }
    }

    static func parameter(
        _ name: String,
        of url: URL
    ) -> String? {
        URLComponents(url: url, resolvingAgainstBaseURL: false)?
            .queryItems?
            .first { $0.name == name }?
            .value
    }

    /// A document id in inventaire.io's CouchDB: 32 lower-case hexadecimal digits.
    static func isCouchId(_ segment: String) -> Bool {
        segment.wholeMatch(of: /[0-9a-f]{32}/) != nil
    }
}
