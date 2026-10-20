import XCTest
@testable import Yonababy

@MainActor
final class JournalPhotoTests: XCTestCase {
    func testPhotoPreparationBlocksSaveAndCannotStageIntoAnotherEditor() {
        let model = JournalPhotoModel(journal: PhotoJournal(), rewards: PhotoReward())
        let ticket = model.beginPreparingSelection()
        XCTAssertTrue(model.busy)
        model.clear()
        let current = model.beginPreparingSelection()
        model.stage(Data([1]), selection: ticket)
        model.finishPreparingSelection(ticket)
        XCTAssertTrue(model.queued.isEmpty)
        XCTAssertTrue(model.busy)
        model.stage(Data([2]), selection: current)
        model.finishPreparingSelection(current)
        XCTAssertEqual(model.queued, [Data([2])])
        XCTAssertFalse(model.busy)
    }

    func testFirstPhotoOpensThePickerWithoutAnAd() async {
        let repository = PhotoJournal()
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        await model.requestPicker(entryId: nil)
        XCTAssertTrue(model.pickerPresented)
        XCTAssertFalse(model.confirmPhotoReward)
        XCTAssertEqual(rewards.calls, 0)
    }

    func testSecondPhotoWaitsForExplicitConfirmation() async {
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: PhotoJournal(), rewards: rewards)
        model.stage(Data([1]))
        await model.requestPicker(entryId: nil)
        XCTAssertTrue(model.confirmPhotoReward)
        XCTAssertFalse(model.pickerPresented)
        XCTAssertEqual(rewards.calls, 0)
        XCTAssertTrue(model.pickerNeedsReward)
    }

    func testCancellingConfirmationPreservesTheDraftAndDoesNotPlayAnAd() async {
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: PhotoJournal(), rewards: rewards)
        model.stage(Data([1]))
        await model.requestPicker(entryId: nil)
        model.cancelPhotoReward()
        XCTAssertFalse(model.confirmPhotoReward)
        XCTAssertFalse(model.pickerPresented)
        XCTAssertEqual(model.queued, [Data([1])])
        XCTAssertEqual(rewards.calls, 0)
        XCTAssertNil(model.notice)
    }

    func testCompletedAdOpensOnePhotoPickerAndSaveDoesNotReplayIt() async {
        let repository = PhotoJournal()
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        model.stage(Data([1]))
        await model.requestPicker(entryId: nil)
        // SwiftUI dismisses the alert binding before its async action executes.
        model.confirmPhotoReward = false
        await model.approvePhotoReward()
        XCTAssertEqual(rewards.calls, 1)
        XCTAssertTrue(model.pickerPresented)
        XCTAssertFalse(model.confirmPhotoReward)
        model.pickerPresented = false
        model.stage(Data([2]))
        await model.submit(entryId: "entry")
        XCTAssertEqual(repository.uploads, 2)
        XCTAssertEqual(rewards.calls, 1)
        XCTAssertNil(model.pending)
        await model.requestPicker(entryId: "entry")
        XCTAssertTrue(model.confirmPhotoReward)
        XCTAssertEqual(rewards.calls, 1)
    }

    func testClosingPickerKeepsTheEarnedSelectionCredit() async {
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: PhotoJournal(), rewards: rewards)
        model.stage(Data([1]))
        await model.requestPicker(entryId: nil)
        await model.approvePhotoReward()
        model.pickerPresented = false
        await model.requestPicker(entryId: nil)
        XCTAssertTrue(model.pickerPresented)
        XCTAssertFalse(model.confirmPhotoReward)
        XCTAssertFalse(model.pickerNeedsReward)
        XCTAssertEqual(rewards.calls, 1)
    }

    func testUnavailableAdDoesNotOpenThePickerOrDiscardPhotos() async {
        let rewards = PhotoReward()
        rewards.result = .unavailable
        let model = JournalPhotoModel(journal: PhotoJournal(), rewards: rewards)
        model.stage(Data([1]))
        await model.requestPicker(entryId: nil)
        await model.approvePhotoReward()
        XCTAssertFalse(model.pickerPresented)
        XCTAssertEqual(model.queued, [Data([1])])
        XCTAssertEqual(model.notice, JournalCopy.photoAdUnavailable)
    }

    func testRewardCannotReopenAnEditorThatWasCleared() async {
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: PhotoJournal(), rewards: rewards)
        model.stage(Data([1]))
        await model.requestPicker(entryId: nil)
        rewards.onWatch = { model.clear() }
        await model.approvePhotoReward()
        XCTAssertFalse(model.pickerPresented)
        XCTAssertFalse(model.confirmPhotoReward)
        XCTAssertTrue(model.queued.isEmpty)
        XCTAssertFalse(model.busy)
    }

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

    func testFailedUploadKeepsThePhotoAndExplainsStorageFailure() async {
        let repository = PhotoJournal()
        repository.uploadError = APIFailure(status: 503, message: "disk", code: "storage_not_configured")
        let model = JournalPhotoModel(journal: repository, rewards: PhotoReward())
        model.stage(Data([7]))
        await model.submit(entryId: "entry")
        XCTAssertEqual(model.pending, Data([7]))
        XCTAssertEqual(model.notice, "Fotoğraf yükleme hizmeti henüz hazır değil. Lütfen daha sonra tekrar deneyin.")
    }

    func testThreePhotosDisableAnotherSelection() async {
        let repository = PhotoJournal()
        repository.allowance.entryPhotoCount = 3
        repository.allowance.entryPhotoRemaining = 0
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        await model.requestPicker(entryId: "entry")
        XCTAssertFalse(model.pickerPresented)
        XCTAssertFalse(model.confirmPhotoReward)
        XCTAssertEqual(rewards.calls, 0)
        XCTAssertEqual(model.notice, JournalCopy.photoLimit)
    }

    func testExistingPhotosRequireConfirmationBeforeAnotherSelection() async {
        let repository = PhotoJournal()
        repository.allowance.entryPhotoCount = 1
        repository.allowance.entryPhotoRemaining = 2
        let rewards = PhotoReward()
        let model = JournalPhotoModel(journal: repository, rewards: rewards)
        await model.requestPicker(entryId: "entry")
        XCTAssertTrue(model.confirmPhotoReward)
        XCTAssertTrue(model.pickerNeedsReward)
        XCTAssertFalse(model.pickerPresented)
        XCTAssertEqual(rewards.calls, 0)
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
