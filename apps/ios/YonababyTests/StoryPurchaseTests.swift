import XCTest
@testable import Yonababy

@MainActor
final class StoryPurchaseTests: XCTestCase {
    func testPreviewStaysWhenPurchaseIsNotConfigured() async {
        let journal = PurchaseJournalFake()
        journal.page = JournalListPage(items: [storyEntry(body: "Önizleme metni")], page: 1, hasMore: false)
        let story = StoryViewModel(journal: journal, titles: freshDefaults(), purchases: LockedStoryPurchases(), checkout: ScriptedCheckout())
        await story.load(userId: "ada")
        XCTAssertEqual(story.items.first?.body, "Önizleme metni")
        XCTAssertFalse(story.access.entitled)
        XCTAssertFalse(story.access.configured)
        await story.buy()
        XCTAssertEqual(story.purchaseNotice, "Satın alma henüz yapılandırılmadı.")
        XCTAssertFalse(story.access.entitled)
    }

    func testMissingPhotoStoreKeepsTheTextPreview() async {
        let journal = PurchaseJournalFake()
        journal.page = JournalListPage(items: [storyEntry(body: "Metin duruyor")], page: 1, hasMore: false)
        journal.mediaFailure = APIFailure(status: 404, message: "Anı bulunamadı.")
        let story = StoryViewModel(journal: journal, titles: freshDefaults(), purchases: LockedStoryPurchases(), checkout: ScriptedCheckout())
        await story.load(userId: "ada")
        XCTAssertEqual(story.items.first?.body, "Metin duruyor")
        XCTAssertTrue(story.photos.isEmpty)
        XCTAssertNil(story.purchaseNotice)
        XCTAssertFalse(story.access.entitled)
    }

    func testLoadedPhotoStaysOnItsMemoryWithoutUnlockingThePdf() async {
        let journal = PurchaseJournalFake()
        journal.page = JournalListPage(items: [storyEntry(body: "Fotoğraflı anı")], page: 1, hasMore: false)
        journal.media = [JournalMediaItem(id: "photo-1")]
        journal.mediaBytes = Data([0x89, 0x50, 0x4e, 0x47])
        let story = StoryViewModel(journal: journal, titles: freshDefaults(), purchases: LockedStoryPurchases(), checkout: ScriptedCheckout())
        await story.load(userId: "ada")
        XCTAssertEqual(story.photos["1"]?.count, 1)
        XCTAssertEqual(story.items.first?.body, "Fotoğraflı anı")
        XCTAssertNil(story.purchaseNotice)
        XCTAssertFalse(story.access.entitled)
    }

    func testCancelledPurchaseDoesNotUnlockThePdf() async {
        let checkout = ScriptedCheckout()
        checkout.purchaseError = .cancelled
        let purchases = ScriptedPurchases()
        purchases.access = StoryAccess(entitled: false, configured: true, productId: "story.book", priceLabel: "19,90 TL")
        let story = StoryViewModel(journal: PurchaseJournalFake(), titles: freshDefaults(), purchases: purchases, checkout: checkout)
        await story.load(userId: "ada")
        await story.buy()
        XCTAssertFalse(story.access.entitled)
        XCTAssertNil(story.purchaseNotice)
        XCTAssertEqual(purchases.verifies, 0)
    }

    func testVerifiedPurchaseCanCreateThePdfAndAFailureKeepsTheRight() async {
        let checkout = ScriptedCheckout()
        checkout.receipt = StoryReceipt(store: "app_store", productId: "story.book", transactionId: "tx-1", receipt: "signed")
        let purchases = ScriptedPurchases()
        purchases.access = StoryAccess(entitled: false, configured: true, productId: "story.book", priceLabel: "19,90 TL")
        purchases.verified = StoryAccess(entitled: true, configured: true, productId: "story.book", priceLabel: "19,90 TL")
        purchases.pdf = Data("pdf".utf8)
        let story = StoryViewModel(journal: PurchaseJournalFake(), titles: freshDefaults(), purchases: purchases, checkout: checkout)
        await story.load(userId: "ada")
        await story.buy()
        XCTAssertTrue(story.access.entitled)
        XCTAssertEqual(checkout.finished, ["tx-1"])
        await story.createPdf()
        XCTAssertNotNil(story.sharedPdf)
        purchases.pdfError = APIFailure(status: 500, message: "PDF oluşturulamadı. Satın alma hakkın duruyor.")
        story.sharedPdf = nil
        await story.createPdf()
        XCTAssertTrue(story.access.entitled)
        XCTAssertEqual(story.purchaseNotice, "PDF oluşturulamadı. Satın alma hakkın duruyor.")
    }

