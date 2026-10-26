import XCTest
@testable import Yonababy

@MainActor
final class JournalModelTests: XCTestCase {
    override func setUp() {
        JournalMediaAccess.closed = false
    }

    func testListShowsLoadingThenContentAndEmptyFailureDoesNotInventAnEntry() async {
        let repository = FakeJournalRepository()
        repository.page = JournalListPage(items: [sampleEntry()], page: 1, hasMore: false)
        let pause = JournalPause()
        repository.pause = pause
        let list = JournalListViewModel(journal: repository)
        let started = expectation(description: "liste başladı")
        repository.onList = { started.fulfill() }
        let task = Task { await list.load() }
        await fulfillment(of: [started], timeout: 1)
        XCTAssertTrue(list.busy)
        XCTAssertTrue(list.items.isEmpty)
        pause.resume()
        await task.value
        XCTAssertEqual(list.items.map(\.displayTitle), ["İlk ultrason"])
        XCTAssertNil(list.notice)

        repository.onList = nil
        repository.failure = APIFailure(status: 503, message: "alınamadı")
        repository.pause = nil
        let failed = JournalListViewModel(journal: repository)
        await failed.load()
        XCTAssertTrue(failed.items.isEmpty)
        XCTAssertEqual(failed.notice, "alınamadı")
    }

    func testTextHistoryBranchesAndResetsBetweenDrafts() {
        let editor = JournalEditorViewModel(journal: FakeJournalRepository())
        editor.beginCreate(now: journalDay(10))
        editor.body = "Bir"
        editor.body = "İki"
        editor.undoText()
        XCTAssertEqual(editor.body, "Bir")
        XCTAssertTrue(editor.canRedoText)
        editor.title = "Başlık"
        XCTAssertFalse(editor.canRedoText)
        editor.undoText()
        XCTAssertEqual(editor.title, "")
        editor.redoText()
        XCTAssertEqual(editor.title, "Başlık")
        editor.beginEdit(sampleEntry())
        XCTAssertFalse(editor.canUndoText)
        XCTAssertFalse(editor.canRedoText)
        editor.body = "Değişti"
        editor.undoText()
        XCTAssertEqual(editor.body, "Bugün sakin")
        editor.reset()
        XCTAssertFalse(editor.canUndoText)
        editor.beginCreate(now: journalDay(10))
        XCTAssertFalse(editor.canRedoText)
    }

    func testNativeDateRoundTripsAndInvalidDatesCannotSave() {
        let editor = JournalEditorViewModel(journal: FakeJournalRepository())
        editor.beginCreate(now: journalDay(10))
        editor.body = "Metin"
        editor.selectedDate = journalDay(9)
        XCTAssertEqual(editor.entryDate, "2026-10-09")
        XCTAssertTrue(editor.canSave(now: journalDay(10)))
        editor.entryDate = "2026-02-31"
        XCTAssertFalse(editor.canSave(now: journalDay(10)))
        editor.entryDate = "2026-10-11"
        XCTAssertFalse(editor.canSave(now: journalDay(10)))
    }

    func testTitleUTF16AndEarliestSupportedDateBounds() {
        let editor = JournalEditorViewModel(journal: FakeJournalRepository())
        editor.beginCreate(now: journalDay(10))
        editor.body = "Metin"
        editor.title = String(repeating: "😀", count: 60)
        XCTAssertTrue(editor.canSave(now: journalDay(10)))
        editor.title += "x"
        XCTAssertFalse(editor.canSave(now: journalDay(10)))
        editor.title = " " + String(repeating: "😀", count: 60) + " "
        XCTAssertTrue(editor.canSave(now: journalDay(10)))
        editor.title = ""
        editor.entryDate = "1899-12-31"
        XCTAssertFalse(editor.canSave(now: journalDay(10)))
        editor.entryDate = "1900-01-01"
        XCTAssertTrue(editor.canSave(now: journalDay(10)))
    }

