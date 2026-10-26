import AuthenticationServices
import XCTest
@testable import Yonababy

@MainActor
final class AuthNoticeTests: XCTestCase {
    func testOpeningJournalStartsTheListInItsOriginatingTab() {
        let model = AppModel(tokens: MemoryTokenStore(), transport: NoticeTransport(), push: QuietPush())
        model.tab = .home
        model.journalEditor.beginCreate()
        model.journalEditor.body = "Old draft"
        model.journalDetail.open(JournalEntry(id: "old", displayTitle: "Old entry"))
        model.openJournal()
        XCTAssertEqual(model.tab, .home)
        XCTAssertTrue(model.journalOpen)
        XCTAssertFalse(model.journalEditor.editing)
        XCTAssertNil(model.journalDetail.entry)
        model.closeJournal()
        XCTAssertEqual(model.tab, .home)
    }

    func testOpeningJournalFromSpiritPreservesTheSpiritTab() {
        let model = AppModel(tokens: MemoryTokenStore(), transport: NoticeTransport(), push: QuietPush())
        model.tab = .spirit
        model.openJournal()
        XCTAssertEqual(model.tab, .spirit)
        model.closeJournal()
        XCTAssertEqual(model.tab, .spirit)
    }

    func testPushSyncCannotRegisterAgainWhileLogoutIsPending() async {
        let notices = MemoryNoticePreferences()
        notices.saveChoice("allow")
        notices.saveServerDevice(id: "device-row", token: "old-token", userId: "user-1")
        let tokens = MemoryTokenStore()
        tokens.save(StoredTokens(accessToken: "access-1", refreshToken: "refresh-1"))
        let push = QuietPush()
        push.status = .authorized
        push.registrationToken = "ios:" + String(repeating: "c", count: 80)
        let transport = PausedLogoutTransport()
        let model = AppModel(tokens: tokens, transport: transport, notices: notices, push: push)
        model.session = Session(userId: "user-1", displayName: nil, status: "active", accessToken: "access-1", refreshToken: "refresh-1")
        let logout = Task { await model.leave() }
        await transport.waitForLogout()
        await model.syncRegisteredPush()
        let registrations = await transport.registrations
        XCTAssertEqual(registrations, 0)
        await transport.finishLogout()
        await logout.value
        XCTAssertNil(model.session)
        XCTAssertNil(notices.serverDeviceId())
    }

    func testTokenSyncDoesNotPromptAfterSkippingNotifications() async {
        let notices = MemoryNoticePreferences()
        notices.saveChoice("skip")
        let push = QuietPush()
        push.status = .authorized
        let transport = NoticeTransport()
        let model = AppModel(tokens: MemoryTokenStore(), transport: transport, notices: notices, push: push)
        model.session = Session(userId: "user-1", displayName: nil, status: "active", accessToken: "a", refreshToken: "b")
        await model.syncRegisteredPush()
        XCTAssertEqual(push.requests, 0)
        XCTAssertTrue(transport.calls.allSatisfy { $0.url?.path == "/api/v1/ads/settings" })
    }

