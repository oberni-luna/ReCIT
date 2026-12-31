//
//  SenderCardStateTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import Testing
@testable import ReCIT_iOS

@Suite
struct SenderCardStateTests {
    @Test(
        arguments: [
            (UserRelation.none, SenderCardState.canBeAdded),
            (.requestReceived, .canBeAdded),
            (.requestSent, .requestSent),
            (.friend, .friend)
        ]
    )
    func `the card says where I stand with the sender`(relation: UserRelation, expected: SenderCardState) {
        #expect(state(relation: relation) == expected)
    }

    @Test(arguments: UserRelation.allCases)
    func `no card before my relations have landed`(relation: UserRelation) {
        #expect(state(relation: relation, relationsAreSynced: false) == nil)
    }

    @Test(arguments: UserRelation.allCases)
    func `no card for my own link`(relation: UserRelation) {
        #expect(state(senderId: "me", relation: relation) == nil)
    }

    @Test
    func `no card while I am unknown`() {
        #expect(state(myUserId: nil, relation: .none) == nil)
    }

    private func state(
        senderId: String = "sender",
        myUserId: String? = "me",
        relation: UserRelation,
        relationsAreSynced: Bool = true
    ) -> SenderCardState? {
        .init(
            senderId: senderId,
            myUserId: myUserId,
            relation: relation,
            relationsAreSynced: relationsAreSynced
        )
    }
}