    func testRelaunchReadsTheStoredEntitlement() async {
        let purchases = ScriptedPurchases()
        purchases.access = StoryAccess(entitled: true, configured: true, productId: "story.book", priceLabel: "19,90 TL")
        let story = StoryViewModel(journal: PurchaseJournalFake(), titles: freshDefaults(), purchases: purchases, checkout: ScriptedCheckout())
        await story.load(userId: "ada")
        XCTAssertTrue(story.access.entitled)
        XCTAssertEqual(story.title, BirthRules.defaultTitle)
    }

    private func freshDefaults() -> UserDefaults {
        UserDefaults(suiteName: UUID().uuidString)!
    }

    private func storyEntry(body: String) -> JournalEntry {
        JournalEntry(id: "1", displayTitle: "Anı", body: body, entryDate: "2026-08-20", pregnancyWeek: 12, pregnancyDay: 1, mood: "peaceful")
    }
}

private final class LockedStoryPurchases: StoryPurchaseRepository, @unchecked Sendable {
    func status() async throws -> StoryAccess { .locked }
    func verify(_ receipt: StoryReceipt) async throws -> StoryAccess { throw StoryCheckoutError.notConfigured }
    func restore(_ receipts: [StoryReceipt]) async throws -> StoryAccess { throw StoryCheckoutError.notConfigured }
    func previewPdf(title: String) async throws -> Data { Data("preview".utf8) }
    func downloadPdf(title: String) async throws -> Data { throw StoryCheckoutError.notConfigured }
}

private final class ScriptedPurchases: StoryPurchaseRepository, @unchecked Sendable {
    var access = StoryAccess.locked
    var verified = StoryAccess.locked
    var pdf = Data()
    var pdfError: APIFailure?
    var verifies = 0

    func status() async throws -> StoryAccess { access }
    func verify(_ receipt: StoryReceipt) async throws -> StoryAccess {
        verifies += 1
        access = verified
        return verified
    }
    func restore(_ receipts: [StoryReceipt]) async throws -> StoryAccess { access }
    func previewPdf(title: String) async throws -> Data { Data("preview".utf8) }
    func downloadPdf(title: String) async throws -> Data {
        if let pdfError { throw pdfError }
        return pdf
    }
}

@MainActor
private final class ScriptedCheckout: StoryCheckout {
    var receipt: StoryReceipt?
    var purchaseError: StoryCheckoutError?
    var finished: [String] = []

    func purchase(productId: String) async throws -> StoryReceipt {
        if let purchaseError { throw purchaseError }
        guard let receipt else { throw StoryCheckoutError.notConfigured }
        return receipt
    }

    func restore(productId: String) async throws -> [StoryReceipt] { [] }
    func finish(transactionId: String) async { finished.append(transactionId) }
}

private final class PurchaseJournalFake: JournalRepositoryProtocol, @unchecked Sendable {
    var page = JournalListPage(items: [], page: 1, hasMore: false)
    var media: [JournalMediaItem] = []
    var mediaBytes = Data()
    var mediaFailure: APIFailure?
    func list(page: Int, limit: Int) async throws -> JournalListPage { self.page }
    func mediaList(entryId: String) async throws -> [JournalMediaItem] {
        if let mediaFailure { throw mediaFailure }
        return media
    }
    func mediaContent(entryId: String, mediaId: String) async throws -> Data { mediaBytes }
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
