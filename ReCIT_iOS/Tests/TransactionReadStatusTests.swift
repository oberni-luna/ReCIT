//
//  TransactionReadStatusTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 02/01/2027.
//

import Foundation
import SwiftData
import Testing
@testable import ReCIT_iOS

@MainActor
@Suite(.serialized)
struct TransactionReadStatusTests {
    private static let endpoint: String = "/api/transactions/mark-as-read"

    private let context: ModelContext
    private let service: MockAPIService = .init()
    private let reporter: AppErrorReporter = .init()
    private let model: TransactionModel

    init() throws {
        context = try TestStore.makeContext()
        model = .init(apiService: service, errorReporter: reporter)
    }

    @Test
    func `opening an unread transaction marks my side alone, here then on the server`() async throws {
        service.stub(Self.endpoint, json: #"{"ok":true}"#)
        let transaction: UserTransaction = try transaction(readStatus: .init(owner: false, requester: false))

        let task: Task<Void, Never>? = model.markAsRead(
            transaction,
            by: transaction.requester,
            modelContext: context
        )

        #expect(transaction.readStatus == .init(owner: false, requester: true))
        await task?.value
        #expect(transaction.readStatus == .init(owner: false, requester: true))
        #expect(service.recordedRequests.map(\.endpoint) == [Self.endpoint])
        #expect(service.recordedRequests.map(\.method) == ["PUT"])
        let payload: Data = try #require(service.sentPayloads.first)
        #expect(try JSONDecoder().decode([String: String].self, from: payload) == ["id": "t1"])
    }

    @Test
    func `the owner reading it leaves the requester's side unread`() async throws {
        service.stub(Self.endpoint, json: #"{"ok":true}"#)
        let transaction: UserTransaction = try transaction(readStatus: .init(owner: false, requester: false))

        await model.markAsRead(transaction, by: transaction.owner, modelContext: context)?.value

        #expect(transaction.readStatus == .init(owner: true, requester: false))
    }

    @Test
    func `a transaction I have read already is not sent`() throws {
        let transaction: UserTransaction = try transaction(readStatus: .init(owner: false, requester: true))

        let task: Task<Void, Never>? = model.markAsRead(
            transaction,
            by: transaction.requester,
            modelContext: context
        )

        #expect(task == nil)
        #expect(service.recordedRequests.isEmpty)
    }

    @Test
    func `a failure puts the unread flag back and says nothing`() async throws {
        service.stub(Self.endpoint, error: NetworkError.badStatus(code: 500, message: nil))
        let transaction: UserTransaction = try transaction(readStatus: .init(owner: true, requester: false))

        await model.markAsRead(transaction, by: transaction.requester, modelContext: context)?.value

        #expect(transaction.readStatus == .init(owner: true, requester: false))
        #expect(reporter.lastFailure == nil)
    }

    private func transaction(readStatus: UserTransaction.MessageReadStatus) throws -> UserTransaction {
        let transaction: UserTransaction = .mock(id: "t1", readStatus: readStatus)
        context.insert(transaction)
        try context.save()
        return transaction
    }
}
