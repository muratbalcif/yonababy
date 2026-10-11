import XCTest
@testable import Yonababy

final class HomeBabyTests: XCTestCase {
    func testMissingPregnancySkipsTheWeekRequest() async throws {
        let transport = BoardTransport()
        transport.handlers["GET /api/v1/pregnancy"] = (Data(), 204)
        transport.handlers["GET /api/v1/daily"] = (json(#"{"item":null}"#), 200)
        transport.handlers["GET /api/v1/journal?limit=1"] = (json(#"{"items":[]}"#), 200)
        transport.handlers["GET /api/v1/content/journey"] = (json(#"{"date":"2026-10-10","intention":null}"#), 200)
        let board = try await repository(transport).load(userId: "user")
        XCTAssertNil(board.week)
        XCTAssertNil(board.day)
        XCTAssertNil(board.journalTitle)
        XCTAssertEqual(board.dailyTitle, HomeCopy.missingDaily)
        XCTAssertEqual(board.intentionTitle, HomeCopy.missingIntention)
        XCTAssertFalse(transport.calls.contains { $0.contains("/pregnancy/weeks/") })
        XCTAssertFalse(transport.calls.contains { $0.contains("/api/v1/home") })
    }

    func testPregnancyNetworkFailureDoesNotBuildABoard() async {
        let transport = BoardTransport()
        transport.fault = URLError(.notConnectedToInternet)
        do {
            _ = try await repository(transport).load(userId: "user")
            XCTFail("Ağ hatası pano üretti")
        } catch {
            XCTAssertTrue(error is URLError)
        }
    }

    func testEmptyWeekContentStaysEmptyAndAWeekFailureKeepsTheDailyNote() async throws {
        let transport = BoardTransport()
        transport.handlers["GET /api/v1/pregnancy"] = (json(#"{"week":4,"day":1,"dueDate":"2026-12-01"}"#), 200)
        transport.handlers["GET /api/v1/daily"] = (json(#"{"item":{"title":"Bugün","summary":"Kısa"}}"#), 200)
        transport.handlers["GET /api/v1/journal?limit=1"] = (json(#"{"items":[{"id":"j1","displayTitle":"Anı","preview":"Satır"}]}"#), 200)
        transport.handlers["GET /api/v1/content/journey"] = (json(#"{"date":"2026-10-10","intention":{"id":"i1","title":"Niyet"}}"#), 200)
        transport.handlers["GET /api/v1/pregnancy/weeks/4"] = (json(#"{"week":4,"currentWeek":4,"content":null}"#), 200)
        let empty = try await repository(transport).load(userId: "user")
        XCTAssertEqual(empty.week, 4)
        XCTAssertEqual(empty.day, 1)
        XCTAssertEqual(empty.development, "")
        XCTAssertEqual(empty.journalTitle, "Anı")
        XCTAssertEqual(HomeCopy.dueLine(empty.dueDate), "Tahmini doğum 1 Aralık 2026")

        transport.handlers["GET /api/v1/pregnancy/weeks/4"] = (Data(#"{"message":"alınamadı"}"#.utf8), 503)
        let failed = try await repository(transport).load(userId: "other")
        XCTAssertTrue(failed.developmentFailed)
        XCTAssertEqual(failed.dailyTitle, "Bugün")
        XCTAssertEqual(failed.week, 4)
    }

    func testClosedGrowthPreferenceDoesNotRequestAWeek() async throws {
        let transport = BoardTransport()
        transport.handlers["GET /api/v1/preferences"] = (json(#"{"growth":false,"spirit":true}"#), 200)
        transport.handlers["GET /api/v1/pregnancy"] = (json(#"{"week":8,"day":0}"#), 200)
        transport.handlers["GET /api/v1/daily"] = (json(#"{"item":{"title":"Bugün"}}"#), 200)
        transport.handlers["GET /api/v1/journal?limit=1"] = (json(#"{"items":[]}"#), 200)
        transport.handlers["GET /api/v1/content/journey"] = (json(#"{"date":"2026-10-10","intention":{"id":"i1","title":"Niyet"}}"#), 200)
        let board = try await repository(transport).load(userId: "user")
        XCTAssertFalse(board.growthEnabled)
        XCTAssertEqual(board.week, 8)
        XCTAssertFalse(transport.calls.contains { $0.contains("/pregnancy/weeks/") })
    }

    func testPregnancyAuthFailureStaysAnError() async {
        for status in [401, 403] {
            let transport = BoardTransport()
            transport.handlers["GET /api/v1/pregnancy"] = (json(#"{"message":"yetki"}"#), status)
            do {
                _ = try await repository(transport).load(userId: "user")
                XCTFail("\(status) pano üretti")
            } catch let failure as APIFailure {
                XCTAssertEqual(failure.status, status)
                XCTAssertEqual(failure.message, "yetki")
            } catch {
                XCTFail("Beklenmeyen hata \(error)")
            }
            XCTAssertFalse(transport.calls.contains { $0.contains("/api/v1/home") })
        }
    }

    @MainActor
    func testOpeningTheSameWeekDoesNotRepeatTheRequest() async throws {
        let transport = BoardTransport()
        let page = json(#"{"week":12,"currentWeek":12,"timing":"current","content":{"babyDevelopment":"Sunucu","motherChanges":"Anne"}}"#)
        transport.handlers["GET /api/v1/pregnancy/weeks/12"] = (page, 200)
        let store = MemoryTokenStore()
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        model.board = HomeBoard(
            week: 12,
            day: 2,
            development: "Sunucu",
            dailyTitle: "Bugün",
            dailySummary: "",
            intentionTitle: "Niyet",
            weekPage: WeekPayload(week: 12, currentWeek: 12, timing: "current", content: WeekNote(babyDevelopment: "Sunucu", motherChanges: "Anne"), size: nil)
        )
        await model.openWeek(12)
        await model.openWeek(12)
        XCTAssertEqual(transport.calls.filter { $0.contains("/pregnancy/weeks/") }.count, 0)
        XCTAssertEqual(model.browsedWeek?.content?.motherChanges, "Anne")
        XCTAssertEqual(HomeCopy.weekLine(week: model.board?.week, day: model.board?.day), "12. hafta, 2. gün")
    }

    func testGestationShareUsesThe293DayScale() {
        XCTAssertEqual(HomeCopy.gestationShare(week: 0, day: 0), 0)
        XCTAssertEqual(HomeCopy.gestationShare(week: 15, day: 4), Double(15 * 7 + 4) / 293, accuracy: 0.0001)
        XCTAssertEqual(HomeCopy.gestationShare(week: 41, day: 6), 1)
    }
}

private func repository(_ transport: BoardTransport) -> HomeRepository {
    HomeRepository(
        api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { "token" }),
        journeyCache: JourneyDayCache()
    )
}

private final class BoardTransport: HTTPTransport, @unchecked Sendable {
    var calls: [String] = []
    var handlers: [String: (Data, Int)] = [:]
    var fault: Error?

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let path = request.url?.path ?? ""
        let query = request.url?.query.map { "?\($0)" } ?? ""
        let key = (request.httpMethod ?? "GET") + " " + path + query
        calls.append(key)
        if let fault { throw fault }
        let (data, status) = handlers[key] ?? (Data(), 404)
        let response = HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!
        return (data, response)
    }
}

private func json(_ text: String) -> Data {
    Data(text.utf8)
}
