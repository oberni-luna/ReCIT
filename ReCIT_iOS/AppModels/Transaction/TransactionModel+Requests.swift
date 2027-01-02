//
//  TransactionModel+Requests.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 02/01/2027.
//

/// The writes as inventaire.io takes them, without the store.
extension TransactionModel {
    func postRequest(
        itemId: String,
        message: String?
    ) async throws {
        guard let message, message.isEmpty == false else { throw TransactionError.emptyMessage }

        let payload: [String: String] = [
            "action": "request",
            "item": itemId,
            "message": message
        ]
        let response: PostTransactionResponseDTO? = try await apiService.send(
            toEndpoint: "/api/transactions",
            payload: payload
        )
        guard response != nil else { throw NetworkError.badResponse }
    }

    func updateRequest(
        transaction: UserTransaction,
        newState: UserTransaction.TransactionState,
        message: String?
    ) async throws {
        let payload: [String: String] = [
            "state": newState.rawValue,
            "id": transaction._id
        ]
        let response: OkStatusDTO? = try await apiService.send(
            toEndpoint: "/api/transactions/update-state",
            method: "PUT",
            payload: payload
        )
        guard response != nil else { throw NetworkError.badResponse }

        if let message, message.isEmpty == false {
            try await postMessage(transactionId: transaction._id, message: message)
        }
    }

    func postMessage(
        transactionId: String,
        message: String
    ) async throws {
        guard message.isEmpty == false else { throw TransactionError.emptyMessage }

        let payload: [String: String] = [
            "message": message,
            "id": transactionId
        ]
        let response: OkStatusDTO? = try await apiService.send(
            toEndpoint: "/api/transactions/messages",
            payload: payload
        )
        guard response != nil else { throw NetworkError.badResponse }
    }

    func putAsRead(transactionId: String) async throws {
        let payload: [String: String] = ["id": transactionId]
        let response: OkStatusDTO? = try await apiService.send(
            toEndpoint: "/api/transactions/mark-as-read",
            method: "PUT",
            payload: payload
        )
        guard response != nil else { throw NetworkError.badResponse }
    }
}
