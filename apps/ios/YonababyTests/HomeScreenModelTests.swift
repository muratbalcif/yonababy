import XCTest
@testable import Yonababy

@MainActor
final class HomeScreenModelTests: XCTestCase {
    func testLoadShowsBusyThenKeepsTheServerBoard() async {
        let repository = FakeHomeRepository()
        repository.board = sampleBoard(week: 4, day: 1)
        let pause = Pause()
        repository.pause = pause
        let screen = HomeViewModel(home: repository)
        let started = expectation(description: "yükleme başladı")
        repository.onLoad = { started.fulfill() }
        let task = Task { await screen.loadIfNeeded(userId: "user") }
        await fulfillment(of: [started], timeout: 1)
        XCTAssertTrue(screen.busy)
        XCTAssertNil(screen.board)
        pause.resume()
        await task.value
        XCTAssertFalse(screen.busy)
        XCTAssertEqual(screen.board?.week, 4)
        XCTAssertEqual(screen.board?.day, 1)
        XCTAssertNil(screen.notice)
    }

    func testSecondLoadDoesNotRepeatTheRequest() async {
        let repository = FakeHomeRepository()
        repository.board = sampleBoard(week: 8, day: 0)
        let screen = HomeViewModel(home: repository)
        await screen.loadIfNeeded(userId: "user")
        await screen.loadIfNeeded(userId: "user")
        XCTAssertEqual(repository.loads, 1)
        await screen.reload(userId: "user")
        XCTAssertEqual(repository.loads, 2)
    }

    func testEmptyPregnancyStaysContentAndAuthFailureStaysNotice() async {
        let empty = FakeHomeRepository()
        empty.board = HomeBoard(development: "", dailyTitle: HomeCopy.missingDaily, dailySummary: "", intentionTitle: HomeCopy.missingIntention)
        let screen = HomeViewModel(home: empty)
        await screen.loadIfNeeded(userId: "user")
        XCTAssertNil(screen.board?.week)
        XCTAssertNil(screen.notice)
        XCTAssertEqual(screen.board?.dailyTitle, HomeCopy.missingDaily)

        let denied = FakeHomeRepository()
        denied.failure = APIFailure(status: 401, message: "Oturum doğrulanamadı.")
        let failed = HomeViewModel(home: denied)
        await failed.loadIfNeeded(userId: "user")
        XCTAssertNil(failed.board)
        XCTAssertEqual(failed.notice, "Oturum doğrulanamadı.")

        denied.failure = APIFailure(status: 403, message: "Bu işlem için yetkin yok.")
        let forbidden = HomeViewModel(home: denied)
        await forbidden.loadIfNeeded(userId: "user")
        XCTAssertNil(forbidden.board)
        XCTAssertEqual(forbidden.notice, "Bu işlem için yetkin yok.")
    }

