import XCTest
@testable import Yonababy

final class FoundationTests: XCTestCase {
    func testDeepLinksMatchTheExistingContract() {
        XCTAssertEqual(DeepLinkParser.parse("nur://home"), .home)
        XCTAssertEqual(DeepLinkParser.parse("nur://notifications"), .inbox)
        XCTAssertEqual(DeepLinkParser.parse("nur://profile/security"), .security)
        XCTAssertEqual(DeepLinkParser.parse("nur://pregnancy/week/12"), .week(12))
        XCTAssertNil(DeepLinkParser.parse("nur://pregnancy/week/42"))
        XCTAssertEqual(DeepLinkParser.parse("nur://forum/topic/abc/reply/def"), .forum(topic: "abc", reply: "def"))
        XCTAssertEqual(DeepLinkParser.parse("nur://couple"), .couple)
        XCTAssertNil(DeepLinkParser.parse("https://yonababy.com"))
    }

    func testSpouseIntroIsASlideWithoutAnInviteAction() {
        XCTAssertEqual(onboardingSlides.map(\.art), [
            "onboarding_growth",
            "onboarding_spirit",
            "onboarding_journal",
            "onboarding_family",
        ])
        let spouse = onboardingSlides[3]
        XCTAssertEqual(spouse.title, "Bu yolculuk birlikte daha güzel 💕")
        XCTAssertFalse(spouse.body.contains("Eşimi Davet Et"))
        XCTAssertTrue(spouse.note.contains("eşinizle paylaşabilirsiniz"))
        XCTAssertEqual(coupleSurface(accountRequired: true, ownedStatus: nil, joined: false), .account)
        XCTAssertEqual(coupleSurface(accountRequired: false, ownedStatus: "pending", joined: false), .pending)
        XCTAssertEqual(coupleSurface(accountRequired: false, ownedStatus: "active", joined: false), .linked)
        XCTAssertEqual(coupleSurface(accountRequired: false, ownedStatus: nil, joined: true), .linked)
        XCTAssertEqual(coupleSurface(accountRequired: false, ownedStatus: nil, joined: false), .invite)
    }

    func testIstanbulDayCrossesMidnight() {
        var parts = DateComponents()
        parts.calendar = Calendar(identifier: .gregorian)
        parts.timeZone = TimeZone(identifier: "UTC")
        parts.year = 2026
        parts.month = 10
        parts.day = 9
        parts.hour = 22
        let date = parts.date!
        XCTAssertEqual(IstanbulDay.key(for: date), "2026-10-10")
    }

    func testPushDraftStaysEmptyWithoutAToken() {
        XCTAssertNil(PushRegistration.draft(deviceId: "device", fcmToken: nil))
        XCTAssertNil(PushRegistration.draft(deviceId: "device-1", fcmToken: "abc"))
        let token = "ios:" + String(repeating: "a", count: 80)
        XCTAssertEqual(PushRegistration.draft(deviceId: "device-1", fcmToken: token)?.platform, "IOS")
    }

    func testSessionRejectsABodyWithoutTokens() {
        let body = AuthBody(user: AuthUserBody(id: "user", displayName: nil, status: "active"), tokens: nil)
        XCTAssertNil(Session.make(body))
    }