    func testOptedInTokenChangeUpdatesTheExistingDeviceRegistration() async {
        let notices = MemoryNoticePreferences()
        notices.saveChoice("allow")
        notices.saveServerDevice(id: "device-row", token: "ios:" + String(repeating: "a", count: 80), userId: "user-1")
        let push = QuietPush()
        push.status = .authorized
        push.registrationToken = "ios:" + String(repeating: "b", count: 80)
        let transport = NoticeTransport()
        transport.script["POST /api/v1/notifications/devices"] = [(Data(#"{"id":"device-row"}"#.utf8), 201)]
        let model = AppModel(tokens: MemoryTokenStore(), transport: transport, notices: notices, push: push)
        model.session = Session(userId: "user-1", displayName: nil, status: "active", accessToken: "a", refreshToken: "b")
        await model.syncRegisteredPush()
        await model.syncRegisteredPush()
        XCTAssertEqual(transport.calls.filter { $0.url?.path == "/api/v1/notifications/devices" }.count, 1)
        XCTAssertEqual(notices.savedToken(), push.registrationToken)
        XCTAssertEqual(push.requests, 0)
    }

    func testRegisterPostsTheExistingEndpoint() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/auth/register"] = [(authBody(), 201)]
        transport.script["GET /api/v1/pregnancy"] = [(Data(), 204)]
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: transport, push: QuietPush())
        model.email = "ada@example.com"
        model.password = "long-password"
        model.displayName = "Ada"
        await model.register()
        XCTAssertEqual(model.step, .date)
        XCTAssertEqual(transport.calls.first { $0.url?.path == "/api/v1/auth/register" }?.url?.path, "/api/v1/auth/register")
    }

    func testRefreshKeepsTheSessionAfterAnExpiredAccessToken() async {
        let store = MemoryTokenStore()
        store.save(StoredTokens(accessToken: "stale", refreshToken: "refresh-token-value-1"))
        let transport = NoticeTransport()
        transport.script["GET /api/v1/me"] = [
            (Data(#"{"message":"Oturum doğrulanamadı."}"#.utf8), 401),
            (Data(#"{"id":"user-1","displayName":"Ada","status":"active"}"#.utf8), 200),
        ]
        transport.script["POST /api/v1/auth/refresh"] = [(
            Data(#"{"user":{"id":"user-1","displayName":"Ada","status":"active"},"tokens":{"accessToken":"access-2","refreshToken":"refresh-token-value-2"}}"#.utf8),
            200
        )]
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport, push: QuietPush())
        await model.restoreSession()
        XCTAssertEqual(model.session?.userId, "user-1")
        XCTAssertEqual(store.read()?.accessToken, "access-2")
        XCTAssertEqual(model.session?.refreshToken, "refresh-token-value-2")
        XCTAssertTrue(model.entered)
    }

    func testRefreshNetworkFailureDoesNotClearTheSession() async {
        let store = MemoryTokenStore()
        store.save(StoredTokens(accessToken: "stale", refreshToken: "refresh-token-value-1"))
        let transport = NoticeTransport()
        transport.script["GET /api/v1/me"] = [(Data(#"{"message":"Oturum doğrulanamadı."}"#.utf8), 401)]
        transport.faults.insert("POST /api/v1/auth/refresh")
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport, push: QuietPush())
        await model.restoreSession()
        XCTAssertEqual(store.read()?.accessToken, "stale")
        XCTAssertEqual(model.notice, "Bağlantı kurulamadı. Oturum duruyor.")
        XCTAssertTrue(model.entered)
    }

    func testFailedGuestGoogleCompletionKeepsTheIdentityForRetry() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/auth/upgrade-guest"] = [(Data(#"{"code":"upgrade_rejected","message":"retry"}"#.utf8), 409)]
        let identity = ScriptedIdentity()
        identity.googleResult = .token("firebase-id-token-value-long-enough", nil)
        let model = guestModel(transport: transport, identity: identity)
        await model.google()
        XCTAssertTrue(model.googleRegistrationPending)
        model.displayName = "Ada"
        await model.completeGoogleRegistration()
        XCTAssertEqual(model.session?.status, "guest")
        XCTAssertTrue(model.googleRegistrationPending)
        transport.script["POST /api/v1/auth/upgrade-guest"] = [(authBody(id: "guest-1", status: "active"), 200)]
        transport.script["GET /api/v1/pregnancy"] = [(Data(), 204)]
        await model.completeGoogleRegistration()
        XCTAssertEqual(model.session?.status, "active")
        XCTAssertFalse(model.googleRegistrationPending)
    }

    func testLeavingGoogleCompletionClearsThePendingIdentity() async {
        let identity = ScriptedIdentity()
        identity.googleResult = .token("firebase-id-token-value-long-enough", nil)
        let model = AppModel(tokens: MemoryTokenStore(), transport: NoticeTransport(), identity: identity, push: QuietPush())
        await model.google()
        XCTAssertTrue(model.googleRegistrationPending)
        model.step = .login
        XCTAssertFalse(model.googleRegistrationPending)
        model.step = .register
        XCTAssertFalse(model.googleRegistrationPending)
    }

    func testGooglePickerIsSerializedAndLogoutDiscardsItsLateResult() async {
        let identity = PausedGoogleIdentity()
        let model = AppModel(tokens: MemoryTokenStore(), transport: NoticeTransport(), identity: identity, push: QuietPush())
        let first = Task { await model.google() }
        await identity.waitUntilStarted()
        XCTAssertTrue(model.busy)
        await model.google()
        let calls = await identity.calls
        XCTAssertEqual(calls, 1)
        model.signOut()
        await identity.finish()
        await first.value
        XCTAssertNil(model.session)
        XCTAssertFalse(model.googleRegistrationPending)
        XCTAssertEqual(model.step, .welcome)
        XCTAssertFalse(model.busy)
    }

    func testLogoutClearsPrivateScreensAndQueuedPhotos() async {
        let model = AppModel(tokens: MemoryTokenStore(), transport: NoticeTransport(), push: QuietPush())
        seedPrivateScreens(model)
        model.signOut()
        assertPrivateScreensCleared(model)
    }

    func testAccountSwitchClearsPrivateScreensEvenWhenTheNewAccountIsOffline() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/auth/login"] = [(authBody(id: "account-b", status: "active"), 200)]
        transport.faults.insert("GET /api/v1/pregnancy")
        let model = AppModel(tokens: MemoryTokenStore(), transport: transport, push: QuietPush())
        model.session = Session(userId: "account-a", displayName: "A", status: "active", accessToken: "a", refreshToken: "a")
        seedPrivateScreens(model)
        await model.login()
        XCTAssertEqual(model.session?.userId, "account-b")
        assertPrivateScreensCleared(model)
    }

    func testLatePrenatalLoadCannotRestoreThePreviousAccountsBoard() async {
        let transport = PausedPrivateTransport(path: "/api/v1/prenatal-tests", reply: Data(#"{"pregnancyId":"account-a","gestationalDay":20,"week":2,"day":6,"disclaimerTr":"","disclaimerEn":"","upcoming":[],"scheduled":[],"completed":[],"resultPending":[],"doctorRecommended":[],"calendar":[]}"#.utf8))
        let model = AppModel(tokens: MemoryTokenStore(), transport: transport, push: QuietPush())
        let loading = Task { await model.prenatalScreen.load() }
        await transport.waitUntilStarted()
        model.signOut()
        await transport.finish()
        await loading.value
        XCTAssertNil(model.prenatalScreen.board)
        XCTAssertNil(model.prenatalScreen.error)
    }

    func testLateBagLoadCannotRestoreThePreviousAccountsBag() async {
        let transport = PausedPrivateTransport(path: "/api/v1/hospital-bag", reply: Data(#"{"pregnancyId":"account-a","disclaimerTr":"","disclaimerEn":"","packedCount":1,"totalCount":1,"categories":[]}"#.utf8))
        let model = AppModel(tokens: MemoryTokenStore(), transport: transport, push: QuietPush())
        let loading = Task { await model.bagScreen.load() }
        await transport.waitUntilStarted()
        model.signOut()
        await transport.finish()
        await loading.value
        XCTAssertNil(model.bagScreen.bag)
        XCTAssertNil(model.bagScreen.error)
    }

    private func seedPrivateScreens(_ model: AppModel) {
        model.prenatalScreen.board = PrenatalBoard(pregnancyId: "a", gestationalDay: 20, week: 2, day: 6, disclaimerTr: "", disclaimerEn: "", upcoming: [], scheduled: [], completed: [], resultPending: [], doctorRecommended: [], calendar: [])
        model.bagScreen.bag = HospitalBag(pregnancyId: "a", disclaimerTr: "", disclaimerEn: "", packedCount: 1, totalCount: 1, categories: [])
        model.storyScreen.title = "A private story"
        model.storyScreen.photos = ["a": [Data([1])]]
        model.journalPhotos.stage(Data([2]))
        model.journalEditor.body = "A private draft"
    }

    private func assertPrivateScreensCleared(_ model: AppModel, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertNil(model.prenatalScreen.board, file: file, line: line)
        XCTAssertNil(model.bagScreen.bag, file: file, line: line)
        XCTAssertEqual(model.storyScreen.title, BirthRules.defaultTitle, file: file, line: line)
        XCTAssertTrue(model.storyScreen.photos.isEmpty, file: file, line: line)
        XCTAssertTrue(model.journalPhotos.queued.isEmpty, file: file, line: line)
        XCTAssertTrue(model.journalEditor.body.isEmpty, file: file, line: line)
    }

    func testGoogleWithoutConfigurationDoesNotCreateASession() async {
        let model = AppModel(
            tokens: MemoryTokenStore(),
            baseURL: APIConfiguration.fallback,
            transport: NoticeTransport(),
            identity: UnavailableIdentity(),
            push: QuietPush()
        )
        await model.google()
        XCTAssertNil(model.session)
        XCTAssertEqual(model.notice, googleUnconfigured)
    }

    func testGoogleSchemeWithoutSdkDoesNotSucceed() async {
        let model = AppModel(
            tokens: MemoryTokenStore(),
            baseURL: APIConfiguration.fallback,
            transport: NoticeTransport(),
            identity: UnavailableIdentity(clientID: "client.apps.googleusercontent.com", urlSchemes: ["com.googleusercontent.apps.client"]),
            push: QuietPush()
        )
        await model.google()
        XCTAssertNil(model.session)
        XCTAssertEqual(model.notice, googleNotLinked)
    }

    func testPasswordResetShowsTheServerMessageAndKeepsA503AsFailure() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/auth/password-reset/request"] = [(
            Data(#"{"code":"email_not_configured","message":"Parola sıfırlama e-postası yapılandırılmadı."}"#.utf8),
            503
        )]
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: transport, push: QuietPush())
        model.email = "ada@example.com"
        await model.requestPasswordReset()
        XCTAssertEqual(model.notice, "Parola sıfırlama e-postası yapılandırılmadı.")
        XCTAssertNil(model.session)
    }

    func testPasswordResetConfirmUsesTheExistingEndpoint() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/auth/password-reset/confirm"] = [(Data(#"{"reset":true}"#.utf8), 200)]
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: transport, push: QuietPush())
        model.resetToken = "reset-token-value-123456"
        model.password = "long-password"
        await model.confirmPasswordReset()
        XCTAssertEqual(model.step, .login)
        XCTAssertEqual(model.notice, "Parola güncellendi. Giriş yapabilirsin.")
    }

    func testLaunchDoesNotRequestNotificationPermission() async {
        let push = QuietPush()
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: NoticeTransport(), push: push)
        await model.restoreSession()
        XCTAssertEqual(push.requests, 0)
        XCTAssertFalse(model.explainNotices)
        XCTAssertTrue(showNoticeOffer(choice: nil, notificationsEnabled: false))
        XCTAssertFalse(showNoticeOffer(choice: "skip", notificationsEnabled: false))
    }

    func testGrantedPermissionRegistersAValidTokenOnce() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/notifications/devices"] = [(Data(#"{"id":"device-row"}"#.utf8), 201)]
        let store = MemoryTokenStore()
        store.save(StoredTokens(accessToken: "access-1", refreshToken: "refresh-1"))
        let push = QuietPush()
        push.status = .authorized
        push.registrationToken = "ios:" + String(repeating: "b", count: 80)
        let notices = MemoryNoticePreferences()
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport, notices: notices, push: push)
        model.session = Session(userId: "user-1", displayName: nil, status: "active", accessToken: "access-1", refreshToken: "refresh-1")
        await model.enableNotices()
        await model.enableNotices()
        XCTAssertEqual(transport.calls.filter { $0.url?.path == "/api/v1/notifications/devices" }.count, 1)
        XCTAssertEqual(notices.serverDeviceId(), "device-row")
        XCTAssertNil(model.notice)
        let device = transport.calls.first { $0.url?.path == "/api/v1/notifications/devices" }
        let body = String(data: device?.httpBody ?? Data(), encoding: .utf8) ?? ""
        XCTAssertTrue(body.contains("\"platform\":\"IOS\""))
        XCTAssertTrue(body.contains("\"deviceId\":\"ios-install-1\""))
    }

    func testMissingTokenIsNotReportedAsRegistered() async {
        let transport = NoticeTransport()
        let push = QuietPush()
        push.status = .authorized
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: transport, push: push)
        model.session = Session(userId: "user-1", displayName: nil, status: "active", accessToken: "a", refreshToken: "b")
        await model.enableNotices()
        XCTAssertTrue(transport.calls.allSatisfy { $0.url?.path == "/api/v1/ads/settings" })
        XCTAssertEqual(model.notice, "Bildirim jetonu alınamadı. Kayıt yapılmadı.")
    }