    func testHomeUnauthorizedDoesNotClearTheStoredSession() async {
        let store = MemoryTokenStore()
        store.save(StoredTokens(accessToken: "access-1", refreshToken: "refresh-1"))
        let transport = ScreenTransport()
        transport.handlers["GET /api/v1/pregnancy"] = (Data(#"{"message":"Oturum doğrulanamadı."}"#.utf8), 401)
        transport.handlers["POST /api/v1/auth/refresh"] = (Data(#"{"message":"Oturum doğrulanamadı."}"#.utf8), 401)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        model.entered = true
        model.session = Session(userId: "user-1", displayName: "Ada", status: "active", accessToken: "access-1", refreshToken: "refresh-1")
        await model.loadHome()
        XCTAssertEqual(store.read()?.accessToken, "access-1")
        XCTAssertEqual(model.session?.userId, "user-1")
        XCTAssertNil(model.board)
        XCTAssertEqual(model.homeScreen.notice, "Oturum doğrulanamadı.")
        XCTAssertFalse(transport.calls.contains { $0.contains("/api/v1/home") })
    }

    func testOpeningAnotherWeekDoesNotReplaceTheCurrentDevelopment() async {
        let repository = FakeHomeRepository()
        let screen = HomeViewModel(home: repository)
        screen.board = sampleBoard(week: 4, day: 1)
        screen.board?.development = "Güncel"
        let baby = BabyViewModel(home: repository, screen: screen)
        repository.page = WeekPayload(week: 3, currentWeek: 4, timing: "past", content: WeekNote(babyDevelopment: "Eski"), size: nil)
        await baby.openWeek(3)
        XCTAssertEqual(screen.board?.development, "Güncel")
        XCTAssertEqual(baby.browsedWeek?.content?.babyDevelopment, "Eski")
        XCTAssertEqual(repository.weeks, [3])

        repository.failure = APIFailure(status: 503, message: "alınamadı")
        await baby.openWeek(5)
        XCTAssertEqual(baby.weekNotice, "Gelişim notu alınamadı.")
        XCTAssertEqual(screen.board?.development, "Güncel")

        repository.failure = URLError(.notConnectedToInternet)
        await baby.openWeek(6)
        XCTAssertEqual(baby.weekNotice, "Gelişim notu alınamadı.")
    }

    func testSameWeekPageIsNotRequestedAgain() async {
        let repository = FakeHomeRepository()
        let screen = HomeViewModel(home: repository)
        screen.board = sampleBoard(week: 12, day: 2)
        screen.board?.weekPage = WeekPayload(week: 12, currentWeek: 12, timing: "current", content: WeekNote(motherChanges: "Anne"), size: nil)
        let baby = BabyViewModel(home: repository, screen: screen)
        await baby.openWeek(12)
        await baby.openWeek(12)
        XCTAssertTrue(repository.weeks.isEmpty)
        XCTAssertEqual(baby.browsedWeek?.content?.motherChanges, "Anne")
    }
}

private func sampleBoard(week: Int, day: Int) -> HomeBoard {
    HomeBoard(week: week, day: day, development: "", dailyTitle: "Bugün", dailySummary: "", intentionTitle: "Niyet")
}

private final class FakeHomeRepository: HomeRepositoryProtocol, @unchecked Sendable {
    var board = HomeBoard(development: "", dailyTitle: "", dailySummary: "", intentionTitle: "")
    var page = WeekPayload(week: nil, currentWeek: nil, timing: nil, content: nil, size: nil)
    var failure: Error?
    var loads = 0
    var weeks: [Int] = []
    var pause: Pause?
    var onLoad: (@Sendable () -> Void)?

    func pregnancy() async throws -> PregnancyProfile? { nil }

    func savePregnancy(kind: String, date: String) async throws -> PregnancyProfile {
        throw APIFailure(status: nil, message: "kullanılmadı")
    }

    func recordBirth(birthDate: String, babyName: String?) async throws -> PregnancyProfile {
        throw APIFailure(status: nil, message: "kullanılmadı")
    }

    func correctBirth(birthDate: String, babyName: String?) async throws -> PregnancyProfile {
        throw APIFailure(status: nil, message: "kullanılmadı")
    }

    func undoBirth() async throws -> PregnancyProfile {
        throw APIFailure(status: nil, message: "kullanılmadı")
    }

    func week(_ number: Int) async throws -> WeekPayload {
        weeks.append(number)
        if let failure { throw failure }
        return page
    }

    func load(userId: String, now: Date) async throws -> HomeBoard {
        loads += 1
        onLoad?()
        await pause?.wait()
        if let failure { throw failure }
        return board
    }
}

private final class Pause: @unchecked Sendable {
    private var continuation: CheckedContinuation<Void, Never>?

    func wait() async {
        await withCheckedContinuation { continuation = $0 }
    }

    func resume() {
        continuation?.resume()
        continuation = nil
    }
}

private final class ScreenTransport: HTTPTransport, @unchecked Sendable {
    var calls: [String] = []
    var handlers: [String: (Data, Int)] = [:]

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let path = request.url?.path ?? ""
        let query = request.url?.query.map { "?\($0)" } ?? ""
        let key = (request.httpMethod ?? "GET") + " " + path + query
        calls.append(key)
        let (data, status) = handlers[key] ?? (Data(), 404)
        let response = HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!
        return (data, response)
    }
}

