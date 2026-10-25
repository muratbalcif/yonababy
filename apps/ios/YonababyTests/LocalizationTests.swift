import XCTest
@testable import Yonababy

final class LocalizationTests: XCTestCase {
    func testTurkishResourcesResolveFromApplicationBundleInsideTests() {
        XCTAssertEqual(L10n.yonababyappAnaSayfa, "Ana Sayfa")
        XCTAssertEqual(L10n.calendarMonthDecemberShort, "Ara")
        XCTAssertNotEqual(L10n.bundle.bundleURL, Bundle(for: Self.self).bundleURL)
    }

    func testLocalizedTemplatesPreserveArgumentOrderAndPercentCharacters() {
        XCTAssertEqual(L10n.homemodelsHaftaGun("20", "3"), "20. hafta, 3. gün")
        XCTAssertEqual(L10n.watchscreensFormattedValue("50"), "50%")
        XCTAssertEqual(L10n.watchfaceDogumaGunKaldi("100%"), "Doğuma 100% gün kaldı")
    }

    func testCanonicalDhikrValuesRemainStableWhileLabelsResolveThroughResources() {
        let clock = DhikrClockRules.fresh(userId: "user", now: 123)
        XCTAssertEqual(clock.name, "Subhanallah")
        XCTAssertEqual(clock.plist()["name"] as? String, "Subhanallah")
        XCTAssertEqual(DhikrClockRules.displayName(clock.name), L10n.dhikrmodelsSubhanallah)
        XCTAssertEqual(DhikrClockRules.displayName("Kendi zikrim %"), "Kendi zikrim %")
    }
}