    func testInspirationUndoAndUTF16LimitPreserveDraft() {
        let editor = JournalEditorViewModel(journal: FakeJournalRepository())
        editor.beginCreate(now: journalDay(10))
        editor.body = "Kendi sözlerim"
        editor.body = JournalInspiration.append(to: editor.body, suggestion: "İlham")!
        editor.undoText()
        XCTAssertEqual(editor.body, "Kendi sözlerim")
        editor.redoText()
        XCTAssertEqual(editor.body, "Kendi sözlerim\n\nİlham")
        editor.body = String(repeating: "😀", count: 2000)
        XCTAssertEqual(editor.bodyCount, 4000)
        XCTAssertTrue(editor.canSave(now: journalDay(10)))
        XCTAssertNil(JournalInspiration.append(to: editor.body, suggestion: "x"))
        editor.body += "x"
        XCTAssertEqual(editor.bodyCount, 4001)
        XCTAssertFalse(editor.canSave(now: journalDay(10)))
        editor.body = ""
        editor.entryType = "feeling"
        editor.mood = JournalCopy.feelings[0]
        XCTAssertTrue(editor.canSave(now: journalDay(10)))
    }

    func testCreateSuccessAndFailureKeepsTheDraft() async {
        let repository = FakeJournalRepository()
        let editor = JournalEditorViewModel(journal: repository)
        let now = journalDay(10)
        editor.beginCreate(now: now)
        editor.entryType = "feeling"
        let skipped = await editor.save(now: now)
        XCTAssertNil(skipped)
        XCTAssertEqual(repository.creates, 0)
        XCTAssertEqual(editor.title, "")

        editor.entryType = "note"
        editor.title = "Not"
        editor.body = "Bugün sakin"
        repository.created = sampleEntry()
        let saved = await editor.save(now: now)
        XCTAssertEqual(saved?.id, "j1")
        XCTAssertEqual(repository.createdBody?.body, "Bugün sakin")
        XCTAssertEqual(repository.createdBody?.title, "Not")
        XCTAssertFalse(editor.editing)

        editor.beginCreate(now: now)
        editor.title = "Duruyor"
        editor.body = "Metin"
        repository.failure = APIFailure(status: 400, message: "Not boş bırakılamaz.")
        let failed = await editor.save(now: now)
        XCTAssertNil(failed)
        XCTAssertEqual(editor.title, "Duruyor")
        XCTAssertEqual(editor.notice, "Not boş bırakılamaz.")
        XCTAssertTrue(editor.editing)
    }

    func testUpdateAndDeleteUseTheExistingEntry() async {
        let repository = FakeJournalRepository()
        let editor = JournalEditorViewModel(journal: repository)
        let detail = JournalDetailViewModel(journal: repository)
        let entry = sampleEntry()
        editor.beginEdit(entry)
        editor.body = "Güncel"
        repository.created = sampleEntry()
        _ = await editor.save(now: journalDay(10))
        XCTAssertEqual(repository.updates, ["j1"])
        XCTAssertEqual(repository.creates, 0)

        detail.open(entry)
        detail.askDelete()
        XCTAssertTrue(detail.confirm)
        let removed = await detail.remove()
        XCTAssertTrue(removed)
        XCTAssertEqual(repository.removed, ["j1"])
        XCTAssertNil(detail.entry)
    }

    func testSavedPhotoStaysOnTheListAndDetailUntilTheServerCopyArrives() async {
        let repository = FakeJournalRepository()
        let second = sampleEntry()
        var other = second
        other.id = "j2"
        other.displayTitle = "İkinci"
        repository.page = JournalListPage(items: [sampleEntry(), other], page: 1, hasMore: false)
        repository.covers = ["j2": Data([9])]
        let list = JournalListViewModel(journal: repository)
        list.remember("j1", Data([1, 2]))
        await list.load()
        XCTAssertEqual(list.thumbs["j1"], Data([1, 2]))
        XCTAssertEqual(list.thumbs["j2"], Data([9]))

        let detail = JournalDetailViewModel(journal: repository)
        detail.present(sampleEntry(), preview: Data([1, 2]))
        XCTAssertEqual(detail.images, [Data([1, 2])])
        await detail.loadImages()
        XCTAssertEqual(detail.images, [Data([1, 2])])
        repository.photos = ["j1": [Data([9])]]
        await detail.loadImages()
        XCTAssertEqual(detail.images, [Data([9])])
    }