    func testDeviceRegistrationFailureStaysVisible() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/notifications/devices"] = [(Data(#"{"message":"Cihaz kaydı yapılamadı."}"#.utf8), 400)]
        let push = QuietPush()
        push.status = .authorized
        push.registrationToken = "ios:" + String(repeating: "c", count: 80)
        let notices = MemoryNoticePreferences()
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: transport, notices: notices, push: push)
        model.session = Session(userId: "user-1", displayName: nil, status: "active", accessToken: "a", refreshToken: "b")
        await model.enableNotices()
        XCTAssertEqual(model.notice, "Cihaz kaydı yapılamadı.")
        XCTAssertNil(notices.serverDeviceId())
    }

    func testDeniedPermissionDoesNotRegisterOrPromptAgain() async {
        let transport = NoticeTransport()
        let push = QuietPush()
        push.status = .denied
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: transport, push: push)
        await model.enableNotices()
        await model.enableNotices()
        XCTAssertEqual(push.requests, 0)
        XCTAssertTrue(transport.calls.allSatisfy { $0.url?.path == "/api/v1/ads/settings" })
        XCTAssertEqual(model.notice, "Bildirimler kapalı. iOS Ayarlar üzerinden açabilirsin.")
    }

    func testForegroundShowsABannerAndBackgroundTapWaitsForNavigation() async {
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: NoticeTransport(), push: QuietPush())
        model.entered = true
        model.foreground = true
        model.deliver(id: "n1", title: "Hafta", body: "Yeni içerik", link: "nur://pregnancy/week/12", showBanner: true)
        XCTAssertEqual(model.banner?.title, "Hafta")
        XCTAssertEqual(model.tab, .home)
        model.openBanner()
        XCTAssertEqual(model.tab, .baby)
        model.tab = .home
        model.foreground = false
        model.entered = false
        model.deliver(id: "n2", title: "Hafta", body: "Yeni içerik", link: "nur://profile", showBanner: false)
        XCTAssertNil(model.banner)
        XCTAssertEqual(model.tab, .home)
        model.entered = true
        model.applyPendingForTest()
        XCTAssertEqual(model.tab, .profile)
    }

    func testPendingLinkOpensWhenNavigationBecomesReadyAndDuplicatesAreIgnored() async {
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: NoticeTransport(), push: QuietPush())
        model.entered = false
        model.deliver(id: "n3", title: "Profil", body: "", link: "nur://profile", showBanner: false)
        model.deliver(id: "n3", title: "Profil", body: "", link: "nur://profile", showBanner: false)
        XCTAssertEqual(model.tab, .home)
        model.entered = true
        model.applyPendingForTest()
        XCTAssertEqual(model.tab, .profile)
        model.deliver(id: "bad", title: "", body: "", link: "https://example.com", showBanner: false)
        XCTAssertEqual(model.tab, .profile)
    }

    func testGuestAppleUpgradeKeepsTheSameUserAndHidesTheAppleToken() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/auth/upgrade-guest"] = [(authBody(id: "guest-1", status: "active"), 200)]
        transport.script["GET /api/v1/pregnancy"] = [(Data(), 204)]
        let identity = ScriptedIdentity()
        identity.appleResult = .ready("firebase-id-token-value-long-enough", "Ada")
        let model = guestModel(transport: transport, identity: identity)
        await model.apple(identityToken: "apple-identity-token-value", rawNonce: "raw-nonce-value", displayName: "Ada")
        XCTAssertEqual(model.session?.userId, "guest-1")
        XCTAssertEqual(model.session?.status, "active")
        let upgrade = transport.calls.first { $0.url?.path == Endpoint.upgradeGuest }
        let body = String(data: upgrade?.httpBody ?? Data(), encoding: .utf8) ?? ""
        XCTAssertTrue(body.contains("\"method\":\"firebase\""))
        XCTAssertTrue(body.contains("firebase-id-token-value-long-enough"))
        XCTAssertTrue(body.contains("Ada"))
        XCTAssertFalse(body.contains("apple-identity-token-value"))
        XCTAssertFalse(body.contains("raw-nonce-value"))
        XCTAssertEqual(upgrade?.value(forHTTPHeaderField: "Authorization"), "Bearer access-guest")
        XCTAssertFalse(transport.calls.contains { $0.url?.path == Endpoint.firebase })
    }

    func testGuestAppleWithoutANameDoesNotCallTheApi() async {
        let transport = NoticeTransport()
        let identity = ScriptedIdentity()
        identity.appleResult = .ready("firebase-id-token-value-long-enough", nil)
        let model = guestModel(transport: transport, identity: identity)
        await model.apple(identityToken: "apple-identity-token-value", rawNonce: "raw-nonce-value", displayName: " ")
        XCTAssertEqual(model.notice, appleNeedsName)
        XCTAssertTrue(authCalls(transport).isEmpty)
        XCTAssertEqual(model.session?.userId, "guest-1")
        XCTAssertEqual(model.session?.status, "guest")
    }

    func testAppleFailureAndConflictLeaveTheGuestSession() async {
        let failedTransport = NoticeTransport()
        let failedIdentity = ScriptedIdentity()
        failedIdentity.appleResult = .failed("Apple ile giriş tamamlanamadı. Tekrar deneyebilirsin.")
        let failed = guestModel(transport: failedTransport, identity: failedIdentity)
        await failed.apple(identityToken: "apple-identity-token-value", rawNonce: "raw-nonce-value", displayName: "Ada")
        XCTAssertTrue(authCalls(failedTransport).isEmpty)
        XCTAssertEqual(failed.session?.status, "guest")
        XCTAssertEqual(failed.notice, "Apple ile giriş tamamlanamadı. Tekrar deneyebilirsin.")

        let transport = NoticeTransport()
        transport.script["POST /api/v1/auth/upgrade-guest"] = [(
            Data(#"{"code":"google_account_not_linked","message":"Bu e-posta mevcut bir hesapla otomatik birleştirilmedi."}"#.utf8),
            409
        )]
        let identity = ScriptedIdentity()
        identity.appleResult = .ready("firebase-id-token-value-long-enough", "Ada")
        let model = guestModel(transport: transport, identity: identity)
        model.entered = false
        await model.apple(identityToken: "apple-identity-token-value", rawNonce: "raw-nonce-value", displayName: "Ada")
        XCTAssertEqual(model.session?.userId, "guest-1")
        XCTAssertEqual(model.session?.status, "guest")
        XCTAssertEqual(model.notice, "Bu e-posta mevcut bir hesapla otomatik birleştirilmedi.")
        XCTAssertFalse(model.entered)
    }

    func testAppleSignInWithoutAGuestPostsTheFirebaseEndpoint() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/auth/firebase"] = [(authBody(id: "user-9", status: "active"), 200)]
        transport.script["GET /api/v1/pregnancy"] = [(Data(), 204)]
        let identity = ScriptedIdentity()
        identity.appleResult = .ready("firebase-id-token-value-long-enough", "Ada")
        let model = AppModel(tokens: MemoryTokenStore(), baseURL: APIConfiguration.fallback, transport: transport, identity: identity, push: QuietPush())
        await model.apple(identityToken: "apple-identity-token-value", rawNonce: "raw-nonce-value", displayName: "Ada")
        XCTAssertEqual(model.session?.userId, "user-9")
        XCTAssertEqual(authCalls(transport).first?.url?.path, Endpoint.firebase)
        XCTAssertFalse(transport.calls.contains { $0.url?.path == Endpoint.upgradeGuest })
    }

    func testGuestGoogleUpgradeUsesTheSameFirebaseAccountPath() async {
        let transport = NoticeTransport()
        transport.script["POST /api/v1/auth/upgrade-guest"] = [(authBody(id: "guest-1", status: "active"), 200)]
        transport.script["GET /api/v1/pregnancy"] = [(Data(), 204)]
        let identity = ScriptedIdentity()
        identity.googleResult = .token("firebase-id-token-value-long-enough", "Ada")
        let model = guestModel(transport: transport, identity: identity)
        await model.google()
        XCTAssertEqual(model.session?.userId, "guest-1")
        XCTAssertEqual(authCalls(transport).first?.url?.path, Endpoint.upgradeGuest)
        XCTAssertFalse(transport.calls.contains { $0.url?.path == Endpoint.firebase })
    }

    func testAppleNonceHashAndCancelStayDistinctFromAName() {
        XCTAssertEqual(
            AppleSignInNonce.sha256("hello"),
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824"
        )
        XCTAssertNotEqual(AppleSignInNonce.sha256("hello"), "hello")
        XCTAssertTrue(AppleAuthorization.isCancel(ASAuthorizationError(.canceled)))
        XCTAssertFalse(AppleAuthorization.isCancel(ASAuthorizationError(.failed)))
        let user = "apple-name-test-\(UUID().uuidString)"
        defer { UserDefaults.standard.removeObject(forKey: "apple.displayName.\(user)") }
        XCTAssertNil(AppleGivenName.resolve(nil, user: user, typed: " "))
        AppleGivenName.remember("Ada Yonca", user: user)
        XCTAssertEqual(AppleGivenName.resolve(nil, user: user, typed: ""), "Ada Yonca")
    }

    private func guestModel(transport: NoticeTransport, identity: ScriptedIdentity) -> AppModel {
        let tokens = MemoryTokenStore()
        tokens.save(StoredTokens(accessToken: "access-guest", refreshToken: "refresh-guest"))
        let model = AppModel(
            tokens: tokens,
            baseURL: APIConfiguration.fallback,
            transport: transport,
            identity: identity,
            push: QuietPush()
        )
        model.session = Session(
            userId: "guest-1",
            displayName: nil,
            status: "guest",
            accessToken: "access-guest",
            refreshToken: "refresh-guest"
        )
        return model
    }

    private func authCalls(_ transport: NoticeTransport) -> [URLRequest] {
        transport.calls.filter { $0.url?.path.hasPrefix("/api/v1/auth") == true }
    }
}

