import XCTest
@testable import Yonababy

@MainActor
final class SessionFlowTests: XCTestCase {
    func testGuestStoresTokensAndTreatsMissingPregnancyAsADateStep() async {
        let store = MemoryTokenStore()
        let transport = SessionTransport()
        transport.handlers["POST /api/v1/auth/guest"] = (authJSON(), 201)
        transport.handlers["GET /api/v1/pregnancy"] = (Data(), 204)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        await model.continueAsGuest()
        XCTAssertEqual(model.step, .date)
        XCTAssertNil(model.notice)
        XCTAssertFalse(model.entered)
        XCTAssertEqual(store.read()?.accessToken, "access-1")
        XCTAssertEqual(store.read()?.refreshToken, "refresh-1")
        XCTAssertFalse(transport.calls.contains { $0.url?.absoluteString.contains("access-1") == true })
    }

    func testLoginFailureStaysSignedOutWithoutPuttingThePasswordInTheURL() async {
        let store = MemoryTokenStore()
        let transport = SessionTransport()
        transport.handlers["POST /api/v1/auth/login"] = (Data(#"{"code":"invalid_credentials","message":"E-posta veya parola hatalı."}"#.utf8), 401)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        model.email = "ada@example.com"
        model.password = "wrong-pass"
        await model.login()
        XCTAssertEqual(model.notice, "E-posta veya parola hatalı.")
        XCTAssertNil(store.read())
        XCTAssertNil(model.session)
        let request = transport.calls.first { $0.url?.path == "/api/v1/auth/login" }
        XCTAssertFalse(request?.url?.absoluteString.contains("wrong-pass") == true)
        XCTAssertNil(request?.value(forHTTPHeaderField: "Authorization"))
        let body = String(data: request?.httpBody ?? Data(), encoding: .utf8) ?? ""
        XCTAssertTrue(body.contains("\"password\":\"wrong-pass\""), body)
    }

    func testRestoreKeepsAValidSession() async {
        let store = MemoryTokenStore()
        store.save(StoredTokens(accessToken: "access-1", refreshToken: "refresh-1"))
        let transport = SessionTransport()
        transport.handlers["GET /api/v1/me"] = (Data(#"{"id":"user-1","displayName":"Ada","status":"active"}"#.utf8), 200)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        await model.restoreSession()
        XCTAssertEqual(model.session?.userId, "user-1")
        XCTAssertEqual(model.session?.displayName, "Ada")
        XCTAssertTrue(model.entered)
        XCTAssertEqual(store.read()?.accessToken, "access-1")
    }

    func testInvalidTokenSignsOut() async {
        let store = MemoryTokenStore()
        store.save(StoredTokens(accessToken: "stale", refreshToken: "stale-refresh"))
        let transport = SessionTransport()
        transport.handlers["GET /api/v1/me"] = (Data(#"{"message":"Oturum doğrulanamadı."}"#.utf8), 401)
        transport.handlers["POST /api/v1/auth/refresh"] = (Data(#"{"message":"Oturum doğrulanamadı."}"#.utf8), 401)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        await model.restoreSession()
        XCTAssertNil(store.read())
        XCTAssertNil(model.session)
        XCTAssertFalse(model.entered)
        XCTAssertEqual(model.step, .welcome)
    }

    func testNetworkFailureKeepsTheStoredSession() async {
        let store = MemoryTokenStore()
        store.save(StoredTokens(accessToken: "access-1", refreshToken: "refresh-1"))
        let transport = SessionTransport()
        transport.fault = URLError(.notConnectedToInternet)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        await model.restoreSession()
        XCTAssertTrue(model.entered)
        XCTAssertNil(model.session)
        XCTAssertEqual(store.read()?.accessToken, "access-1")
        XCTAssertEqual(model.notice, "Bağlantı kurulamadı. Oturum duruyor.")
    }

    func testPregnancyNetworkFailureDoesNotOpenTheDateStep() async {
        let store = MemoryTokenStore()
        let transport = SessionTransport()
        transport.handlers["POST /api/v1/auth/guest"] = (authJSON(), 201)
        transport.allow = ["POST /api/v1/auth/guest"]
        transport.fault = URLError(.notConnectedToInternet)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        await model.continueAsGuest()
        XCTAssertNotEqual(model.step, .date)
        XCTAssertTrue(model.entered)
        XCTAssertEqual(store.read()?.accessToken, "access-1")
        XCTAssertEqual(model.notice, "Gebelik bilgisi alınamadı.")
    }

    func testSavedPregnancyShowsTheServerWeek() async throws {
        let store = MemoryTokenStore()
        let transport = SessionTransport()
        transport.handlers["POST /api/v1/auth/guest"] = (authJSON(), 201)
        transport.handlers["GET /api/v1/pregnancy"] = (Data(), 204)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        await model.continueAsGuest()
        transport.handlers["POST /api/v1/pregnancy"] = (Data(#"{"week":9,"day":2,"dueDate":"2026-10-08"}"#.utf8), 201)
        transport.handlers["GET /api/v1/pregnancy"] = (Data(#"{"week":9,"day":2}"#.utf8), 200)
        transport.handlers["GET /api/v1/daily"] = (Data(#"{"item":{"title":"Bugünün yazısı","summary":"Kısa"}}"#.utf8), 200)
        transport.handlers["GET /api/v1/journal?limit=1"] = (Data(#"{"items":[{"id":"j1","displayTitle":"Anı"}]}"#.utf8), 200)
        transport.handlers["GET /api/v1/content/journey"] = (Data(#"{"date":"2026-10-10","intention":{"id":"i1","title":"Niyet"}}"#.utf8), 200)
        transport.handlers["GET /api/v1/pregnancy/weeks/9"] = (Data(#"{"content":{"babyDevelopment":"Sunucu notu"}}"#.utf8), 200)
        model.dateKind = "lastPeriod"
        model.dateText = "2026-08-01"
        await model.saveDate()
        await model.loadHome()
        XCTAssertEqual(model.board?.week, 9)
        XCTAssertEqual(model.board?.day, 2)
        XCTAssertEqual(model.board?.development, "Sunucu notu")
        let saved = transport.calls.last { $0.httpMethod == "POST" && $0.url?.path == "/api/v1/pregnancy" }
        let body = String(data: saved?.httpBody ?? Data(), encoding: .utf8) ?? ""
        XCTAssertTrue(body.contains("\"kind\":\"lastPeriod\""))
        XCTAssertTrue(body.contains("\"date\":\"2026-08-01\""))
        XCTAssertTrue(transport.calls.contains { $0.url?.path == "/api/v1/pregnancy/weeks/9" })
        XCTAssertFalse(transport.calls.contains { $0.url?.path == "/api/v1/home" })
    }

    func testFirstPregnancyStoresOpenSpiritAndDoesNotFlipAClosedChoice() async {
        let store = MemoryTokenStore()
        let transport = SessionTransport()
        transport.handlers["POST /api/v1/auth/guest"] = (authJSON(), 201)
        transport.handlers["GET /api/v1/pregnancy"] = (Data(), 204)
        transport.handlers["POST /api/v1/pregnancy"] = (Data(#"{"week":9,"day":2}"#.utf8), 201)
        transport.handlers["GET /api/v1/preferences"] = (Data(#"{"growth":true,"spirit":true,"care":true,"journal":false}"#.utf8), 200)
        transport.handlers["PATCH /api/v1/preferences"] = (Data(#"{"growth":true,"spirit":true,"care":true,"journal":false}"#.utf8), 200)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        await model.continueAsGuest()
        model.dateText = "2026-08-01"
        await model.saveDate()
        let patch = transport.calls.last { $0.httpMethod == "PATCH" && $0.url?.path == "/api/v1/preferences" }
        let body = String(data: patch?.httpBody ?? Data(), encoding: .utf8) ?? ""
        XCTAssertTrue(body.contains("\"spirit\":true"), body)
        XCTAssertFalse(body.contains("access-1"))

        transport.calls.removeAll()
        transport.handlers["GET /api/v1/preferences"] = (Data(#"{"growth":true,"spirit":false,"care":true,"journal":false}"#.utf8), 200)
        transport.handlers["GET /api/v1/pregnancy"] = (Data(), 204)
        model.dateText = "2026-08-02"
        await model.saveDate()
        XCTAssertFalse(transport.calls.contains { $0.httpMethod == "PATCH" && $0.url?.path == "/api/v1/preferences" })
    }

    func testGuestJourneyReachesTheWatchOnTheSameContract() async {
        // This assertion must not be satisfied by an earlier run's disk cache.
        let cache = JourneyDayCache(defaults: .standard)
        cache.clear(userId: "guest-watch")
        defer { cache.clear(userId: "guest-watch") }
        let store = MemoryTokenStore()
        let transport = SessionTransport()
        let watch = RecordingWatch()
        let day = IstanbulDay.key(for: Date())
        transport.handlers["POST /api/v1/auth/guest"] = (Data(#"{"user":{"id":"guest-watch","displayName":null,"status":"guest"},"tokens":{"accessToken":"access-1","refreshToken":"refresh-1"}}"#.utf8), 201)
        transport.handlers["GET /api/v1/pregnancy"] = (Data(), 204)
        transport.handlers["POST /api/v1/pregnancy"] = (Data(#"{"week":9,"day":2}"#.utf8), 201)
        transport.handlers["GET /api/v1/preferences"] = (Data(#"{"growth":true,"spirit":true,"care":true,"journal":false}"#.utf8), 200)
        transport.handlers["PATCH /api/v1/preferences"] = (Data(#"{"growth":true,"spirit":true,"care":true,"journal":false}"#.utf8), 200)
        transport.handlers["GET /api/v1/content/journey"] = (Data(#"{"date":"\#(day)","intention":{"id":"i1","title":"Niyet","body":"Gövde"}}"#.utf8), 200)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport, watch: watch)
        await model.continueAsGuest()
        model.dateText = "2026-08-01"
        await model.saveDate()
        XCTAssertEqual(model.session?.status, "guest", model.notice ?? "")
        XCTAssertEqual(watch.spirit?.intentionId, "i1")
        XCTAssertEqual(watch.spirit?.day, day)
        XCTAssertTrue(transport.calls.contains { $0.url?.path == "/api/v1/content/journey" })
    }

    func testKeychainRoundTripDoesNotLeaveTheFixture() {
        let store = KeychainTokenStore()
        store.clear()
        let status = store.save(StoredTokens(accessToken: "access-fixture", refreshToken: "refresh-fixture"))
        XCTAssertEqual(status, errSecSuccess, "Keychain durumu \(status)")
        XCTAssertEqual(store.read()?.accessToken, "access-fixture")
        XCTAssertEqual(store.read()?.refreshToken, "refresh-fixture")
        store.clear()
        XCTAssertNil(store.read())
    }
}

final class LiveApiTests: XCTestCase {
    func testGuestPregnancyAndRejectedLoginAgainstProduction() async throws {
        try XCTSkipUnless(ProcessInfo.processInfo.environment["YONABABY_LIVE_API"] == "1")
        let store = MemoryTokenStore()
        let transport = CountingTransport()
        let api = APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { store.read()?.accessToken })
        let session = try await AuthRepository(api: api).guest()
        store.save(StoredTokens(accessToken: session.accessToken, refreshToken: session.refreshToken))
        let me: MeBody = try await api.get("/api/v1/me")
        XCTAssertEqual(me.id, session.userId)
        let empty: PregnancyProfile? = try await api.getIfPresent("/api/v1/pregnancy")
        XCTAssertNil(empty)
        let home = HomeRepository(api: api, journeyCache: JourneyDayCache())
        let saved = try await home.savePregnancy(kind: "lastPeriod", date: "2026-08-01")
        let again = try await home.pregnancy()
        XCTAssertEqual(again?.week, saved.week)
        XCTAssertEqual(again?.day, saved.day)
        let board = try await home.load(userId: session.userId)
        _ = try await home.load(userId: session.userId)
        XCTAssertEqual(board.week, saved.week)
        XCTAssertEqual(board.day, saved.day)
        XCTAssertEqual(transport.paths.filter { $0 == "/api/v1/content/journey" }.count, 1)
        XCTAssertFalse(transport.paths.contains("/api/v1/home"))
        let anonymous = APIClient(baseURL: APIConfiguration.fallback, transport: URLSessionTransport(), accessToken: { nil })
        do {
            _ = try await AuthRepository(api: anonymous).login(email: "ios-check-invalid@example.com", password: "not-a-real-password")
            XCTFail("Hatalı giriş kabul edildi")
        } catch let failure as APIFailure {
            XCTAssertEqual(failure.status, 401)
            XCTAssertFalse(failure.message.isEmpty)
            XCTAssertFalse(failure.message.contains("not-a-real-password"))
        }
        let rejected = APIClient(baseURL: APIConfiguration.fallback, transport: URLSessionTransport(), accessToken: { "not-a-token" })
        do {
            let _: MeBody = try await rejected.get("/api/v1/me")
            XCTFail("Geçersiz belirteç kabul edildi")
        } catch let failure as APIFailure {
            XCTAssertEqual(failure.status, 401)
        }
    }
}

private final class RecordingWatch: WatchPublishing {
    var spirit: WatchSpiritDraft?
    var onOpen: ((URL) -> Void)?
    var onDhikr: ((DhikrClock) -> Void)?
    func activate() {}
    func publish(userId: String, status: String, board: HomeBoard) {}
    func publishSpirit(userId: String, draft: WatchSpiritDraft) { spirit = draft }
    func sendDhikr(_ clock: DhikrClock) {}
    func fail(userId: String) {}
    func clear() {}
}

private final class SessionTransport: HTTPTransport, @unchecked Sendable {
    var calls: [URLRequest] = []
    var handlers: [String: (Data, Int)] = [:]
    var fault: Error?
    var allow: Set<String> = []

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        calls.append(request)
        let path = request.url?.path ?? ""
        let query = request.url?.query.map { "?\($0)" } ?? ""
        let key = (request.httpMethod ?? "GET") + " " + path + query
        if let fault, !allow.contains(key) {
            throw fault
        }
        let (data, status) = handlers[key] ?? (Data(), 404)
        let response = HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!
        return (data, response)
    }
}

private final class CountingTransport: HTTPTransport, @unchecked Sendable {
    var paths: [String] = []

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        paths.append(request.url?.path ?? "")
        return try await URLSessionTransport().send(request)
    }
}

private func authJSON() -> Data {
    Data(#"{"user":{"id":"user-1","displayName":null,"status":"guest"},"tokens":{"accessToken":"access-1","refreshToken":"refresh-1"}}"#.utf8)
}

