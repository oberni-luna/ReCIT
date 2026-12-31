//
//  AppClipBookReader.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

/// Reads a book for the App Clip from inventaire.io, by the rules the app reads it by, and stores
/// nothing. To be given the cookieless service: everything here is public (ADR 0008).
struct AppClipBookReader {
    private let apiService: any APIServicing

    init(apiService: any APIServicing) {
        self.apiService = apiService
    }

    /// The book a linked uri opens: the edition itself, or the best edition of a work.
    /// - Parameter uri: The uri the link names.
    /// - Returns: The edition to show.
    /// - Throws: Why there is no book to show.
    func book(forLinkedURI uri: String) async throws(AppClipFailure) -> AppClipBook {
        do {
            let linked: EntityResultDTO = try await entity(uri: uri)
            switch LinkedEntityType(of: linked) {
            case .edition:
                return book(from: linked)
            case .work:
                let bestURI: String? = try await WorkEditionResolver(apiService: apiService).bestEditionUri(
                    forWorkUri: linked.uri,
                    originalLang: linked.originalLang
                )
                guard let bestURI else { throw AppClipFailure.unknownBook }
                return book(from: try await entity(uri: bestURI))
            case .person, nil:
                throw AppClipFailure.unsupportedLink
            }
        } catch {
            throw .init(error)
        }
    }

    /// The edition's summary, else its work's, as the app's Fiche livre picks it.
    /// - Returns: `nil` when there is none, or when it cannot be read.
    func summary(of book: AppClipBook) async -> String? {
        for uri in [book.uri] + book.workURIs.prefix(1) {
            if let extract = await apiService.extract(forUri: uri)?.extract, extract.isEmpty == false {
                return extract
            }
        }
        return nil
    }

    /// The authors of the book's works, by name.
    /// - Returns: None when the works name none, or when they cannot be read.
    func authors(of book: AppClipBook) async -> [AppClipAuthor] {
        guard book.workURIs.isEmpty == false else { return [] }

        let works: [EntityResultDTO] = (try? await apiService.entities(uris: book.workURIs)) ?? []
        let uris: Set<String> = .init(works.flatMap { $0.uris(claimedAs: .author) })
        guard uris.isEmpty == false else { return [] }

        let authors: [EntityResultDTO] = (try? await apiService.entities(uris: uris.sorted())) ?? []
        return authors
            .compactMap { author in
                EntityLabel.resolve(author.labels, originalLang: author.originalLang).map {
                    .init(
                        uri: author.uri,
                        name: $0,
                        imageURL: apiService.absoluteImageUrl(author.image?.url)
                    )
                }
            }
            .sorted { $0.name < $1.name }
    }

    /// The reader a link says it comes from.
    /// - Returns: `nil` when nobody goes by `username`, or when inventaire.io cannot be asked.
    func sender(username: String) async -> AppClipSender? {
        guard let user = try? await apiService.user(named: username) else { return nil }
        return .init(
            id: user._id,
            username: user.username,
            avatarURL: user.avatarURL(baseUrl: apiService.baseUrl())
        )
    }

    private func entity(uri: String) async throws -> EntityResultDTO {
        guard let entity = try await apiService.entities(uris: [uri]).first else {
            throw AppClipFailure.unknownBook
        }
        return entity
    }

    private func book(from edition: EntityResultDTO) -> AppClipBook {
        let cover: String? = edition.image?.url.flatMap { $0.isEmpty ? nil : $0 }
        return .init(
            uri: edition.uri,
            title: EditionTitle.resolve(labels: edition.labels, claims: edition.claims),
            subtitle: EditionTitle.subtitle(descriptions: edition.descriptions),
            coverURL: apiService.absoluteImageUrl(cover),
            workURIs: edition.uris(claimedAs: .editionOf)
        )
    }
}
