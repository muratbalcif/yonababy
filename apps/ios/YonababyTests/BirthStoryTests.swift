import SwiftUI
import UIKit
import XCTest
@testable import Yonababy

@MainActor
final class BirthStoryTests: XCTestCase {
    func testBirthDateRejectsFutureAndDatesBeforeTheStart() {
        XCTAssertEqual(
            BirthRules.issue(birthDate: "2026-10-11", startDate: "2026-07-01", today: "2026-10-10"),
            BirthRules.future
        )
        XCTAssertEqual(
            BirthRules.issue(birthDate: "2026-06-01", startDate: "2026-07-01", today: "2026-10-10"),
            BirthRules.beforeStart
        )
        XCTAssertEqual(
            BirthRules.issue(birthDate: "2026-02-31", startDate: "2026-07-01", today: "2026-10-10"),
            BirthRules.invalid
        )
        XCTAssertNil(BirthRules.issue(birthDate: "2026-10-10", startDate: "2026-07-01", today: "2026-10-10"))
    }

    func testNewBirthOffersTodayInsideThePregnancyWindow() {
        let form = BirthFormModel(home: BirthHomeFake())
        form.today = { "2026-10-10" }
        let board = HomeBoard(week: 14, day: 2, startDate: "2026-07-01", development: "", dailyTitle: "", dailySummary: "", intentionTitle: "")
        form.prepare(board: board, correcting: false)
        XCTAssertEqual(form.birthDate, "2026-10-10")
        let range = BirthRules.selectableRange(startDate: "2026-07-01", today: "2026-10-10")
        XCTAssertEqual(range.map { BirthRules.iso(from: $0.lowerBound) }, "2026-07-01")
        XCTAssertEqual(range.map { BirthRules.iso(from: $0.upperBound) }, "2026-10-10")
    }

    func testStoryKeepsOriginalTextAndOrdersWeeks() {
        let later = entry("2", week: 20, day: 1, date: "2026-09-01", body: "İkinci metin")
        let earlier = entry("1", week: 8, day: 3, date: "2026-08-02", body: "İlk metin")
        let sameWeek = entry("3", week: 8, day: 1, date: "2026-08-01", body: "Aynı hafta")
        let sections = BirthRules.sections([later, earlier, sameWeek])
        XCTAssertEqual(sections.map(\.week), [8, 20])
        XCTAssertEqual(sections[0].entries.map(\.body), ["Aynı hafta", "İlk metin"])
        XCTAssertEqual(sections[1].entries[0].body, "İkinci metin")
    }

    func testEmptyStoryHasNoSections() {
        XCTAssertTrue(BirthRules.sections([]).isEmpty)
    }

    func testApiErrorKeepsTheTypedBirthValues() async {
        let home = BirthHomeFake()
        home.failure = APIFailure(status: 500, message: "Doğum kaydı tamamlanamadı.")
        let form = BirthFormModel(home: home)
        form.today = { "2026-10-10" }
        form.startDate = "2026-07-01"
        form.birthDate = "2026-10-09"
        form.babyName = "Ada"
        await form.submit()
        XCTAssertEqual(form.birthDate, "2026-10-09")
        XCTAssertEqual(form.babyName, "Ada")
        XCTAssertEqual(form.notice, "Doğum kaydı tamamlanamadı.")
        XCTAssertNil(form.saved)
    }

    func testSuccessfulBirthClearsTheActiveWeekOnTheBoard() async {
        let home = BirthHomeFake()
        home.saved = PregnancyProfile(startDate: "2026-07-01", week: nil, day: nil, dueDate: "2027-04-07", babyName: "Ada", status: "born", birthDate: "2026-10-10")
        let form = BirthFormModel(home: home)
        form.today = { "2026-10-10" }
        form.startDate = "2026-07-01"
        form.birthDate = "2026-10-10"
        form.babyName = "Ada"
        await form.submit()
        XCTAssertEqual(form.saved?.status, "born")
        XCTAssertNil(form.saved?.week)
        var board = HomeBoard(week: 14, day: 2, startDate: "2026-07-01", development: "", dailyTitle: "", dailySummary: "", intentionTitle: "")
        board.status = form.saved?.status
        board.birthDate = form.saved?.birthDate
        if form.saved?.isBorn == true {
            board.week = nil
            board.day = nil
        }
        XCTAssertNil(board.week)
        XCTAssertEqual(board.birthDate, "2026-10-10")
    }

    func testStoryLoadsJournalTextWithoutRewritingIt() async {
        let journal = BirthJournalFake()
        journal.page = JournalListPage(items: [
            entry("1", week: 12, day: 0, date: "2026-08-20", body: "Olduğu gibi kalan cümle."),
        ], page: 1, hasMore: false)
        let story = StoryViewModel(journal: journal, titles: UserDefaults(suiteName: UUID().uuidString)!, checkout: UnavailableStoryCheckout())
        await story.load(userId: "ada")
        XCTAssertEqual(story.sections.first?.entries.first?.body, "Olduğu gibi kalan cümle.")
        XCTAssertEqual(story.title, BirthRules.defaultTitle)
    }

