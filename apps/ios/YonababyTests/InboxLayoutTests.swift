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
