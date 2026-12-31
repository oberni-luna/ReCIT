//
//  AppClipFixture.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
@testable import ReCIT_iOS

/// inventaire.io's answers about one invented book: an edition, its work, its author, who sent it.
enum AppClipFixture {
    static let title: String = "Le jardin"
    static let editionURI: String = "isbn:9780000000002"
    static let workURI: String = "wd:Q100"
    static let authorURI: String = "wd:Q200"

    static let edition: String = """
    {"uri":"isbn:9780000000002","type":"edition","originalLang":"fr","image":{"url":"/img/entities/cover"},\
    "labels":{"fromclaims":"Le jardin"},"descriptions":{"fromclaims":"Un hiver"},\
    "claims":{"wdt:P629":["wd:Q100"],"wdt:P1476":["Le jardin"]}}
    """
    static let work: String = """
    {"uri":"wd:Q100","type":"work","originalLang":"fr","labels":{"mul":"Le jardin"},\
    "claims":{"wdt:P50":["wd:Q200"]}}
    """
    static let author: String = """
    {"uri":"wd:Q200","type":"human","labels":{"mul":"Ada Exemple"},"image":{"url":"/img/ada"},"claims":{}}
    """

    static let book: AppClipBook = .init(
        uri: editionURI,
        title: title,
        subtitle: "Un hiver",
        coverURL: "https://test.local/img/entities/cover",
        workURIs: [workURI]
    )

    static func entities(_ entities: String...) -> String {
        let keyed: [String] = entities.enumerated().map { #""\#($0.offset)":\#($0.element)"# }
        return #"{"entities":{\#(keyed.joined(separator: ","))}}"#
    }

    /// A service that knows the whole book, its summary and « Camille ».
    @MainActor
    static func service() -> MockAPIService {
        let api: MockAPIService = .init()
        api.stub("by-uris?uris=\(editionURI)", json: entities(edition))
        api.stub("by-uris?uris=\(workURI)", json: entities(work))
        api.stub("by-uris?uris=\(authorURI)", json: entities(author))
        api.stub("reverse-claims", json: #"{"uris":["\#(editionURI)"]}"#)
        api.stub(
            "summaries?uri=\(editionURI)",
            json: """
            {"summaries":[{"key":"wdt:P268","name":"résumé","lang":"fr","link":"https://test.local",\
            "text":"Un hiver dans un jardin."}]}
            """
        )
        api.stub(
            "by-usernames?usernames=",
            json: #"{"users":{"camille":{"_id":"reader-1","username":"Camille","picture":"/img/users/camille"}}}"#
        )
        return api
    }
}
