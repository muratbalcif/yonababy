import XCTest
@testable import Yonababy

final class WeekTopicTests: XCTestCase {
    func testSentencesKeepTheirWordsAndOrder() {
        let text = "Bu hafta büyüme sürer. Kalp atışı düzenlidir. Yaklaşık 14. Haftada belirginleşir. Kemikler sertleşir."
        let items = WeekTopic.items(text, topics: WeekTopic.baby)
        XCTAssertEqual(items.map(\.topic), [.growth, .heart, .bones])
        XCTAssertEqual(items.map(\.text).joined(separator: " "), text)
    }

    func testParagraphsStaySeparateAndEmptyTextHasNoRow() {
        let items = WeekTopic.items("Dinlenmeye zaman ayır.\n\nŞiddetli ağrı olursa doktoruna başvur.", topics: WeekTopic.mother)
        XCTAssertEqual(items.map(\.topic), [.care, .attention])
        XCTAssertTrue(WeekTopic.items("  ", topics: WeekTopic.baby).isEmpty)
    }

    func testArticlesFollowTheBrowsedWeekAndTrimesterLimits() {
        var card = GuideCard(slug: "a", titleTr: "a", summaryTr: "", categorySlug: "", categoryTitleTr: "", readingMinutes: 1, saved: false)
        XCTAssertFalse(card.suits(week: 14))
        card.minPregnancyDay = 98
        card.maxPregnancyDay = 104
        XCTAssertTrue(card.suits(week: 14))
        XCTAssertFalse(card.suits(week: 15))
        XCTAssertEqual([13, 14, 27, 28].map(WeekTopic.trimester), [1, 2, 2, 3])
    }
}
