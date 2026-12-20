//
//  ReadOnlyEmptyCollectionTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 20/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@Suite
struct ReadOnlyEmptyCollectionTests {
    @Test
    func `a friend's empty shelf names them`() {
        let message: LocalizedStringResource = ReadOnlyEmptyCollection.shelf.message(ownerName: "lea")

        #expect(message.resolved(in: "fr") == "lea n’a pas encore rangé de livre sur cette étagère.")
        #expect(message.resolved(in: "en") == "lea hasn’t shelved any book here yet.")
    }

    @Test
    func `a friend's empty list names them`() {
        let message: LocalizedStringResource = ReadOnlyEmptyCollection.list.message(ownerName: "lea")

        #expect(message.resolved(in: "fr") == "lea n’a pas encore ajouté de livre à cette liste.")
        #expect(message.resolved(in: "en") == "lea hasn’t added any book to this list yet.")
    }

    @Test
    func `a shelf whose owner is unknown names nobody`() {
        let message: LocalizedStringResource = ReadOnlyEmptyCollection.shelf.message(ownerName: nil)

        #expect(message.resolved(in: "fr") == "Personne n’a encore rangé de livre sur cette étagère.")
        #expect(message.resolved(in: "en") == "Nobody has shelved any book here yet.")
    }

    @Test
    func `a list whose creator is unknown names nobody`() {
        let message: LocalizedStringResource = ReadOnlyEmptyCollection.list.message(ownerName: nil)

        #expect(message.resolved(in: "fr") == "Aucun livre n’a encore été ajouté à cette liste.")
        #expect(message.resolved(in: "en") == "No book has been added to this list yet.")
    }
}
