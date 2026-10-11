import XCTest
@testable import Yonababy

final class RefreshConcurrencyTests: XCTestCase {
    func testConcurrentExpiredRequestsBothRetryWithOneRefresh() async throws {
        let tokens = MemoryTokenStore()
        tokens.save(StoredTokens(accessToken: "stale", refreshToken: "refresh-1"))
        let transport = ExpiringTransport(staleRequests: 2)
        let api = DependencyContainer(tokens: tokens, transport: transport).api
        async let first: RefreshReply = api.get("/api/v1/first")
        async let second: RefreshReply = api.get("/api/v1/second")
        let replies = try await (first, second)
        XCTAssertTrue(replies.0.ok)
        XCTAssertTrue(replies.1.ok)
        let count = await transport.refreshCount
        XCTAssertEqual(count, 1)
    }

    func testPhotoUploadRetriesIdenticalBytesAfterRefresh() async throws {
        let tokens = MemoryTokenStore()
        tokens.save(StoredTokens(accessToken: "stale", refreshToken: "refresh-1"))
        let transport = ExpiringTransport(staleRequests: 1)
        let api = DependencyContainer(tokens: tokens, transport: transport).api
        let bytes = Data([0, 1, 255, 2])
        let reply: RefreshReply = try await api.postBytes("/api/v1/photos", body: bytes, contentType: "image/jpeg")
        XCTAssertTrue(reply.ok)
        let uploads = await transport.uploads
        XCTAssertEqual(uploads.count, 2)
        XCTAssertTrue(uploads.allSatisfy { $0.httpBody == bytes })
        XCTAssertTrue(uploads.allSatisfy { $0.value(forHTTPHeaderField: "Content-Type") == "image/jpeg" })
    }
}

private struct RefreshReply: Decodable { var ok: Bool }

private actor ExpiringTransport: HTTPTransport {
    private let expected: Int
    private var staleCount = 0
    private var waiters: [CheckedContinuation<Void, Never>] = []
    private(set) var refreshCount = 0
    private(set) var uploads: [URLRequest] = []

    init(staleRequests: Int) { expected = staleRequests }

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        if request.url?.path == "/api/v1/auth/refresh" {
            refreshCount += 1
            return response(request, status: 200, body: #"{"user":{"id":"user-1","status":"active"},"tokens":{"accessToken":"fresh","refreshToken":"refresh-2"}}"#)
        }
        if request.url?.path == "/api/v1/photos" { uploads.append(request) }
        if request.value(forHTTPHeaderField: "Authorization") == "Bearer stale" {
            staleCount += 1
            if staleCount < expected {
                await withCheckedContinuation { waiters.append($0) }
            } else {
                waiters.forEach { $0.resume() }
                waiters = []
            }
            return response(request, status: 401, body: #"{"message":"expired"}"#)
        }
        return response(request, status: 200, body: #"{"ok":true}"#)
    }

    private func response(_ request: URLRequest, status: Int, body: String) -> (Data, HTTPURLResponse) {
        (Data(body.utf8), HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!)
    }
}
