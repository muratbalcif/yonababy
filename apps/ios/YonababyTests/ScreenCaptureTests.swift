import SwiftUI
import UIKit
import XCTest
@testable import Yonababy

@MainActor
final class ScreenCaptureTests: XCTestCase {
    func testRenderCheckedScreensWithoutProduction() throws {
        let folder = URL(fileURLWithPath: NSTemporaryDirectory()).appendingPathComponent("yonababy-ios-shots", isDirectory: true)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        try write(journalBoard, name: "journal", folder: folder)
        try write(inboxBoard, name: "inbox", folder: folder)
        try write(namesBoard, name: "baby-names", folder: folder)
        for name in ["journal", "inbox", "baby-names"] {
            let file = folder.appendingPathComponent("\(name).png")
            let data = try Data(contentsOf: file)
            XCTAssertGreaterThan(data.count, 500, name)
        }
    }

    private var journalBoard: some View {
        VStack(spacing: 12) {
            JournalMemoryCard(title: "İlk ultrason", date: "10 Eki", preview: "Kısa not", art: 0)
            JournalMemoryCard(title: "Mektup", date: "9 Eki", preview: "Bebeğe", art: 1)
            JournalMemoryCard(title: "Bir his", date: "8 Eki", preview: "Sakin", art: 2)
        }
        .padding(16)
        .frame(width: 390)
        .background(YonababyColor.background)
    }

    private var inboxBoard: some View {
        let now = istanbulDate(day: 10, hour: 12)
        return InboxFeed(
            notes: [
                InboxNote(id: "n1", type: "DAILY_CONTENT", title: "Bugünün yazısı", body: "Kısa", deepLink: "nur://home", isRead: false, createdAt: "2026-10-10T08:00:00Z"),
                InboxNote(id: "n2", type: "WEEKLY_PREGNANCY", title: "Hafta", body: "Okundu", deepLink: "nur://pregnancy/week/12", isRead: true, createdAt: "2026-10-09T08:00:00Z"),
            ],
            now: now,
            onOpen: { _ in }
        )
        .padding(16)
        .frame(width: 390)
        .background(YonababyColor.white)
    }

    private var namesBoard: some View {
        let screen = BabyNameListViewModel(names: ShotNames())
        screen.names = [BabyNameCard(id: "n1", name: "Elif", gender: "female", meaning: "sıcak", traitNames: ["Sevgi Dolu"])]
        screen.step = "results"
        return BabyNameResultsView(names: screen)
            .frame(width: 390, height: 700)
            .background(YonababyColor.background)
    }

    private func write<V: View>(_ view: V, name: String, folder: URL) throws {
        let renderer = ImageRenderer(content: view)
        renderer.scale = 2
        let image = renderer.uiImage
        let data = try XCTUnwrap(image?.pngData())
        try data.write(to: folder.appendingPathComponent("\(name).png"))
    }
}

private func istanbulDate(day: Int, hour: Int) -> Date {
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = TimeZone(identifier: "Europe/Istanbul")!
    return calendar.date(from: DateComponents(year: 2026, month: 10, day: day, hour: hour))!
}

private struct ShotNames: BabyNamesRepositoryProtocol {
    func traits() async throws -> [BabyTrait] { [] }
    func names(_ query: BabyNameQuery) async throws -> BabyNamePage {
        BabyNamePage(items: [], nextCursor: nil, hasMore: false)
    }
    func favorite(id: String, favorite: Bool) async throws -> Bool { favorite }
    func save(name: String) async throws -> PregnancyProfile { PregnancyProfile() }
}
