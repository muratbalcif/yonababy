import XCTest
@testable import Yonababy

final class InboxLayoutTests: XCTestCase {
    func testDaysFollowIstanbulAndKeepReadStateRules() {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul")!
        let now = calendar.date(from: DateComponents(year: 2026, month: 10, day: 11, hour: 1, minute: 30))!
        XCTAssertEqual(InboxKind.day("2026-10-10T22:00:00Z", now: now), .today)
        XCTAssertEqual(InboxKind.day("2026-10-10T20:00:00Z", now: now), .yesterday)
        XCTAssertEqual(InboxKind.day("2026-10-08T10:00:00Z", now: now), .earlier)
        XCTAssertEqual(InboxKind.day("bozuk", now: now), .earlier)
        XCTAssertEqual(InboxKind.Day.today.title, "Bugün")
        XCTAssertEqual(InboxKind.Day.yesterday.title, "Dün")
        XCTAssertEqual(InboxKind.Day.earlier.title, "Daha önce")
        XCTAssertTrue(InboxKind.clock("2026-10-10T22:00:00Z").contains("01:"))
        XCTAssertTrue(InboxKind.matches("FORUM_REPLY", "FORUM"))
        XCTAssertFalse(InboxKind.matches("DAILY_CONTENT", "FORUM"))
    }
}

@MainActor
final class InboxConcurrencyTests: XCTestCase {
    func testMarkReadDoesNotMarkReplacementRowAfterReload() async {
        let transport = PausedInboxTransport()
        let inbox = InboxViewModel(api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { nil }))
        inbox.items = [note("old")]
        let reading = Task { await inbox.markRead("old") }
        await transport.waitForRequest(0)
        inbox.items = [note("replacement")]
        await transport.finish(0, json: #"{"id":"old"}"#)
        await reading.value
        XCTAssertEqual(inbox.items.first?.id, "replacement")
        XCTAssertEqual(inbox.items.first?.isRead, false)
    }

    private func note(_ id: String) -> InboxNote {
        InboxNote(id: id, type: "SYSTEM", title: id, body: "", deepLink: "nur://home", isRead: false, createdAt: "2026-10-25T00:00:00Z")
    }
}

private actor PausedInboxTransport: HTTPTransport {
    private var requests: [(URLRequest, CheckedContinuation<(Data, HTTPURLResponse), Error>)] = []

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        try await withCheckedThrowingContinuation { continuation in
            requests.append((request, continuation))
        }
    }

    func waitForRequest(_ index: Int) async {
        while requests.count <= index { await Task.yield() }
    }

    func finish(_ index: Int, json: String) {
        let (request, continuation) = requests[index]
        continuation.resume(returning: (Data(json.utf8), HTTPURLResponse(url: request.url!, statusCode: 200, httpVersion: nil, headerFields: nil)!))
    }
}
