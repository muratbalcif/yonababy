import XCTest
@testable import Yonababy

@MainActor
final class DhikrModelTests: XCTestCase {
    private let day = dhikrDate(7)

    func testTapStopsAtTheTargetAndRecordsHistory() {
        let screen = DhikrViewModel(store: MemoryDhikrStore(), now: day)
        screen.bind(userId: "ada", now: day)
        for _ in 0..<34 { screen.tap(now: day) }
        XCTAssertEqual(screen.saved.session.count, 33)
        XCTAssertTrue(screen.saved.session.completed)
        XCTAssertEqual(screen.saved.session.remaining, 0)
        XCTAssertEqual(screen.saved.history.count, 1)
        XCTAssertEqual(screen.saved.history.first?.completed, true)
        XCTAssertEqual(DhikrPolicy.today(screen.saved, day: "2026-10-07"), 33)
    }

    func testRapidTapsEachCountOnce() {
        let screen = DhikrViewModel(store: MemoryDhikrStore(), now: day)
        screen.bind(userId: "ada", now: day)
        for _ in 0..<12 { screen.tap(now: day) }
        XCTAssertEqual(screen.saved.session.count, 12)
        XCTAssertEqual(screen.saved.session.remaining, 21)
    }

    func testResetKeepsTodayAndAgainRestartsAfterCompletion() {
        let screen = DhikrViewModel(store: MemoryDhikrStore(), now: day)
        screen.bind(userId: "ada", now: day)
        for _ in 0..<12 { screen.tap(now: day) }
        screen.reset(now: dhikrDate(7, hour: 10))
        XCTAssertEqual(screen.saved.session.count, 0)
        XCTAssertEqual(DhikrPolicy.today(screen.saved, day: "2026-10-07"), 12)
        XCTAssertEqual(screen.saved.history.count, 1)
        XCTAssertEqual(screen.saved.history.first?.completed, false)

        for _ in 0..<33 { screen.tap(now: day) }
        screen.again(now: dhikrDate(7, hour: 11))
        XCTAssertEqual(screen.saved.session.count, 0)
        XCTAssertFalse(screen.saved.session.completed)
        XCTAssertEqual(screen.saved.history.count, 2)
    }

    func testCustomValidationEditAndDeleteKeepHistory() {
        let screen = DhikrViewModel(store: MemoryDhikrStore(), now: day)
        screen.bind(userId: "ada", now: day)
        XCTAssertEqual(screen.saveCustom(name: " ", target: 33, now: day), DhikrCatalog.nameEmpty)
        XCTAssertEqual(screen.saveCustom(name: "a", target: 33, now: day), DhikrCatalog.nameShort)
        XCTAssertEqual(screen.saveCustom(name: String(repeating: "a", count: 61), target: 33, now: day), DhikrCatalog.nameLong)
        XCTAssertEqual(screen.saveCustom(name: "subhanallah", target: 33, now: day), DhikrCatalog.nameDuplicate)
        XCTAssertNil(screen.saveCustom(name: "Hasbünallah", target: 99, now: day))
        XCTAssertEqual(screen.saved.session.name, "Subhanallah")
        XCTAssertEqual(screen.saved.session.count, 0)
        XCTAssertEqual(screen.saveCustom(name: "  HASBÜNALLAH ", target: 33, now: day), DhikrCatalog.nameDuplicate)

        let id = screen.saved.customs[0].id
        let created = screen.saved.customs[0].createdAt
        screen.useCustom(id, now: day)
        for _ in 0..<12 { screen.tap(now: day) }
        XCTAssertNil(screen.saveCustom(name: "Hasbünallah", target: 100, id: id, now: dhikrDate(7, hour: 12)))
        XCTAssertEqual(screen.saved.session.count, 12)
        XCTAssertEqual(screen.saved.session.target, 99)
        XCTAssertEqual(screen.saved.customs[0].defaultTarget, 100)
        XCTAssertEqual(screen.saved.customs[0].createdAt, created)
        XCTAssertGreaterThan(screen.saved.customs[0].updatedAt, created)

        for _ in 0..<87 { screen.tap(now: day) }
        screen.deleteCustom(id)
        XCTAssertTrue(screen.saved.customs.isEmpty)
        XCTAssertEqual(screen.saved.history.first?.dhikrName, "Hasbünallah")
        XCTAssertEqual(screen.saved.history.first?.count, 99)
    }

