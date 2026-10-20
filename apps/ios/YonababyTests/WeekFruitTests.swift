import XCTest
import UIKit
@testable import Yonababy

final class WeekFruitTests: XCTestCase {
    func testUsesOnlyProvidedWeeksWithoutFillingGaps() {
        XCTAssertEqual((0...41).filter { WeekFruit.forWeek($0) != nil },
                       [4,5,6,7,8,9,10,11,12,13,14,15,16,17,19,20,22,23,24,35,36,40])
    }
    func testUsesTheFirstAlternativeAndDistinctAssets() {
        XCTAssertEqual(WeekFruit.forWeek(4)?.name, "Haşhaş tohumu")
        XCTAssertEqual(WeekFruit.forWeek(7)?.name, "Yaban mersini")
        XCTAssertEqual(WeekFruit.forWeek(12)?.name, "Misket limonu")
        XCTAssertEqual(WeekFruit.forWeek(17)?.name, "Nar")
        XCTAssertEqual(Set((0...41).compactMap { WeekFruit.forWeek($0)?.assetName }).count, 22)
    }
    func testSelectionNeverReusesAnotherWeeksFruit() {
        XCTAssertEqual(WeekFruit.forWeek(16)?.name, "Avokado")
        XCTAssertNil(WeekFruit.forWeek(18))
        XCTAssertEqual(WeekFruit.forWeek(19)?.name, "Mango")
        XCTAssertEqual(WeekFruit.forWeek(40)?.name, "Karpuz")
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
