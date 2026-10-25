import XCTest
@testable import Yonababy

@MainActor
final class PrenatalTests: XCTestCase {
    func testFailedSaveKeepsThePreviousPlan() async {
        let item = PrenatalItem(
            recordId: "row",
            definitionId: "combined",
            custom: false,
            titleTr: "İkili tarama",
            titleEn: "Combined screening",
            descriptionTr: nil,
            descriptionEn: nil,
            category: "screening",
            testKind: "SCREENING",
            recommendationType: "OPTIONAL_SCREENING",
            screeningGroup: "ANEUPLOIDY",
            alternative: true,
            mandatory: false,
            sourceName: nil,
            sourceUrl: nil,
            guidelineVersion: nil,
            windowStart: nil,
            windowEnd: nil,
            pastWindow: false,
            status: "NOT_PLANNED",
            appointmentAt: nil,
            completedAt: nil,
            doctorName: nil,
            hospitalName: nil,
            notes: nil,
            reminderEnabled: false,
            reminderAt: nil,
            attachmentCount: 0,
            bucket: nil
        )
        let board = PrenatalBoard(
            pregnancyId: nil,
            gestationalDay: 80,
            week: 11,
            day: 3,
            disclaimerTr: "öneri",
            disclaimerEn: "suggestion",
            upcoming: [item],
            scheduled: [],
            completed: [],
            resultPending: [],
            doctorRecommended: [],
            calendar: [item]
        )
        let repo = FakePrenatal(board: board)
        repo.fail = true
        let model = PrenatalViewModel(tests: repo)
        await model.load()
        await model.save(item, PrenatalWrite(status: "COMPLETED"))
        XCTAssertEqual(model.board?.calendar.first?.status, "NOT_PLANNED")
        XCTAssertEqual(model.error, "olmadı")
    }

    func testScreeningCopyDoesNotCallTheTestRequired() {
        let item = PrenatalItem(
            recordId: nil,
            definitionId: "nipt",
            custom: false,
            titleTr: "NIPT",
            titleEn: "NIPT",
            descriptionTr: nil,
            descriptionEn: nil,
            category: "screening",
            testKind: "SCREENING",
            recommendationType: "OPTIONAL_SCREENING",
            screeningGroup: "ANEUPLOIDY",
            alternative: true,
            mandatory: false,
            sourceName: nil,
            sourceUrl: nil,
            guidelineVersion: nil,
            windowStart: nil,
            windowEnd: nil,
            pastWindow: false,
            status: "NOT_PLANNED",
            appointmentAt: nil,
            completedAt: nil,
            doctorName: nil,
            hospitalName: nil,
            notes: nil,
            reminderEnabled: false,
            reminderAt: nil,
            attachmentCount: 0,
            bucket: nil
        )
        let kind = PrenatalText.kind("SCREENING", english: false)
        let note = PrenatalText.screening(item, english: false)
        XCTAssertFalse(kind.contains("Zorunlu"))
        XCTAssertFalse(note.contains("Zorunlu"))
        XCTAssertFalse(item.mandatory)
    }
}

private final class FakePrenatal: PrenatalRepositoryProtocol, @unchecked Sendable {
    var board: PrenatalBoard
    var fail = false
    init(board: PrenatalBoard) { self.board = board }
    func load() async throws -> PrenatalBoard { board }
    func add(_ body: PrenatalWrite) async throws -> PrenatalBoard { try reply() }
    func update(id: String, body: PrenatalWrite) async throws -> PrenatalBoard { try reply() }
    func remove(id: String) async throws -> PrenatalBoard { try reply() }
    func attach(id: String, bytes: Data, contentType: String) async throws -> PrenatalBoard { try reply() }
    private func reply() throws -> PrenatalBoard {
        if fail { throw APIFailure(status: 400, message: "olmadı") }
        return board
    }
}