private final class ScriptedIdentity: IdentityGateway, @unchecked Sendable {
    var appleResult: AppleAttempt = .failed(appleUnconfigured)
    var googleResult: GoogleAttempt = .cancelled

    func google() async -> GoogleAttempt { googleResult }

    func apple(identityToken: String, rawNonce: String, displayName: String?) async -> AppleAttempt {
        appleResult
    }
}

private func authBody(id: String, status: String) -> Data {
    Data("""
    {"user":{"id":"\(id)","displayName":"Ada","status":"\(status)"},"tokens":{"accessToken":"access-next","refreshToken":"refresh-next"}}
    """.utf8)
}

private actor PausedLogoutTransport: HTTPTransport {
    private var started = false
    private var waiter: CheckedContinuation<Void, Never>?
    private var release: CheckedContinuation<Void, Never>?
    private(set) var registrations = 0

    func waitForLogout() async {
        if started { return }
        await withCheckedContinuation { waiter = $0 }
    }

    func finishLogout() { release?.resume(); release = nil }

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        if request.url?.path == Endpoint.logout {
            started = true
            waiter?.resume()
            waiter = nil
            await withCheckedContinuation { release = $0 }
        }
        if request.httpMethod == "POST", request.url?.path == Endpoint.devices {
            registrations += 1
            return (Data(#"{"id":"device-row"}"#.utf8), HTTPURLResponse(url: request.url!, statusCode: 201, httpVersion: nil, headerFields: nil)!)
        }
        return (Data(), HTTPURLResponse(url: request.url!, statusCode: 204, httpVersion: nil, headerFields: nil)!)
    }
}

private final class NoticeTransport: HTTPTransport, @unchecked Sendable {
    private let lock = NSLock()
    private var stored: [URLRequest] = []
    var calls: [URLRequest] {
        lock.lock()
        defer { lock.unlock() }
        return stored
    }
    var script: [String: [(Data, Int)]] = [:]
    var faults: Set<String> = []

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let key = (request.httpMethod ?? "GET") + " " + (request.url?.path ?? "")
        lock.lock()
        stored.append(request)
        let fault = faults.contains(key)
        var queued = script[key] ?? []
        let next = queued.isEmpty ? (Data(), 404) : queued.removeFirst()
        script[key] = queued
        lock.unlock()
        if fault {
            throw URLError(.notConnectedToInternet)
        }
        return (next.0, HTTPURLResponse(url: request.url!, statusCode: next.1, httpVersion: nil, headerFields: nil)!)
    }
}

