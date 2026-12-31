//
//  InvitationAnswerTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 30/12/2026.
//

import LBSnackBar
import SwiftData
import SwiftUI
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite
struct InvitationAnswerTests {
    @Test(
        arguments: [
            (UserRelation.none, UserRelation.requestSent, ["/api/relations/request"]),
            (.requestReceived, .friend, ["/api/relations/accept"]),
            (.requestSent, .requestSent, []),
            (.friend, .friend, [])
        ]
    )
    func `befriending asks or accepts and does nothing more`(
        relation: UserRelation,
        expected: UserRelation,
        endpoints: [String]
    ) async throws {
        let context: ModelContext = try TestStore.makeContext()
        let reader: User = .mock(id: "reader", relation: relation)
        context.insert(reader)
        try context.save()
        let mock: MockAPIService = .init()
        mock.stub("/api/relations", json: #"{"ok":true}"#)
        let model: UserModel = .init(apiService: mock)

        InvitationAnswer(userModel: model, modelContext: context, snackBar: EnvironmentValues().snackBar)
            .befriend(reader)
        #expect(reader.relation == expected)

        await model.inFlightTask?.value
        #expect(reader.relation == expected)
        #expect(mock.recordedRequests.map(\.endpoint) == endpoints)
    }
}