    func testReloadIsolatesUsersAndAWriteFailureDoesNotAdvance() {
        let store = MemoryDhikrStore()
        let first = DhikrViewModel(store: store, now: day)
        first.bind(userId: "ada", now: day)
        first.tap(now: day)
        first.close()
        let reloaded = DhikrViewModel(store: store, now: day)
        reloaded.bind(userId: "ada", now: day)
        XCTAssertEqual(reloaded.saved.session.count, 1)
        let other = DhikrViewModel(store: store, now: day)
        other.bind(userId: "berk", now: day)
        XCTAssertEqual(other.saved.session.count, 0)

        store.failWrites = true
        let before = reloaded.saved.session.count
        reloaded.tap(now: day)
        XCTAssertEqual(reloaded.saved.session.count, before)
        XCTAssertEqual(reloaded.notice, DhikrCatalog.storeFailed)
    }
}

@MainActor
final class DhikrRepositoryTests: XCTestCase {
    func testStoredCountSurvivesAndCorruptDataStartsFresh() throws {
        let name = "yonababy-dhikr-\(UUID().uuidString)"
        let suite = UserDefaults(suiteName: name)!
        defer { suite.removePersistentDomain(forName: name) }
        let repository = DhikrRepository(defaults: suite)
        var saved = DhikrPolicy.fresh(1)
        saved = DhikrPolicy.tick(saved, day: "2026-10-07", now: 2)
        try repository.write(userId: "ada", raw: DhikrPolicy.encode(saved))
        let loaded = DhikrPolicy.decode(try repository.read(userId: "ada"), now: 3)
        XCTAssertEqual(loaded.session.name, "Subhanallah")
        XCTAssertEqual(loaded.session.count, 1)
        XCTAssertEqual(DhikrPolicy.today(loaded, day: "2026-10-07"), 1)
        XCTAssertTrue(try repository.read(userId: "ada")?.contains("dhikr.ada") == false)

        try repository.write(userId: "ada", raw: "{")
        let fresh = DhikrPolicy.decode(try repository.read(userId: "ada"), now: 4)
        XCTAssertEqual(fresh.session.count, 0)
        XCTAssertEqual(fresh.session.name, "Subhanallah")

        let bars = DhikrPolicy.weekBars(["2026-10-07": 147], today: dhikrDate(7))
        XCTAssertEqual(bars.count, 7)
        XCTAssertEqual(bars.last?.label, "Çar")
        XCTAssertEqual(bars.last?.total, 147)
    }

    func testReadFailureStaysAnError() {
        let store = MemoryDhikrStore()
        store.failReads = true
        let screen = DhikrViewModel(store: store)
        screen.bind(userId: "ada")
        XCTAssertEqual(screen.notice, DhikrCatalog.storeFailed)
        XCTAssertEqual(screen.saved.session.count, 0)
    }
}

private func dhikrDate(_ day: Int, hour: Int = 9) -> Date {
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = TimeZone(identifier: "Europe/Istanbul")!
    return calendar.date(from: DateComponents(year: 2026, month: 10, day: day, hour: hour))!
}

private final class MemoryDhikrStore: DhikrRepositoryProtocol, @unchecked Sendable {
    var values: [String: String] = [:]
    var failWrites = false
    var failReads = false

    func read(userId: String) throws -> String? {
        if failReads { throw DhikrStoreError() }
        return values["dhikr.\(userId)"]
    }

    func write(userId: String, raw: String) throws {
        if failWrites { throw DhikrStoreError() }
        values["dhikr.\(userId)"] = raw
    }
}

private struct DhikrStoreError: Error {}
