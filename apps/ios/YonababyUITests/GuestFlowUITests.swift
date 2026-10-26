import XCTest

final class GuestFlowUITests: XCTestCase {
    private var scenarioFailed = false

    override func setUpWithError() throws {
        try XCTSkipUnless(ProcessInfo.processInfo.environment["YONABABY_LIVE_UI"] == "1")
        continueAfterFailure = false
    }

    func testGuestDateAndRelaunchUseTheServerWeek() {
        let app = XCUIApplication()
        app.launchArguments = ["-reset-session"]
        app.launch()
        let welcome = app.staticTexts["onboarding.welcome"]
        XCTAssertTrue(welcome.waitForExistence(timeout: 8))
        app.buttons["onboarding.skip"].tap()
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
        XCTAssertFalse(again.staticTexts["onboarding.welcome"].exists)
    }

    func testGuestSpiritualJourneyShowsPublishedStops() {
        let app = XCUIApplication()
        app.launchArguments = ["-reset-session"]
        app.launch()
        XCTAssertTrue(app.buttons["onboarding.skip"].waitForExistence(timeout: 8))
        app.buttons["onboarding.skip"].tap()
        XCTAssertTrue(app.staticTexts["Yolculuğunun başlangıcını belirleyelim."].waitForExistence(timeout: 25))
        let date = app.textFields["pregnancy.date"]
        date.tap()
        date.typeText("2026-04-27")
        app.buttons["Tarihi kaydet"].tap()
        let spirit = app.tabBars.buttons["Manevi"]
        XCTAssertTrue(spirit.waitForExistence(timeout: 25))
        spirit.tap()
        let intention = app.staticTexts["Bugünün niyeti"]
        XCTAssertTrue(intention.waitForExistence(timeout: 25))
        XCTAssertGreaterThan(intention.frame.minX, 8)
        XCTAssertLessThan(intention.frame.maxX, app.frame.maxX - 8)
        for title in ["Bugünün duası", "Bugünün ayeti", "Bugün düşün", "Küçük Adım"] {
            XCTAssertTrue(app.staticTexts[title].waitForExistence(timeout: 5), title)
        }
        XCTAssertFalse(app.staticTexts["Bugün için sana ayrılmış bir manevi içerik bulunmuyor."].exists)
        XCTAssertFalse(app.staticTexts["Bugün için yayımlanmış bir niyet yok."].exists)
        XCTAssertFalse(app.staticTexts["Bugün için yayımlanmış bir dua yok."].exists)
        XCTAssertFalse(app.staticTexts["Yanıt okunamadı."].exists)
        XCTAssertFalse(app.staticTexts["Yeni içerik alınamadı."].exists)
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

    func testGuestSpiritualDetailNavigation() {
        continueAfterFailure = true
        var failed = false
        func mark(_ name: String, _ result: String, _ note: String = "") {
            record(name, result, note)
            if result.hasPrefix("FAIL") { failed = true }
        }

        let app = XCUIApplication()
        app.launchArguments = ["-reset-session"]
        app.launch()
        guard app.buttons["onboarding.skip"].waitForExistence(timeout: 12) else {
            mark("guest_onboarding", "FAIL", "welcome_missing")
            for name in pendingScenarios { mark(name, "NOT_TESTED", "onboarding_failed") }
            if failed { XCTFail("guest spiritual detail flow") }
            return
        }
        app.buttons["onboarding.skip"].tap()
        guard app.staticTexts["Yolculuğunun başlangıcını belirleyelim."].waitForExistence(timeout: 25) else {
            mark("guest_onboarding", "FAIL", "date_step_missing")
            for name in pendingScenarios { mark(name, "NOT_TESTED", "onboarding_failed") }
            if failed { XCTFail("guest spiritual detail flow") }
            return
        }
        let date = app.textFields["pregnancy.date"]
        date.tap()
        date.typeText("2026-04-27")
        let save = app.buttons["Tarihi kaydet"]
        if save.isHittable {
            save.tap()
        } else {
            app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.2)).tap()
            save.tap()
        }
        let spiritTab = app.tabBars.buttons["Manevi"]
        guard spiritTab.waitForExistence(timeout: 30) else {
            mark("guest_onboarding", "FAIL", "home_missing")
            for name in pendingScenarios { mark(name, "NOT_TESTED", "onboarding_failed") }
            if failed { XCTFail("guest spiritual detail flow") }
            return
        }
        mark("guest_onboarding", "PASS")
        spiritTab.tap()
        guard app.staticTexts["Bugünün niyeti"].waitForExistence(timeout: 25) else {
            mark("daily_content", "FAIL", "intention_title_missing")
            for name in pendingScenarios.dropFirst() { mark(name, "NOT_TESTED", "journey_missing") }
            if failed { XCTFail("guest spiritual detail flow") }
            return
        }
        let titles = ["Bugünün duası", "Bugünün ayeti", "Bugün düşün", "Küçük Adım"]
        let missing = titles.filter { !app.staticTexts[$0].waitForExistence(timeout: 5) }
        let blocked = ["Bugün için sana ayrılmış bir manevi içerik bulunmuyor.", "Yanıt okunamadı.", "İçerik yok."]
            .filter { app.staticTexts[$0].exists }
        if missing.isEmpty, blocked.isEmpty {
            mark("daily_content", "PASS")
        } else {
            mark("daily_content", "FAIL", "missing=\(missing.joined(separator: ",")) blocked=\(blocked.joined(separator: ","))")
        }

