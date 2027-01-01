//
//  AccountFormModelTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 01/01/2027.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@Suite
@MainActor
struct AccountFormModelTests {
    private typealias RequestPipe = (stream: AsyncStream<Void>, continuation: AsyncStream<Void>.Continuation)

    /// A form whose every request gets the same answer. Its keychain key and cookie jar are its own.
    /// With `requests`, each request is announced there, and its answer held back a moment.
    private func makeForm(
        status: Int = 200,
        body: String = "{}",
        requests: AsyncStream<Void>.Continuation? = nil
    ) -> AccountFormModel {
        let key: String = "test.account.\(UUID().uuidString)"
        let session: URLSession = MockURLProtocol.makeSession { request in
            if let requests {
                requests.yield()
                Thread.sleep(forTimeInterval: 0.2)
            }
            guard
                let url = request.url,
                let response = HTTPURLResponse(
                    url: url,
                    statusCode: status,
                    httpVersion: nil,
                    headerFields: nil
                )
            else {
                throw URLError(.badURL)
            }
            return (response, Data(body.utf8))
        }
        return .init(
            authModel: .init(
                authService: .init(
                    config: .init(keychainKey: key),
                    cookieStorage: .sharedCookieStorage(forGroupContainerIdentifier: key),
                    session: session
                )
            )
        )
    }

    @Test
    func `the return key goes through the address only when creating an account`() {
        #expect(AccountField.username.next(in: .createAccount) == .email)
        #expect(AccountField.username.next(in: .signIn) == .password)
        #expect(AccountField.email.next(in: .createAccount) == .password)
        #expect(AccountField.password.next(in: .createAccount) == nil)
        #expect(AccountField.password.next(in: .signIn) == nil)
    }

    @Test
    func `what is typed stays when the other tab is picked`() {
        let form: AccountFormModel = makeForm()
        form.username = "alix"
        form.password = "secret"

        form.tab = .createAccount
        form.tab = .signIn

        #expect(form.username == "alix")
        #expect(form.password == "secret")
    }

    @Test
    func `creating an account waits for the three fields`() async {
        let form: AccountFormModel = makeForm()
        form.tab = .createAccount
        form.username = "alix"
        await form.checkUsername()
        form.password = "secret"
        #expect(form.canSubmit == false)

        form.email = "alix@example.org"
        await form.checkEmail()
        #expect(form.canSubmit)
    }

    @Test
    func `a name already taken holds the button back and says so under the name`() async {
        let form: AccountFormModel = makeForm(
            status: 400,
            body: #"{"message":"this username is already used"}"#
        )
        form.tab = .createAccount
        form.username = "alix"
        await form.checkUsername()

        #expect(form.message(for: .username) != nil)
        #expect(form.canSubmit == false)

        form.tab = .signIn
        #expect(form.message(for: .username) == nil)
    }

    @Test
    func `a refused sign-in is said under the form until something is typed`() async {
        let form: AccountFormModel = makeForm(status: 401)
        form.username = "alix"
        form.password = "wrong"

        await form.submit()
        #expect(form.formMessage == AuthFailure.invalidCredentials.message)
        #expect(form.message(for: .password) == nil)

        form.password = "wrongs"
        #expect(form.formMessage == nil)
    }

    @Test
    func `a check cut short by a tab change is asked again`() async {
        let pipe: RequestPipe = AsyncStream.makeStream()
        var iterator: AsyncStream<Void>.Iterator = pipe.stream.makeAsyncIterator()
        let form: AccountFormModel = makeForm(
            status: 400,
            body: #"{"message":"this username is already used"}"#,
            requests: pipe.continuation
        )
        form.tab = .createAccount
        form.username = "alix"
        let check: Task<Void, Never> = .init { await form.checkUsername() }
        await iterator.next()
        check.cancel()
        await check.value
        #expect(form.message(for: .username) == nil)

        await form.checkUsername()
        await iterator.next()
        #expect(form.message(for: .username) != nil)
    }

    @Test
    func `a failure that arrives after a tab change is dropped`() async {
        let pipe: RequestPipe = AsyncStream.makeStream()
        var iterator: AsyncStream<Void>.Iterator = pipe.stream.makeAsyncIterator()
        let form: AccountFormModel = makeForm(status: 401, requests: pipe.continuation)
        form.username = "alix"
        let submission: Task<Void, Never> = .init { await form.submit() }
        await iterator.next()
        form.tab = .createAccount
        await submission.value

        #expect(form.failure == nil)
    }

    @Test
    func `a taken address is said under the address alone`() async {
        let form: AccountFormModel = makeForm(
            status: 400,
            body: #"{"message":"this email is already used"}"#
        )
        form.tab = .createAccount
        await form.submit()

        #expect(form.failedField == .email)
        #expect(form.message(for: .email) == AuthFailure.emailTaken.message)
        #expect(form.formMessage == nil)
    }

    @Test
    func `too many attempts are said under the form and a check without an answer holds nothing back`() async {
        let form: AccountFormModel = makeForm(status: 429)
        form.tab = .createAccount
        form.username = "alix"
        form.email = "alix@example.org"
        form.password = "secret"
        await form.checkUsername()
        await form.checkEmail()
        #expect(form.canSubmit)

        await form.submit()
        #expect(form.failedField == nil)
        #expect(form.formMessage == AuthFailure.rateLimited.message)
    }
}
