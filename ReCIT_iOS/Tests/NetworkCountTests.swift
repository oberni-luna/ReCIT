//
//  NetworkCountTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 21/12/2026.
//

import Foundation
import SwiftData
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct NetworkCountTests {
    private func reader(
        _ id: String,
        itemCount: Int,
        relation: UserRelation = .none,
        in context: ModelContext
    ) -> User {
        let user: User = Fixture.user(id: id, username: id, relation: relation)
        user.itemCount = itemCount
        context.insert(user)
        return user
    }

    private func group(
        admins: [String] = [],
        members: [String] = []
    ) -> ReaderGroup {
        .mock(
            admins: admins.map { .mock(user: $0) },
            members: members.map { .mock(user: $0) }
        )
    }

    @Test
    func `counts a friend who is also in my group once`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let lea: User = reader("lea", itemCount: 100, relation: .friend, in: context)

        let count: NetworkCount = .init(
            myBooks: 5,
            users: [lea],
            groups: [group(admins: ["me"], members: ["lea"]), group(members: ["me", "lea"])],
            lists: [],
            myUserId: "me"
        )

        #expect(count.books == 105)
    }

    @Test
    func `counts my books once, from my local count, when I am a member of a group`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let myUser: User = reader("me", itemCount: 999, in: context)
        let zoe: User = reader("zoe", itemCount: 20, in: context)

        let count: NetworkCount = .init(
            myBooks: 7,
            users: [myUser, zoe],
            groups: [group(admins: ["me"], members: ["zoe"])],
            lists: [],
            myUserId: "me"
        )

        #expect(count.books == 27)
    }

    @Test
    func `ignores members the store does not hold and readers outside my network`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let stranger: User = reader("stranger", itemCount: 50, in: context)
        let asked: User = reader("asked", itemCount: 30, relation: .requestSent, in: context)

        let count: NetworkCount = .init(
            myBooks: 3,
            users: [stranger, asked],
            groups: [group(admins: ["me"], members: ["ghost"])],
            lists: [],
            myUserId: "me"
        )

        #expect(count.books == 3)
    }

    @Test
    func `counts my lists and those of my network, not a stranger's`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let lea: User = reader("lea", itemCount: 0, relation: .friend, in: context)
        let zoe: User = reader("zoe", itemCount: 0, in: context)
        let lists: [EntityList] = [
            .mock(id: "mine", creatorId: "me"),
            .mock(id: "lea", creatorId: "lea"),
            .mock(id: "zoe", creatorId: "zoe"),
            .mock(id: "stranger", creatorId: "stranger")
        ]
        lists.forEach(context.insert)

        let count: NetworkCount = .init(
            myBooks: 0,
            users: [lea, zoe],
            groups: [group(admins: ["me"], members: ["zoe"])],
            lists: lists,
            myUserId: "me"
        )

        #expect(count.lists == 3)
    }

    @Test
    func `is empty with neither a book nor a list`() throws {
        let context: ModelContext = try TestStore.makeContext()
        let lea: User = reader("lea", itemCount: 0, relation: .friend, in: context)

        let count: NetworkCount = .init(
            myBooks: 0,
            users: [lea],
            groups: [],
            lists: [],
            myUserId: "me"
        )

        #expect(count.isEmpty)
        #expect(NetworkCount(myBooks: 1, users: [], groups: [], lists: [], myUserId: "me").isEmpty == false)
    }

    @Test
    func `reads my snapshot count until my inventory has synced, then the local one`() {
        let myUser: User = .mock(id: "me", itemCount: 40)

        #expect(NetworkCount.myBooks(myUser: myUser, localCount: 12) == 40)

        myUser.lastInventorySync = 1
        #expect(NetworkCount.myBooks(myUser: myUser, localCount: 12) == 12)
        #expect(NetworkCount.myBooks(myUser: nil, localCount: 12) == 12)
    }
}
