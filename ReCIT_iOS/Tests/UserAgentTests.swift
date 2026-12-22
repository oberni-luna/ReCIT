//
//  UserAgentTests.swift
//  ReCIT_iOSTests
//
//  Created by Olivier Berni on 22/12/2026.
//

import Foundation
import Testing
@testable import ReCIT_iOS

@Suite
struct UserAgentTests {
    @Test
    func `the user agent names the app, its version and the platform`() {
        #expect(URLSession.userAgent == "Ex-libris/\(AppVersion.current.version) (iOS)")
        #expect(!AppVersion.current.version.isEmpty)
    }

    @Test
    func `an API call is sent with the user agent`() async throws {
        let service: APIService = .init(env: .production, session: makeEchoSession())

        let received: [String]? = try await service.fetchData(fromEndpoint: "/probe")

        #expect(received == [URLSession.userAgent])
    }

    @Test
    func `a plain url is fetched with the user agent`() async throws {
        let url: URL = try #require(.init(string: "https://inventaire.io/img/entities/probe"))

        let (data, _): (Data, URLResponse) = try await makeEchoSession().identifiedData(from: url)

        #expect(try JSONDecoder().decode([String].self, from: data) == [URLSession.userAgent])
    }

    @Test
    func `every authentication call is sent with the user agent`() async throws {
        let keychainKey: String = "test.user-agent.\(UUID().uuidString)"
        let cookieStorage: HTTPCookieStorage = .sharedCookieStorage(forGroupContainerIdentifier: keychainKey)
        defer { Keychain.delete(key: keychainKey) }

        try await confirmation(expectedCount: 6) { named in
            let session: URLSession = MockURLProtocol.makeSession { request in
                if request.value(forHTTPHeaderField: "User-Agent") == URLSession.userAgent { named() }
                let url: URL = try #require(request.url)
                let response: HTTPURLResponse = try #require(
                    .init(
                        url: url,
                        statusCode: 200,
                        httpVersion: nil,
                        headerFields: ["Set-Cookie": "inventaire:session=abc; Path=/; Domain=inventaire.io"]
                    )
                )
                return (response, Data("{}".utf8))
            }
            let service: AuthService = .init(
                config: .init(keychainKey: keychainKey),
                cookieStorage: cookieStorage,
                session: session
            )

            try await service.signUp(
                username: "alice",
                email: "alice@example.org",
                password: "secret"
            )
            try await service.login(username: "alice", password: "secret")
            _ = await service.usernameAvailability("alice")
            _ = await service.emailAvailability("alice@example.org")
            _ = await service.requestPasswordReset(email: "alice@example.org")
            await service.logout()
        }
    }

    /// Answers every request with the `User-Agent` it carried, as a JSON array.
    private func makeEchoSession() -> URLSession {
        MockURLProtocol.makeSession { request in
            let url: URL = try #require(request.url)
            let response: HTTPURLResponse = try #require(
                .init(
                    url: url,
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )
            )
            let userAgents: [String] = [request.value(forHTTPHeaderField: "User-Agent")].compactMap(\.self)
            return (response, try JSONEncoder().encode(userAgents))
        }
    }
}