    func testAClosedPhotoListStopsAfterTheFirstMissingMediaResponse() async {
        let repository = FakeJournalRepository()
        var other = sampleEntry()
        other.id = "j2"
        repository.page = JournalListPage(items: [sampleEntry(), other], page: 1, hasMore: false)
        repository.coverFailure = APIFailure(status: 404, message: "Anı bulunamadı.")
        let list = JournalListViewModel(journal: repository)
        await list.load()
        XCTAssertTrue(JournalMediaAccess.closed)
        XCTAssertEqual(repository.coverCalls, 1)
        XCTAssertTrue(list.thumbs.isEmpty)
    }
}

final class JournalRepositoryTests: XCTestCase {
    func testListCreateUpdateAndDeleteMatchTheContract() async throws {
        let transport = JournalTransport()
        transport.handlers["GET /api/v1/journal?page=1&limit=20"] = (Data(#"{"items":[],"page":1,"hasMore":false}"#.utf8), 200)
        transport.handlers["POST /api/v1/journal"] = (Data(entryJSON.utf8), 201)
        transport.handlers["PATCH /api/v1/journal/j1"] = (Data(entryJSON.utf8), 200)
        transport.handlers["DELETE /api/v1/journal/j1"] = (Data(), 204)
        let repository = JournalRepository(
            api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { "token" })
        )
        let empty = try await repository.list(page: 1)
        XCTAssertTrue(empty.items.isEmpty)
        let body = JournalWriteBody(title: "Not", body: "Bugün sakin", entryDate: "2026-10-10", mood: nil, entryType: "note")
        let created = try await repository.create(body)
        XCTAssertEqual(created.displayTitle, "İlk ultrason")
        XCTAssertEqual(created.pregnancyWeek, 12)
        XCTAssertEqual(created.pregnancyDay, 2)
        _ = try await repository.update(id: "j1", body: body)
        try await repository.remove(id: "j1")
        XCTAssertFalse(transport.calls.contains { $0.contains("/media") || $0.contains("/api/v1/home") })
        let encoded = String(data: try JSONEncoder().encode(body), encoding: .utf8) ?? ""
        XCTAssertFalse(encoded.contains("url"))
        XCTAssertFalse(encoded.contains("media"))
    }

    func testReadFailureStaysAnError() async {
        let transport = JournalTransport()
        transport.handlers["GET /api/v1/journal/missing"] = (Data(#"{"message":"Anı bulunamadı."}"#.utf8), 404)
        let repository = JournalRepository(
            api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { "token" })
        )
        do {
            _ = try await repository.read(id: "missing")
            XCTFail("Kayıt yokken anı döndü")
        } catch let failure as APIFailure {
            XCTAssertEqual(failure.status, 404)
            XCTAssertEqual(failure.message, "Anı bulunamadı.")
        } catch {
            XCTFail("Beklenmeyen hata \(error)")
        }
    }
}

private func sampleEntry() -> JournalEntry {
    JournalEntry(
        id: "j1",
        title: "İlk ultrason",
        displayTitle: "İlk ultrason",
        body: "Bugün sakin",
        preview: "Bugün sakin",
        entryDate: "2026-10-10",
        pregnancyWeek: 12,
        pregnancyDay: 2,
        mood: nil,
        entryType: "note"
    )
}

private let entryJSON = """
{"id":"j1","title":"İlk ultrason","displayTitle":"İlk ultrason","body":"Bugün sakin","preview":"Bugün sakin","entryDate":"2026-10-10","pregnancyWeek":12,"pregnancyDay":2,"mood":null,"entryType":"note","createdAt":"2026-10-10T09:00:00.000Z","updatedAt":"2026-10-10T09:00:00.000Z"}
"""

private func journalDay(_ day: Int) -> Date {
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = TimeZone(identifier: "Europe/Istanbul")!
    return calendar.date(from: DateComponents(year: 2026, month: 10, day: day, hour: 9))!
}

private final class FakeJournalRepository: JournalRepositoryProtocol, @unchecked Sendable {
    var page = JournalListPage(items: [], page: 1, hasMore: false)
    var created = JournalEntry(id: "new", displayTitle: "Yeni")
    var failure: Error?
    var creates = 0
    var updates: [String] = []
    var removed: [String] = []
    var createdBody: JournalWriteBody?
    var pause: JournalPause?
    var onList: (@Sendable () -> Void)?

    func list(page: Int, limit: Int) async throws -> JournalListPage {
        onList?()
        await pause?.wait()
        if let failure { throw failure }
        return self.page
    }

    func read(id: String) async throws -> JournalEntry {
        if let failure { throw failure }
        return created
    }

    func create(_ body: JournalWriteBody) async throws -> JournalEntry {
        creates += 1
        createdBody = body
        if let failure { throw failure }
        return created
    }

    func update(id: String, body: JournalWriteBody) async throws -> JournalEntry {
        updates.append(id)
        createdBody = body
        if let failure { throw failure }
        return created
    }

    func remove(id: String) async throws {
        removed.append(id)
        if let failure { throw failure }
    }

    var allowance = PhotoAllowance(
        date: "2026-10-10",
        resetsOn: "2026-10-11",
        freeAvailable: true,
        freeUsed: false,
        rewardAvailable: 0,
        rewardRequired: false,
        entryPhotoCount: 0,
        entryPhotoRemaining: 3,
        entryPhotoLimit: 3,
        rewardVerification: true
    )
    var uploads = 0
    var challenges = 0
    var covers: [String: Data] = [:]
    var photos: [String: [Data]] = [:]

    func photoAllowance(entryId: String) async throws -> PhotoAllowance {
        if let failure { throw failure }
        return allowance
    }

    func photoChallenge() async throws -> PhotoChallenge {
        challenges += 1
        if let failure { throw failure }
        return PhotoChallenge(challengeId: "c\(challenges)", customData: "c\(challenges)")
    }

    func uploadPhoto(entryId: String, jpeg: Data) async throws -> JournalMediaItem {
        uploads += 1
        if let failure { throw failure }
        allowance.entryPhotoCount += 1
        allowance.entryPhotoRemaining = max(0, 3 - allowance.entryPhotoCount)
        allowance.freeAvailable = false
        allowance.freeUsed = true
        allowance.rewardRequired = allowance.entryPhotoRemaining > 0 && allowance.rewardAvailable < 1
        allowance.rewardAvailable = max(0, allowance.rewardAvailable - 1)
        return JournalMediaItem(id: "m\(uploads)")
    }

    var coverCalls = 0
    var coverFailure: Error?

    func cover(entryId: String) async throws -> Data? {
        coverCalls += 1
        if let coverFailure { throw coverFailure }
        return covers[entryId]
    }

    func mediaList(entryId: String) async throws -> [JournalMediaItem] {
        (photos[entryId] ?? []).indices.map { JournalMediaItem(id: "\(entryId)-\($0)") }
    }

    func mediaContent(entryId: String, mediaId: String) async throws -> Data {
        let index = Int(mediaId.split(separator: "-").last.map(String.init) ?? "") ?? 0
        return photos[entryId]?[index] ?? Data()
    }
}

private final class JournalPause: @unchecked Sendable {
    private var continuation: CheckedContinuation<Void, Never>?

    func wait() async {
        await withCheckedContinuation { continuation = $0 }
    }

    func resume() {
        continuation?.resume()
        continuation = nil
    }
}

private final class JournalTransport: HTTPTransport, @unchecked Sendable {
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