    func testClientReadsEmptyPregnancyAndErrorText() async throws {
        let transport = ScriptTransport()
        transport.handlers["GET /api/v1/pregnancy"] = (Data(), 204)
        transport.handlers["GET /api/v1/missing"] = (Data(#"{"message":"Kayıt yok"}"#.utf8), 404)
        let api = APIClient(baseURL: URL(string: "https://api.yonababy.com")!, transport: transport, accessToken: { nil })
        let profile: PregnancyProfile? = try await api.getIfPresent("/api/v1/pregnancy")
        XCTAssertNil(profile)
        do {
            let _: DailyPage = try await api.get("/api/v1/missing")
            XCTFail("Hata yanıtı geçti")
        } catch let failure as APIFailure {
            XCTAssertEqual(failure.status, 404)
            XCTAssertEqual(failure.message, "Kayıt yok")
        }
    }

    func testHomeKeepsTheServerWeekAndCachesTheJourney() async throws {
        let transport = ScriptTransport()
        transport.handlers["GET /api/v1/pregnancy"] = (json(#"{"week":12,"day":3,"babyName":"Nur"}"#), 200)
        transport.handlers["GET /api/v1/daily"] = (json(#"{"date":"2026-10-10","item":{"id":"d1","title":"Bugün","summary":"Kısa not"}}"#), 200)
        transport.handlers["GET /api/v1/journal?limit=1"] = (json(#"{"items":[{"id":"j1","displayTitle":"İlk anı"}]}"#), 200)
        transport.handlers["GET /api/v1/content/journey"] = (json(#"{"date":"2026-10-10","intention":{"id":"i1","title":"Sakin bir niyet"}}"#), 200)
        transport.handlers["GET /api/v1/pregnancy/weeks/12"] = (json(#"{"content":{"babyDevelopment":"Sunucudaki not"}}"#), 200)
        let api = APIClient(baseURL: URL(string: "https://api.yonababy.com")!, transport: transport, accessToken: { "token" })
        let home = HomeRepository(api: api, journeyCache: JourneyDayCache())
        let first = try await home.load(userId: "user", now: Date())
        let second = try await home.load(userId: "user", now: Date())
        XCTAssertEqual(first.week, 12)
        XCTAssertEqual(first.day, 3)
        XCTAssertEqual(first.development, "Sunucudaki not")
        XCTAssertEqual(second.intentionTitle, "Sakin bir niyet")
        XCTAssertEqual(transport.calls.filter { $0.contains("/content/journey") }.count, 1)
        XCTAssertFalse(transport.calls.contains { $0.contains("/api/v1/home") })
    }

    func testJourneyCacheChangesWithTheDayAndTheUser() async throws {
        let transport = ScriptTransport()
        transport.handlers["GET /api/v1/pregnancy"] = (json(#"{"week":12,"day":1}"#), 200)
        transport.handlers["GET /api/v1/daily"] = (json(#"{"item":{"title":"Bugün"}}"#), 200)
        transport.handlers["GET /api/v1/journal?limit=1"] = (json(#"{"items":[]}"#), 200)
        transport.handlers["GET /api/v1/pregnancy/weeks/12"] = (json(#"{"content":{"summary":"Not"}}"#), 200)
        transport.queues["GET /api/v1/content/journey"] = [
            (json(#"{"date":"2026-10-10","intention":{"id":"a","title":"Niyet A"}}"#), 200),
            (json(#"{"date":"2026-10-11","intention":{"id":"b","title":"Niyet B"}}"#), 200),
            (json(#"{"date":"2026-10-11","intention":{"id":"c","title":"Niyet C"}}"#), 200),
        ]
        let home = HomeRepository(
            api: APIClient(baseURL: URL(string: "https://api.yonababy.com")!, transport: transport, accessToken: { "token" }),
            journeyCache: JourneyDayCache()
        )
        let first = try await home.load(userId: "user-a", now: utc(2026, 10, 10, 12))
        let sameDay = try await home.load(userId: "user-a", now: utc(2026, 10, 10, 18))
        let nextDay = try await home.load(userId: "user-a", now: utc(2026, 10, 11, 12))
        let otherUser = try await home.load(userId: "user-b", now: utc(2026, 10, 11, 12))
        XCTAssertEqual(sameDay.intentionTitle, "Niyet A")
        XCTAssertEqual(first.intentionTitle, "Niyet A")
        XCTAssertEqual(nextDay.intentionTitle, "Niyet B")
        XCTAssertEqual(otherUser.intentionTitle, "Niyet C")
        XCTAssertEqual(transport.calls.filter { $0.contains("/content/journey") }.count, 3)
    }

    func testCrashPolicySkipsExpectedHttpAndPersonalData() async throws {
        XCTAssertFalse(CrashContext.recordsHttp(400))
        XCTAssertFalse(CrashContext.recordsHttp(401))
        XCTAssertTrue(CrashContext.recordsHttp(500))
        XCTAssertFalse(CrashContext.acceptableUserId("anne@example.com"))
        XCTAssertTrue(CrashContext.acceptableUserId("6f1c2a40-0b1e-4c2a-9d11-0a1b2c3d4e5f"))
        XCTAssertNil(CrashContext.logLine("Bearer secret-token"))
        XCTAssertEqual(CrashContext.screen("Home"), "home")
        XCTAssertEqual(CrashContext.route(entered: true, step: .welcome, tab: .spirit, overlay: nil), "spirit")
        let recording = RecordingCrash()
        let previous = CrashSignals.reporter
        CrashSignals.reporter = recording
        defer { CrashSignals.reporter = previous }
        let transport = ScriptTransport()
        let api = APIClient(baseURL: URL(string: "https://api.yonababy.com")!, transport: transport, accessToken: { nil })
        transport.handlers["GET /api/v1/auth/login"] = (Data("{\"message\":\"no\"}".utf8), 401)
        let _: Probe? = try? await api.get("/api/v1/auth/login")
        transport.handlers["GET /api/v1/auth/login"] = (Data("{\"message\":\"down\"}".utf8), 500)
        let _: Probe? = try? await api.get("/api/v1/auth/login")
        transport.handlers["GET /api/v1/auth/login"] = (Data("not-json".utf8), 200)
        let _: Probe? = try? await api.get("/api/v1/auth/login")
        XCTAssertEqual(recording.names, ["http_500", "json_parse"])
    }
}

private struct Probe: Decodable {
    let ok: Bool?
}

private final class RecordingCrash: CrashReporting {
    var names: [String] = []
    func log(message: String) {}
    func recordException(name: String) { names.append(name) }
    func setCustomKey(key: String, value: String) {}
    func setUserId(id: String) {}
    func clearUserId() {}
}

private final class ScriptTransport: HTTPTransport, @unchecked Sendable {
    var calls: [String] = []
    var handlers: [String: (Data, Int)] = [:]
    var queues: [String: [(Data, Int)]] = [:]

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let path = request.url?.path ?? ""
        let query = request.url?.query.map { "?\($0)" } ?? ""
        let key = (request.httpMethod ?? "GET") + " " + path + query
        calls.append(key)
        var queued: (Data, Int)?
        if var queue = queues[key], !queue.isEmpty {
            queued = queue.removeFirst()
            queues[key] = queue
        }
        let (data, status) = queued ?? handlers[key] ?? (Data(), 404)
        let response = HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!
        return (data, response)
    }
}

private func json(_ text: String) -> Data {
    Data(text.utf8)
}

private func utc(_ year: Int, _ month: Int, _ day: Int, _ hour: Int) -> Date {
    var parts = DateComponents()
    parts.calendar = Calendar(identifier: .gregorian)
    parts.timeZone = TimeZone(identifier: "UTC")
    parts.year = year
    parts.month = month
    parts.day = day
    parts.hour = hour
    return parts.date!
}
