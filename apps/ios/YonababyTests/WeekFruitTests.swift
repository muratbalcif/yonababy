import XCTest
import UIKit
@testable import Yonababy

final class WeekFruitTests: XCTestCase {
    func testCoversEveryWeekFromTheFirstComparison() {
        XCTAssertEqual((0...41).filter { WeekFruit.forWeek($0) != nil },
                       Array(4...41))
    }
    func testUsesTheFirstAlternativeAndDistinctAssets() {
        XCTAssertEqual(WeekFruit.forWeek(4)?.name, "Haşhaş tohumu")
        XCTAssertEqual(WeekFruit.forWeek(7)?.name, "Yaban mersini")
        XCTAssertEqual(WeekFruit.forWeek(12)?.name, "Misket limonu")
        XCTAssertEqual(WeekFruit.forWeek(17)?.name, "Nar")
        XCTAssertEqual(Set((0...41).compactMap { WeekFruit.forWeek($0)?.assetName }).count, 22)
    }
    func testMissingWeeksKeepTheLastFruitUntilTheNextMapping() {
        XCTAssertEqual(WeekFruit.forWeek(16)?.name, "Avokado")
        XCTAssertEqual(WeekFruit.forWeek(18)?.name, "Nar")
        XCTAssertEqual(WeekFruit.forWeek(19)?.name, "Mango")
        XCTAssertEqual(WeekFruit.forWeek(40)?.name, "Karpuz")
        for (week, name) in [(21, "Muz"), (25, "Kavun"), (34, "Kavun"), (35, "Ananas"), (37, "Papaya"), (39, "Papaya"), (41, "Karpuz")] {
            XCTAssertEqual(WeekFruit.forWeek(week)?.name, name)
        }
        XCTAssertNil(WeekFruit.forWeek(3))
        XCTAssertNil(WeekFruit.forWeek(-1))
        XCTAssertNil(WeekFruit.forWeek(42))
    }
    func testAllCatalogImagesAreBundled() {
        for week in 0...41 {
            guard let fruit = WeekFruit.forWeek(week) else { continue }
            XCTAssertNotNil(UIImage(named: fruit.assetName), "Missing image for week \(week)")
        }
    }
}
