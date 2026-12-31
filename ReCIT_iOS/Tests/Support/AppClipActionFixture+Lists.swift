//
//  AppClipActionFixture+Lists.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
@testable import ReCIT_iOS

extension AppClipActionFixture {
    static let myLists: String = "/api/lists/by-creators"
    static let creation: String = "POST /api/lists"
    static let addition: String = "PUT /api/lists/add-elements"
    static let essays: String = list("essays", named: "Essais", holding: ["wd:Q1", "wd:Q2"])
    static let recommendations: String = list("reco", named: "Recommandations", holding: ["wd:Q1"])

    nonisolated static func lists(
        _ lists: [String],
        total: Int? = nil
    ) -> String {
        #"{"total":\#(total ?? lists.count),"lists":[\#(lists.joined(separator: ","))]}"#
    }

    nonisolated static func list(
        _ id: String,
        named name: String,
        type: String = "work",
        holding uris: [String] = []
    ) -> String {
        let elements: [String] = uris.map { uri in
            #"{"_id":"\#(id)-\#(uri)","_rev":"1-a","list":"\#(id)","uri":"\#(uri)","ordinal":"0","created":1}"#
        }
        return """
        {"_id":"\(id)","_rev":"1-a","name":"\(name)","description":"","created":1,"visibility":[],\
        "type":"\(type)","creator":"me","elements":[\(elements.joined(separator: ","))]}
        """
    }

    /// The reader has these lists, may create one, which answers as `created`, and adds what they
    /// like.
    func stubLists(_ lists: String...) {
        api.stubLists(lists)
    }

    /// The lists, once inventaire.io has more or fewer of them.
    func restubLists(_ lists: String...) {
        api.restub(Self.myLists, json: Self.lists(lists))
    }
}

extension MockAPIService {
    @MainActor
    func stubLists(_ lists: [String]) {
        stub(AppClipActionFixture.myLists, json: AppClipActionFixture.lists(lists))
        stub("/api/lists/add-elements", json: #"{"ok":true,"createdElements":[]}"#)
        stub("/api/lists", json: #"{"list":\#(AppClipActionFixture.list("created", named: "Recommandations"))}"#)
    }
}