private final class QuietPush: PushClient, @unchecked Sendable {
    var status = PushAuthorization.notDetermined
    var registrationToken: String?
    var requests = 0

    func authorization() async -> PushAuthorization { status }
    func requestAuthorization() async -> PushAuthorization {
        requests += 1
        return status
    }
    func token() async -> String? { registrationToken }
}

private func authBody() -> Data {
    Data(#"{"user":{"id":"user-1","displayName":"Ada","status":"active"},"tokens":{"accessToken":"access-1","refreshToken":"refresh-1"}}"#.utf8)
}


private actor PausedGoogleIdentity: IdentityGateway {
    private(set) var calls = 0
    private var waiter: CheckedContinuation<Void, Never>?
    private var completion: CheckedContinuation<GoogleAttempt, Never>?
    func waitUntilStarted() async {
        if calls > 0 { return }
        await withCheckedContinuation { waiter = $0 }
    }
    func google() async -> GoogleAttempt {
        calls += 1
        if calls > 1 { return .cancelled }
        waiter?.resume()
        waiter = nil
        return await withCheckedContinuation { completion = $0 }
    }
    func finish() {
        completion?.resume(returning: .token("firebase-id-token-value-long-enough", nil))
        completion = nil
    }
    func apple(identityToken: String, rawNonce: String, displayName: String?) async -> AppleAttempt { .failed(appleUnconfigured) }
}

private actor PausedPrivateTransport: HTTPTransport {
    let path: String
    let reply: Data
    private var started = false
    private var waiter: CheckedContinuation<Void, Never>?
    private var completion: CheckedContinuation<Void, Never>?
    init(path: String, reply: Data) { self.path = path; self.reply = reply }
    func waitUntilStarted() async {
        if started { return }
        await withCheckedContinuation { waiter = $0 }
    }
    func finish() { completion?.resume(); completion = nil }
    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        guard request.url?.path == path else {
            return (Data(), HTTPURLResponse(url: request.url!, statusCode: 204, httpVersion: nil, headerFields: nil)!)
        }
        started = true
        waiter?.resume()
        waiter = nil
        await withCheckedContinuation { completion = $0 }
        return (reply, HTTPURLResponse(url: request.url!, statusCode: 200, httpVersion: nil, headerFields: nil)!)
    }
}
