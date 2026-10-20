import XCTest
@testable import Yonababy

@MainActor
final class JournalPhotoTests: XCTestCase {
    func testSavingSelectedPhotosDoesNotLaunchAnAdAgain() async {
        let repository = PhotoJournal()
        repository.allowance.rewardRequired = true
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        model.stage(Data([1]))
        model.stage(Data([2]))
        await model.submit(entryId: "entry")
        XCTAssertEqual(rewards.calls, 0)
        XCTAssertEqual(repository.uploads, 2)
    }

    func testFreePhotoUploadsWithoutAReward() async {
        let repository = PhotoJournal()
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        model.stage(Data([1, 2, 3]))
        await model.submit(entryId: "entry")
        XCTAssertEqual(repository.uploads, 1)
        XCTAssertEqual(rewards.calls, 0)
        XCTAssertNil(model.pending)
    }

    func testSpentFreePhotoAsksForARewardAndKeepsTheSelection() async {
        let repository = PhotoJournal()
        repository.allowance.freeAvailable = false
        repository.allowance.freeUsed = true
        repository.allowance.rewardRequired = true
        let rewards = PhotoReward()
        rewards.result = .unavailable
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        model.stage(Data([9]))
        await model.submit(entryId: "entry")
        XCTAssertEqual(repository.uploads, 0)
        XCTAssertEqual(model.pending, Data([9]))
        XCTAssertEqual(model.notice, JournalCopy.photoAdUnavailable)
    }

    func testUploadStartsOnlyAfterTheRewardIsVerified() async {
        let repository = PhotoJournal()
        repository.allowance.freeAvailable = false
        repository.allowance.freeUsed = true
        repository.allowance.rewardRequired = true
        repository.allowance.rewardAvailable = 0
        let rewards = PhotoReward()
        rewards.result = .earned
        rewards.onWatch = { repository.allowance.rewardAvailable = 1 }
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        model.stage(Data([4]))
        await model.submit(entryId: "entry")
        XCTAssertEqual(rewards.calls, 1)
        XCTAssertEqual(repository.uploads, 1)
        XCTAssertNil(model.pending)
    }

    func testAFailedUploadKeepsThePhotoAndReportsTheRight() async {
        let repository = PhotoJournal()
        repository.uploadError = APIFailure(status: 503, message: "disk", code: "storage_not_configured")
        let model = JournalPhotoModel(journal: repository, rewards: PhotoReward())
        model.stage(Data([7]))
        await model.submit(entryId: "entry")
        XCTAssertEqual(model.pending, Data([7]))
        XCTAssertEqual(model.notice, "Fotoğraf yükleme hizmeti henüz hazır değil. Lütfen daha sonra tekrar deneyin.")
    }

    func testASecondRewardCallbackDoesNotUploadTwice() async {
        let repository = PhotoJournal()
        repository.allowance.freeAvailable = false
        repository.allowance.freeUsed = true
        repository.allowance.rewardRequired = true
        let rewards = PhotoReward()
        rewards.result = .earned
        rewards.onWatch = { repository.allowance.rewardAvailable = 1 }
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        model.stage(Data([8]))
        await model.submit(entryId: "entry")
        await model.submit(entryId: "entry")
        XCTAssertEqual(repository.uploads, 1)
        XCTAssertEqual(rewards.calls, 1)
    }

    func testThreePhotosDisableAnotherAdd() async {
        let repository = PhotoJournal()
        repository.allowance.entryPhotoCount = 3
        repository.allowance.entryPhotoRemaining = 0
        repository.allowance.freeAvailable = false
        repository.allowance.rewardRequired = false
        let model = JournalPhotoModel(journal: repository, rewards: PhotoReward())
        model.stage(Data([1]))
        await model.refresh(entryId: "entry")
        await model.submit(entryId: "entry")
        XCTAssertEqual(repository.uploads, 0)
        XCTAssertEqual(model.notice, JournalCopy.photoLimit)
        XCTAssertEqual(model.summary, JournalCopy.photoLimit)
    }

    func testExtraPhotosStayBehindAReward() async {
        let repository = PhotoJournal()
        let rewards = PhotoReward()
        rewards.result = .unavailable
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        model.stage(Data([1]))
        model.stage(Data([2]))
        model.stage(Data([3]))
        model.stage(Data([4]))
        XCTAssertEqual(model.queued.count, 3)
        await model.submit(entryId: "entry")
        XCTAssertEqual(repository.uploads, 1)
        XCTAssertEqual(rewards.calls, 1)
        XCTAssertEqual(model.pending, Data([2]))
        XCTAssertEqual(model.notice, JournalCopy.photoAdUnavailable)
    }

    func testEachExtraPhotoUploadsAfterItsOwnReward() async {
        let repository = PhotoJournal()
        let rewards = PhotoReward()
        rewards.result = .earned
        rewards.onWatch = { repository.allowance.rewardAvailable = 1 }
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        model.stage(Data([1]))
        model.stage(Data([2]))
        model.stage(Data([3]))
        await model.submit(entryId: "entry")
        XCTAssertEqual(rewards.calls, 2)
        XCTAssertEqual(repository.uploads, 3)
        XCTAssertNil(model.pending)
        XCTAssertEqual(model.sent, [Data([1]), Data([2]), Data([3])])
    }
}

@MainActor
private final class PhotoReward: JournalRewardPlaying {
    var result = AdRewardResult.earned
    var calls = 0
    var onWatch: () -> Void = {}

    func watch(customData: String) async -> AdRewardResult {
        calls += 1
        onWatch()
        return result
    }
}

private final class PhotoJournal: JournalRepositoryProtocol, @unchecked Sendable {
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
    var uploadError: APIFailure?

    func list(page: Int, limit: Int) async throws -> JournalListPage {
        JournalListPage(items: [], page: 1, hasMore: false)
    }

    func read(id: String) async throws -> JournalEntry {
        JournalEntry(id: id, displayTitle: "Anı")
    }

    func create(_ body: JournalWriteBody) async throws -> JournalEntry {
        JournalEntry(id: "new", displayTitle: "Anı")
    }

    func update(id: String, body: JournalWriteBody) async throws -> JournalEntry {
        JournalEntry(id: id, displayTitle: "Anı")
    }

    func remove(id: String) async throws {}

    func photoAllowance(entryId: String) async throws -> PhotoAllowance { allowance }

    func photoChallenge() async throws -> PhotoChallenge {
        PhotoChallenge(challengeId: "c1", customData: "c1")
    }

    func uploadPhoto(entryId: String, jpeg: Data) async throws -> JournalMediaItem {
        if let uploadError { throw uploadError }
        uploads += 1
        allowance.entryPhotoCount += 1
        allowance.entryPhotoRemaining = max(0, allowance.entryPhotoLimit - allowance.entryPhotoCount)
        allowance.freeAvailable = false
        allowance.freeUsed = true
        allowance.rewardAvailable = max(0, allowance.rewardAvailable - 1)
        allowance.rewardRequired = allowance.entryPhotoRemaining > 0 && allowance.rewardAvailable < 1
        return JournalMediaItem(id: "m\(uploads)")
    }
}