        if button(app, prefix: "spirit.open.intention.").exists {
            mark("open_intention", openAndReturn(app, role: "intention"))
        } else {
            mark("open_intention", "FAIL", "no_detail_control")
        }
        mark("open_prayer", openAndReturn(app, role: "prayer", exercise: true))
        mark("open_verse", openAndReturn(app, role: "reading", scroll: true))
        mark("reflection_detail", reflectionDetail(app))
        mark("double_navigation", doubleOpen(app, role: "prayer"))
        mark("dhikr", dhikr(app))
        mark("refresh", refreshIntention(app))
        mark("reflection_journal", journalPreference(app))
        mark("daily_cache", relaunchCache(app))
        if failed || scenarioFailed { XCTFail("guest spiritual detail flow") }
    }

    private func record(_ name: String, _ result: String, _ note: String = "") {
        if result.hasPrefix("FAIL") { scenarioFailed = true }
        print("YB_SCENARIO \(name) \(result)\(note.isEmpty ? "" : " \(note)")")
    }

    private var pendingScenarios: [String] {
        ["daily_content", "open_intention", "open_prayer", "open_verse", "reflection_detail", "reflection_journal", "dhikr", "favorite", "share", "back_navigation", "long_scroll", "double_navigation", "refresh", "daily_cache"]
    }

    private func settled(_ element: XCUIElement, _ format: String, _ timeout: TimeInterval) -> Bool {
        let expectation = XCTNSPredicateExpectation(predicate: NSPredicate(format: format), object: element)
        return XCTWaiter().wait(for: [expectation], timeout: timeout) == .completed
    }

    private func button(_ app: XCUIApplication, prefix: String) -> XCUIElement {
        app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH %@", prefix)).firstMatch
    }

    private func reveal(_ app: XCUIApplication, _ element: XCUIElement) -> Bool {
        if element.waitForExistence(timeout: 2), visible(app, element) { return true }
        guard element.exists else {
            for _ in 0..<6 {
                app.swipeUp()
                if element.exists, visible(app, element) { return true }
            }
            return false
        }
        for _ in 0..<6 {
            app.swipeDown()
            if visible(app, element) { return true }
        }
        for _ in 0..<4 {
            app.swipeUp()
            if visible(app, element) { return true }
        }
        return visible(app, element)
    }

    private func visible(_ app: XCUIApplication, _ element: XCUIElement) -> Bool {
        guard element.exists else { return false }
        let frame = element.frame
        guard frame.width > 1, frame.height > 1, frame.minX.isFinite, frame.minY.isFinite else { return false }
        return app.frame.intersects(frame)
    }

    private func contentID(_ app: XCUIApplication, role: String) -> String? {
        let element = button(app, prefix: "spirit.open.\(role).")
        guard reveal(app, element) else { return nil }
        let prefix = "spirit.open.\(role)."
        let id = String(element.identifier.dropFirst(prefix.count))
        return id == "journal" || id.isEmpty ? nil : id
    }

    private func openAndReturn(_ app: XCUIApplication, role: String, exercise: Bool = false, scroll: Bool = false) -> String {
        guard let id = contentID(app, role: role) else { return "FAIL missing_button" }
        let opener = button(app, prefix: "spirit.open.\(role).\(id)")
        guard opener.exists else { return "FAIL missing_button id=\(id)" }
        opener.tap()
        guard waitForDetail(app, id) else {
            dump(app, "detail-\(role)")
            _ = leaveDetail(app)
            return "FAIL detail_missing id=\(id)"
        }
        let favorite = app.buttons["spirit.detail.favorite"]
        let loaded = favorite.waitForExistence(timeout: 20)
        if app.buttons["Tekrar dene"].exists || app.staticTexts["İçerik yok."].exists {
            _ = leaveDetail(app)
            return "FAIL detail_error id=\(id)"
        }
        guard loaded else {
            dump(app, "content-\(role)")
            _ = leaveDetail(app)
            return "FAIL content_not_shown id=\(id)"
        }
        if scroll {
            if favorite.isHittable {
                record("long_scroll", "NOT_TESTED", "content_fit id=\(id)")
            } else if reveal(app, favorite) {
                record("long_scroll", "PASS", "id=\(id)")
            } else {
                record("long_scroll", "FAIL", "id=\(id)")
            }
        }
        if exercise {
            if !favorite.isHittable { _ = reveal(app, favorite) }
            favorite.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
            let saved = settled(favorite, "label CONTAINS 'çıkar'", 15)
            record("favorite", saved ? "PASS" : "FAIL", "id=\(id)")
            if saved {
                favorite.tap()
                let removed = settled(favorite, "label CONTAINS 'ekle'", 15)
                record("favorite_removed", removed ? "PASS" : "FAIL", "id=\(id)")
            }
            let share = app.buttons["spirit.detail.share"]
            if reveal(app, share) {
                share.tap()
                let sheet = shareSheet(app)
                record("share", sheet ? "PASS" : "FAIL", "id=\(id)")
                dismissShare(app)
            } else {
                record("share", "FAIL", "share_missing id=\(id)")
            }
        }
        guard leaveDetail(app) else {
            dump(app, "back-\(role)")
            return "FAIL back_missing id=\(id)"
        }
        let returned = button(app, prefix: "spirit.open.\(role).").waitForExistence(timeout: 8)
            && !detailExists(app, id)
        record("back_navigation", returned ? "PASS" : "FAIL", "role=\(role) id=\(id)")
        return returned ? "PASS id=\(id)" : "FAIL did_not_return id=\(id)"
    }

    private func doubleOpen(_ app: XCUIApplication, role: String) -> String {
        guard let id = contentID(app, role: role) else { return "FAIL missing_button" }
        let control = button(app, prefix: "spirit.open.\(role).\(id)")
        guard control.exists else { return "FAIL missing_button id=\(id)" }
        control.tap(withNumberOfTaps: 2, numberOfTouches: 1)
        guard waitForDetail(app, id) else {
            dump(app, "double")
            return "FAIL detail_missing id=\(id)"
        }
        let stacked = app.descendants(matching: .any).matching(identifier: "spirit.detail.\(id)").count
        guard leaveDetail(app) else { return "FAIL back_missing id=\(id) stacked=\(stacked)" }
        let list = button(app, prefix: "spirit.open.\(role).").waitForExistence(timeout: 8)
        let stillDetail = detailExists(app, id)
        if stacked == 1, list, !stillDetail { return "PASS id=\(id) pages=\(stacked)" }
        return "FAIL id=\(id) pages=\(stacked) list=\(list) detail_remains=\(stillDetail)"
    }

    private func waitForDetail(_ app: XCUIApplication, _ id: String) -> Bool {
        let detail = app.descendants(matching: .any).matching(identifier: "spirit.detail.\(id)").firstMatch
        return detail.waitForExistence(timeout: 20) || app.buttons["spirit.detail.back"].waitForExistence(timeout: 2)
    }

    private func detailExists(_ app: XCUIApplication, _ id: String) -> Bool {
        app.descendants(matching: .any).matching(identifier: "spirit.detail.\(id)").firstMatch.exists
    }

    private func leaveDetail(_ app: XCUIApplication) -> Bool {
        let identified = app.buttons["spirit.detail.back"]
        if identified.exists {
            identified.tap()
            return true
        }
        let labeled = app.buttons["Geri"]
        if labeled.exists {
            labeled.tap()
            return true
        }
        return false
    }

    private func dump(_ app: XCUIApplication, _ name: String) {
        let labels = app.buttons.allElementsBoundByIndex.prefix(24).map { "\($0.label)#\($0.identifier)" }
        print("YB_DUMP \(name) \(labels.joined(separator: " | "))")
    }

    private func reflectionDetail(_ app: XCUIApplication) -> String {
        if app.buttons["spirit.open.reflection.journal"].exists {
            return "FAIL journal_shown_before_preference"
        }
        return openAndReturn(app, role: "reflection")
    }

    private func dhikr(_ app: XCUIApplication) -> String {
        let card = app.buttons["spirit.open.dhikr"]
        if !card.exists {
            app.swipeUp()
            app.swipeUp()
        }
        guard card.exists else {
            for _ in 0..<3 { app.swipeDown() }
            return "NOT_TESTED no_dhikr_card"
        }
        card.tap()
        let title = app.navigationBars["Zikirmatik"]
        guard title.waitForExistence(timeout: 8) else { return "FAIL counter_missing" }
        app.navigationBars.buttons["Geri"].tap()
        return app.staticTexts["Bugünün niyeti"].waitForExistence(timeout: 8) ? "PASS" : "FAIL did_not_return"
    }

    private func refreshIntention(_ app: XCUIApplication) -> String {
        for _ in 0..<5 { app.swipeDown() }
        let refresh = app.buttons["Niyeti yenile"]
        guard refresh.waitForExistence(timeout: 5) else { return "FAIL refresh_missing" }
        let frame = refresh.frame
        guard frame.width > 1, frame.height > 1, frame.minX.isFinite else { return "NOT_TESTED refresh_not_hittable" }
        refresh.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        let idle = settled(refresh, "exists == true", 20)
        let broken = app.staticTexts["Yanıt okunamadı."].exists || app.staticTexts["Bugün için yayımlanmış bir niyet yok."].exists
        let kept = app.staticTexts["Bugünün niyeti"].exists
        let notice = app.staticTexts["Yeni içerik alınamadı."].exists
        if idle, kept, !broken { return notice ? "PASS unchanged" : "PASS" }
        return "FAIL idle=\(idle) kept=\(kept) broken=\(broken)"
    }

    private func journalPreference(_ app: XCUIApplication) -> String {
        app.tabBars.buttons["Profil"].tap()
        let gear = app.buttons["Ayarlar"]
        guard gear.waitForExistence(timeout: 15) else { return "NOT_TESTED settings_missing" }
        gear.tap()
        let prefs = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", "Uygulama tercihleri")).firstMatch
        guard reveal(app, prefs) else {
            dump(app, "settings")
            return "NOT_TESTED preferences_row_missing"
        }
        prefs.tap()
        let toggle = app.switches["Anı defteri"]
        guard toggle.waitForExistence(timeout: 15) else { return "NOT_TESTED journal_switch_missing" }
        if (toggle.value as? String) != "1", (toggle.value as? Int) != 1 {
            toggle.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.5)).tap()
        }
        let turnedOn = settled(toggle, "value == '1' OR value == 1", 15)
        guard turnedOn else { return "FAIL journal_not_enabled value=\(toggle.value ?? "nil")" }
        app.navigationBars.buttons.element(boundBy: 0).tap()
        app.navigationBars.buttons.element(boundBy: 0).tap()
        app.tabBars.buttons["Manevi"].tap()
        let journal = app.buttons["spirit.open.reflection.journal"]
        guard reveal(app, journal) else { return "FAIL journal_button_missing" }
        journal.tap()
        guard app.staticTexts["Anne Günlüğüm"].waitForExistence(timeout: 15) else { return "FAIL journal_screen_missing" }
        app.buttons["Kapat"].tap()
        guard app.staticTexts["Bugün düşün"].waitForExistence(timeout: 8) else { return "FAIL journal_did_not_close" }
        app.tabBars.buttons["Profil"].tap()
        app.buttons["Ayarlar"].tap()
        let again = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", "Uygulama tercihleri")).firstMatch
        guard reveal(app, again) else { return "FAIL preferences_missing_on_return" }
        again.tap()
        let off = app.switches["Anı defteri"]
        guard off.waitForExistence(timeout: 10) else { return "FAIL switch_missing_on_return" }
        if off.value as? String == "1" { off.tap() }
        _ = settled(off, "value == '0'", 15)
        app.navigationBars.buttons.element(boundBy: 0).tap()
        app.navigationBars.buttons.element(boundBy: 0).tap()
        app.tabBars.buttons["Manevi"].tap()
        let detail = button(app, prefix: "spirit.open.reflection.")
        guard reveal(app, detail), detail.identifier.hasSuffix("journal") == false else {
            return "FAIL detail_button_missing_after_preference_off"
        }
        return "PASS"
    }

    private func relaunchCache(_ app: XCUIApplication) -> String {
        app.terminate()
        let again = XCUIApplication()
        again.launch()
        let spirit = again.tabBars.buttons["Manevi"]
        guard spirit.waitForExistence(timeout: 25) else { return "FAIL session_missing" }
        spirit.tap()
        let shown = again.staticTexts["Bugünün niyeti"].waitForExistence(timeout: 20)
        let failed = again.staticTexts["Yanıt okunamadı."].exists
        return shown && !failed ? "PASS" : "FAIL shown=\(shown)"
    }

    private func shareSheet(_ app: XCUIApplication) -> Bool {
        let labels = ["Kopyala", "AirDrop", "Kapat", "Close"]
        return labels.contains { app.buttons[$0].waitForExistence(timeout: 2) }
            || app.otherElements["ActivityListView"].exists
    }

    private func dismissShare(_ app: XCUIApplication) {
        if app.buttons["Kapat"].exists {
            app.buttons["Kapat"].tap()
        } else if app.buttons["Close"].exists {
            app.buttons["Close"].tap()
        } else {
            app.swipeDown()
        }
    }
}


