//
//  EntityListGroupTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 18/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct EntityListGroupTests {
    private let polars: ReaderGroup = .mock(
        id: "polars",
        name: "Polars",
        admins: [.mock(user: "me")],
        members: [.mock(user: "zoe")]
    )
    private let bistrot: ReaderGroup = .mock(
        id: "bistrot",
        name: "Bistrot littéraire",
        admins: [.mock(user: "zoe")],
        members: ["me", "lea"].map { .mock(user: $0) }
    )

    @Test
    func `labels a member's list with the first group, by name, I share with them`() {
        let list: EntityList = .mock(creatorId: "zoe")

        let group: ReaderGroup? = list.sharedGroup(myUserId: "me", friendsById: [:], groups: [polars, bistrot])

        #expect(group?.id == "bistrot")
    }

    @Test
    func `never labels a friend's list with a group`() {
        let lea: User = Fixture.user(id: "lea", username: "lea", relation: .friend)
        let list: EntityList = .mock(creatorId: "lea")

        let group: ReaderGroup? = list.sharedGroup(myUserId: "me", friendsById: ["lea": lea], groups: [bistrot])

        #expect(group == nil)
    }

    @Test
    func `never labels my own list`() {
        let stamped: EntityList = .mock(creatorId: "me")
        let unstamped: EntityList = .mock(creatorId: nil)

        #expect(stamped.sharedGroup(myUserId: "me", friendsById: [:], groups: [polars, bistrot]) == nil)
        #expect(unstamped.sharedGroup(myUserId: "me", friendsById: [:], groups: [polars, bistrot]) == nil)
    }

    @Test
    func `leaves out a list whose maker is in none of my groups`() {
        let list: EntityList = .mock(creatorId: "stranger")

        #expect(list.sharedGroup(myUserId: "me", friendsById: [:], groups: [polars, bistrot]) == nil)
    }
}