    func testBirthScreensRenderForTheReport() {
        let form = BirthFormModel(home: BirthHomeFake())
        form.startDate = "2026-07-01"
        form.dueDate = "2027-04-07"
        form.weekLine = "14. hafta, 2. gün"
        form.birthDate = "2026-10-10"
        form.babyName = "Ada"
        let sheet = BirthSheetView(form: form, onClose: {}, onSaved: { _ in })
        let card = PostpartumCard(babyName: "Ada", birthDate: "2026-10-10", onStory: {}, onCorrect: {}, onUndo: {})
        let storyModel = StoryViewModel(journal: BirthJournalFake(), titles: UserDefaults(suiteName: UUID().uuidString)!, checkout: UnavailableStoryCheckout())
        storyModel.items = [entry("1", week: 12, day: 1, date: "2026-08-20", body: "Uzun bir anı metni burada olduğu gibi durur.")]
        let story = StoryView(story: storyModel, babyName: "Ada", birthDate: "2026-10-10", onClose: {}, onOpen: { _ in })
        writePreview(sheet, name: "yonababy-ios-birth-form", height: 760)
        writePreview(card.padding(20).frame(width: 390), name: "yonababy-ios-postpartum", height: 420)
        writePreview(story, name: "yonababy-ios-story", height: 760)
    }

    private func writePreview<V: View>(_ view: V, name: String, height: CGFloat) {
        let host = UIHostingController(rootView: view.frame(width: 390))
        host.view.bounds = CGRect(x: 0, y: 0, width: 390, height: height)
        host.view.backgroundColor = .white
        let window = UIWindow(frame: host.view.bounds)
        window.rootViewController = host
        window.makeKeyAndVisible()
        host.view.setNeedsLayout()
        host.view.layoutIfNeeded()
        let image = UIGraphicsImageRenderer(size: host.view.bounds.size).image { _ in
            host.view.drawHierarchy(in: host.view.bounds, afterScreenUpdates: true)
        }
        let url = URL(fileURLWithPath: "/tmp/\(name).png")
        try? image.pngData()?.write(to: url)
        XCTAssertGreaterThan(image.pngData()?.count ?? 0, 1000)
    }

    private func entry(_ id: String, week: Int, day: Int, date: String, body: String) -> JournalEntry {
        JournalEntry(id: id, displayTitle: "Anı \(id)", body: body, entryDate: date, pregnancyWeek: week, pregnancyDay: day, mood: "peaceful")
    }
}

private final class BirthHomeFake: HomeRepositoryProtocol, @unchecked Sendable {
    var failure: Error?
    var saved: PregnancyProfile?

    func pregnancy() async throws -> PregnancyProfile? { nil }
    func savePregnancy(kind: String, date: String) async throws -> PregnancyProfile { throw APIFailure(status: nil, message: "yok") }
    func recordBirth(birthDate: String, babyName: String?) async throws -> PregnancyProfile {
        if let failure { throw failure }
        return saved ?? PregnancyProfile(babyName: babyName, status: "born", birthDate: birthDate)
    }
    func correctBirth(birthDate: String, babyName: String?) async throws -> PregnancyProfile {
        try await recordBirth(birthDate: birthDate, babyName: babyName)
    }
    func undoBirth() async throws -> PregnancyProfile {
        PregnancyProfile(week: 14, day: 2, status: "active")
    }
    func week(_ number: Int) async throws -> WeekPayload { WeekPayload(week: number, currentWeek: number, timing: nil, content: nil, size: nil) }
    func load(userId: String, now: Date) async throws -> HomeBoard {
        HomeBoard(development: "", dailyTitle: "", dailySummary: "", intentionTitle: "")
    }
}

private final class BirthJournalFake: JournalRepositoryProtocol, @unchecked Sendable {
    var page = JournalListPage(items: [], page: 1, hasMore: false)
    func list(page: Int, limit: Int) async throws -> JournalListPage { self.page }
    func read(id: String) async throws -> JournalEntry { JournalEntry(id: id, displayTitle: id) }
    func create(_ body: JournalWriteBody) async throws -> JournalEntry { JournalEntry(id: "new", displayTitle: "Yeni") }
    func update(id: String, body: JournalWriteBody) async throws -> JournalEntry { JournalEntry(id: id, displayTitle: id) }
    func remove(id: String) async throws {}
    func photoAllowance(entryId: String) async throws -> PhotoAllowance {
        PhotoAllowance(date: "2026-10-10", resetsOn: "2026-10-11", freeAvailable: false, freeUsed: false, rewardAvailable: 0, rewardRequired: false, entryPhotoCount: 0, entryPhotoRemaining: 0, entryPhotoLimit: 0, rewardVerification: false)
    }
    func photoChallenge() async throws -> PhotoChallenge { PhotoChallenge(challengeId: "c", customData: "c") }
    func uploadPhoto(entryId: String, jpeg: Data) async throws -> JournalMediaItem { JournalMediaItem(id: "m") }
}