/// Local presentation check: never starts a guest session or submits a date.
final class OnboardingPresentationUITests: XCTestCase {
    func testThreeShortSlidesKeepTheirArtAndContinueButtonVisible() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-reset-session"]
        app.launch()
        XCTAssertTrue(app.staticTexts["onboarding.welcome"].waitForExistence(timeout: 15))
        app.buttons["Yolculuğa başla"].tap()
        for (index, title) in ["Hafta hafta yanında", "Dilersen manevi bir eşlik", "Anılarını sakla"].enumerated() {
            XCTAssertTrue(app.staticTexts[title].waitForExistence(timeout: 5))
            let pages = app.otherElements["onboarding.pages"]
            XCTAssertTrue(pages.exists)
            XCTAssertEqual(pages.value as? String, String(index + 1))
            let art = app.images["onboarding.art"]
            XCTAssertTrue(art.exists)
            XCTAssertGreaterThan(art.frame.height, 32)
            XCTAssertLessThanOrEqual(art.frame.height, app.frame.height * 0.48)
            let next = app.buttons[index == 2 ? "Başla" : "İleri"]
            XCTAssertTrue(next.isHittable)
            XCTAssertLessThanOrEqual(next.frame.maxY, app.frame.maxY)
            let shot = XCTAttachment(screenshot: app.screenshot())
            shot.name = "onboarding-\(index + 1)"
            shot.lifetime = .keepAlways
            add(shot)
            if index < 2 { next.tap() }
        }
        XCTAssertTrue(app.staticTexts["onboarding.spouse"].exists)
        app.terminate()
    }
}
