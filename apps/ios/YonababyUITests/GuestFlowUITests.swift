import XCTest

final class GuestFlowUITests: XCTestCase {
    override func setUpWithError() throws {
        try XCTSkipUnless(ProcessInfo.processInfo.environment["YONABABY_LIVE_UI"] == "1")
        continueAfterFailure = false
    }

    func testGuestDateAndRelaunchUseTheServerWeek() {
        let app = XCUIApplication()
        app.launchArguments = ["-reset-session"]
        app.launch()
        let welcome = app.staticTexts["İçindeki mucizeyle tanışmaya hazır mısın?"]
        XCTAssertTrue(welcome.waitForExistence(timeout: 8))
        app.buttons["Misafir olarak devam et"].tap()
        XCTAssertTrue(app.staticTexts["Yolculuğunun başlangıcını belirleyelim."].waitForExistence(timeout: 25))
        let date = app.textFields["pregnancy.date"]
        date.tap()
        date.typeText("2026-08-01")
        app.buttons["Tarihi kaydet"].tap()
        let week = app.staticTexts.matching(NSPredicate(format: "label CONTAINS '. hafta'")).firstMatch
        XCTAssertTrue(week.waitForExistence(timeout: 25))
        let label = week.label
        app.terminate()
        let again = XCUIApplication()
        again.launch()
        XCTAssertTrue(again.staticTexts[label].waitForExistence(timeout: 25))
        XCTAssertFalse(again.staticTexts["İçindeki mucizeyle tanışmaya hazır mısın?"].exists)
    }

    func testRejectedLoginShowsTheServerMessage() {
        let app = XCUIApplication()
        app.launchArguments = ["-reset-session"]
        app.launch()
        app.buttons["Giriş yap"].tap()
        let email = app.textFields["login.email"]
        XCTAssertTrue(email.waitForExistence(timeout: 5))
        email.tap()
        email.typeText("ios-check-invalid@example.com")
        let password = app.secureTextFields["login.password"]
        password.tap()
        password.typeText("not-a-real-password")
        app.buttons["Giriş yap"].tap()
        XCTAssertTrue(app.staticTexts["E-posta veya parola hatalı."].waitForExistence(timeout: 20))
    }
}
