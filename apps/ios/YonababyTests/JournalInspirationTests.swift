import XCTest
@testable import Yonababy

final class JournalInspirationTests: XCTestCase {
    func testEachCategoryOffersFifteenDistinctNonEmptyStarters() {
        let all = JournalInspirationCategory.allCases.flatMap { category in
            let starters = (0..<15).map { JournalInspiration.suggestion(category, index: $0) }
            XCTAssertEqual(Set(starters).count, 15)
            XCTAssertTrue(starters.allSatisfy { !$0.isEmpty })
            return starters
        }
        XCTAssertEqual(Set(all).count, 45)
    }

    func testBrowsingWrapsAndOffersAnotherStarter() {
        XCTAssertEqual(JournalInspiration.suggestion(.letter, index: 0), JournalInspiration.suggestion(.letter, index: 15))
        XCTAssertNotEqual(JournalInspiration.suggestion(.letter, index: 0), JournalInspiration.suggestion(.letter, index: 1))
    }

    func testInsertionPreservesExistingTextAndWhitespace() {
        XCTAssertEqual(JournalInspiration.append(to: "", suggestion: "Bugün sana…"), "Bugün sana…")
        XCTAssertEqual(JournalInspiration.append(to: "Kendi yazım  \n", suggestion: "Bugün sana…"), "Kendi yazım  \n\n\nBugün sana…")
    }

    func testInsertionRespectsApiUtf16LimitWithoutTruncating() {
        XCTAssertNil(JournalInspiration.append(to: String(repeating: "a", count: 3998), suggestion: "x"))
        XCTAssertEqual(JournalInspiration.append(to: String(repeating: "a", count: 3997), suggestion: "x")?.utf16.count, 4000)
        XCTAssertNil(JournalInspiration.append(to: "Anım", suggestion: "  "))
        XCTAssertNil(JournalInspiration.append(to: String(repeating: "😀", count: 1999), suggestion: "x"))
    }
}
