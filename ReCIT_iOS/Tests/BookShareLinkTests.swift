//
//  BookShareLinkTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import SwiftData
import Testing
@testable import ReCIT_iOS

@Suite
@MainActor
struct BookShareLinkTests {
    private static let uri: String = "isbn:9782070360024"
    private static let workURI: String = "wd:Q535"
    private static let copyId: String = "d3e1127cfc074506949a3c9396e4bccb"
    private static let listId: String = "88b00676d608d9d53c5974fd9bc1009a"
    private static let elementId: String = "88b00676d608d9d53c5974fd9bc8a871"

    private let sender: User = .mock(id: "me", username: "ada_l")

    @Test
    func `a copy of mine to lend that others see goes in the link`() throws {
        let container: ModelContainer = try TestStore.makeContainer()

        for key: VisibilityAttributes in [.friends, .groups, .public] {
            let copy: InventoryItem = copy(visibility: [key], in: container)
            #expect(
                DeepLink.book(uri: Self.uri, sentBy: sender, copy: copy)
                    == .entity(uri: Self.uri, from: "ada_l", item: Self.copyId)
            )
        }
    }

    @Test
    func `a copy that is not to lend stays out of the link`() throws {
        let container: ModelContainer = try TestStore.makeContainer()

        for transaction: TransactionType in [.inventorying, .giving, .selling] {
            let copy: InventoryItem = copy(transaction: transaction, in: container)
            #expect(DeepLink.book(uri: Self.uri, sentBy: sender, copy: copy) == .entity(uri: Self.uri, from: "ada_l"))
        }
    }

    @Test
    func `a copy I alone see stays out of the link`() throws {
        let copy: InventoryItem = copy(visibility: [], in: try TestStore.makeContainer())

        #expect(DeepLink.book(uri: Self.uri, sentBy: sender, copy: copy) == .entity(uri: Self.uri, from: "ada_l"))
    }

    @Test
    func `someone else's copy stays out of the link`() throws {
        let copy: InventoryItem = copy(ownerId: "camille", in: try TestStore.makeContainer())

        #expect(DeepLink.book(uri: Self.uri, sentBy: sender, copy: copy) == .entity(uri: Self.uri, from: "ada_l"))
    }

    @Test
    func `of several copies of mine the link names the first by id that can be borrowed`() throws {
        let container: ModelContainer = try TestStore.makeContainer()
        let edition: Edition = Fixture.edition(uri: Self.uri)
        container.mainContext.insert(edition)

        let copies: [InventoryItem] = [
            Fixture.inventoryItem(id: "e", ownerId: "me", edition: edition),
            Fixture.inventoryItem(id: "a", ownerId: "me", edition: edition),
            Fixture.inventoryItem(id: "d", ownerId: "me", edition: edition),
            Fixture.inventoryItem(id: "b", ownerId: "camille", edition: edition)
        ]
        for copy: InventoryItem in copies {
            copy.transaction = copy._id == "a" ? .inventorying : .lending
            container.mainContext.insert(copy)
        }
        try container.mainContext.save()

        #expect(edition.items.count == 4)
        #expect(edition.borrowableCopy(from: sender)?._id == "d")
        #expect(edition.borrowableCopy(from: nil) == nil)
    }

    @Test
    func `a copy of mine that has left the store is not named`() throws {
        let container: ModelContainer = try TestStore.makeContainer()
        let copy: InventoryItem = copy(in: container)
        container.mainContext.insert(copy)
        try container.mainContext.save()
        let edition: Edition = try #require(copy.edition)
        #expect(edition.borrowableCopy(from: sender)?._id == Self.copyId)

        container.mainContext.delete(copy)

        #expect(edition.borrowableCopy(from: sender) == nil)
    }

    @Test
    func `while my user is unknown the link names neither me nor a copy`() throws {
        let copy: InventoryItem = copy(in: try TestStore.makeContainer())
        let link: DeepLink = .book(uri: Self.uri, sentBy: nil, copy: copy)

        #expect(link == .entity(uri: Self.uri))
        #expect(link.url != nil)
    }

    @Test
    func `a username no link can carry is left out and the book is still shared`() {
        let link: DeepLink = .book(uri: Self.uri, sentBy: .mock(username: "ada.l"))

        #expect(link == .entity(uri: Self.uri))
        #expect(link.url != nil)
    }

    @Test
    func `an element of a list of works shares its book`() {
        let list: EntityList = .mock(id: Self.listId, type: .work)

        #expect(element().shareLink(in: list, sentBy: sender) == .entity(uri: Self.workURI, from: "ada_l"))
    }

    @Test
    func `an element of a list of authors shares the list opened on it`() {
        let list: EntityList = .mock(id: Self.listId, type: .author)

        #expect(
            element(type: .author).shareLink(in: list, sentBy: sender)
                == .list(id: Self.listId, elementId: Self.elementId)
        )
    }

    @Test
    func `an element or a list inventaire.io has not created yet shares nothing`() {
        let list: EntityList = .mock(id: Self.listId, type: .work)
        let newList: EntityList = .mock(id: "optimistic:\(Self.listId)", type: .work)

        #expect(element(id: "optimistic:1").shareLink(in: list, sentBy: sender).url == nil)
        #expect(element().shareLink(in: newList, sentBy: sender).url == nil)
    }

    private func copy(
        ownerId: String = "me",
        transaction: TransactionType = .lending,
        visibility: [VisibilityAttributes] = [.friends],
        in container: ModelContainer
    ) -> InventoryItem {
        let edition: Edition = Fixture.edition(uri: Self.uri)
        container.mainContext.insert(edition)
        let copy: InventoryItem = Fixture.inventoryItem(id: Self.copyId, ownerId: ownerId, edition: edition)
        copy.transaction = transaction
        copy.visibility = visibility
        return copy
    }

    private func element(
        id: String = Self.elementId,
        type: EntityListType = .work
    ) -> EntityListItem {
        .init(
            _id: id,
            uri: Self.workURI,
            ordinal: "1",
            created: .now,
            itemType: type
        )
    }
}
