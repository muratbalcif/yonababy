import XCTest
@testable import Yonababy

final class SettingsCatalogTests: XCTestCase {
    func testSettingsMenuMatchesTheAndroidOrder() {
        XCTAssertEqual(
            SettingsCatalog.menu,
            ["Hesap ve güvenlik", "Bildirimler", "Uygulama tercihleri", "Gizlilik", "Yardım ve destek", "Hakkında"]
        )
        XCTAssertEqual(SettingsCatalog.questions.count, 10)
        XCTAssertEqual(SettingsCatalog.questions.first?.0, "Gebelik haftam nasıl hesaplanıyor?")
        XCTAssertEqual(SettingsCatalog.questions.last?.0, "yonababy tıbbi danışmanlık verir mi?")
        XCTAssertEqual(SettingsCatalog.dailyCategories.count, 8)
        XCTAssertEqual(SettingsCatalog.noticeTypes.first?.0, "push")
    }

    func testPasswordChangeRulesMatchTheAccountScreen() {
        XCTAssertEqual(SettingsCatalog.passwordChangeError(current: "", next: "YeniParola123", again: "YeniParola123"), "Mevcut parolayı yaz.")
        XCTAssertEqual(
            SettingsCatalog.passwordChangeError(current: "EskiParola123", next: "kisa", again: "kisa"),
            "Parola en az 12 karakter olmalı ve harf ile rakam içermelidir."
        )
        XCTAssertEqual(
            SettingsCatalog.passwordChangeError(current: "EskiParola123", next: "YeniParola123", again: "BaskaParola123"),
            "Yeni parolalar aynı değil."
        )
        XCTAssertEqual(
            SettingsCatalog.passwordChangeError(current: "EskiParola123", next: "EskiParola123", again: "EskiParola123"),
            "Yeni parola mevcut paroladan farklı olmalı."
        )
        XCTAssertNil(SettingsCatalog.passwordChangeError(current: "EskiParola123", next: "YeniParola123", again: "YeniParola123"))
    }

    func testPrivacyLinkAndInboxTitleStayPlain() {
        XCTAssertEqual(SettingsCatalog.httpsPolicyURL(" https://yonababy.com/gizlilik-politikasi ")?.absoluteString, "https://yonababy.com/gizlilik-politikasi")
        XCTAssertNil(SettingsCatalog.httpsPolicyURL("http://yonababy.com/gizlilik-politikasi"))
        XCTAssertEqual(SettingsCatalog.inboxTitle(unread: 0), "Gelen bildirimler")
        XCTAssertEqual(SettingsCatalog.inboxTitle(unread: 2), "Gelen bildirimler (2)")
        XCTAssertEqual(SettingsCatalog.versionLine(" 1.4 "), "Sürüm 1.4")
        XCTAssertEqual(ProfileCopy.verification(false), "E-posta henüz doğrulanmamış.")
        XCTAssertNil(ProfileCopy.verification(nil))
    }

    func testNoticeClockAndDeletionRules() {
        for text in ["00:05", "09:00", "23:59"] {
            XCTAssertEqual(NoticeClock.text(NoticeClock.date(text)), text)
        }
        for status in [nil, "rejected", "cancelled"] { XCTAssertTrue(ProfileCopy.canRequestDeletion(status)) }
        for status in ["pending", "in_progress", "completed"] { XCTAssertFalse(ProfileCopy.canRequestDeletion(status)) }
    }
}
