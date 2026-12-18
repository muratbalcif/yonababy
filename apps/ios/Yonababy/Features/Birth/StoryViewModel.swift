import Foundation
import Observation
import StoreKit

struct SharedPdf: Identifiable, Equatable {
    var url: URL
    var id: String { url.path }
}

@MainActor
@Observable
final class StoryViewModel {
    private let journal: any JournalRepositoryProtocol
    private let purchases: any StoryPurchaseRepository
    private let checkout: any StoryCheckout
    private let titles: UserDefaults

    var items: [JournalEntry] = []
    var title = BirthRules.defaultTitle
    var busy = false
    var notice: String?
    var access = StoryAccess.locked
    var purchaseBusy = false
    var purchaseNotice: String?
    var purchaseRecoveryPending = false
    var sharedPdf: SharedPdf?
    var photos: [String: [Data]] = [:]
    private var userId = ""
    private var generation = 0

    init(
        journal: any JournalRepositoryProtocol,
        titles: UserDefaults = .standard,
        purchases: any StoryPurchaseRepository = UnavailableStoryPurchaseRepository(),
        checkout: any StoryCheckout
    ) {
        self.journal = journal
        self.titles = titles
        self.purchases = purchases
        self.checkout = checkout
    }

    var sections: [StorySection] { BirthRules.sections(items) }

    func load(userId: String) async {
        let ticket = generation
        self.userId = userId
        title = storedTitle(userId)
        guard !busy else { return }
        busy = true
        notice = nil
        defer { if ticket == generation { busy = false } }
        do {
            let loaded = try await pages()
            guard ticket == generation else { return }
            items = loaded
            await loadPhotos()
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            items = []
            notice = failure.message
        } catch {
            guard ticket == generation else { return }
            items = []
            notice = JournalCopy.failed
        }
        guard ticket == generation else { return }
        await refreshPurchase()
    }

    private func loadPhotos() async {
        let ticket = generation
        var loaded: [String: [Data]] = [:]
        for entry in items {
            guard ticket == generation else { return }
            do {
                let refs = try await journal.mediaList(entryId: entry.id)
                guard ticket == generation else { return }
                var images: [Data] = []
                for ref in refs {
                    guard ticket == generation else { return }
                    if let data = try? await journal.mediaContent(entryId: entry.id, mediaId: ref.id), !data.isEmpty {
                        images.append(data)
                    }
                }
                if !images.isEmpty {
                    loaded[entry.id] = images
                }
            } catch let failure as APIFailure where failure.status == 404 {
            guard ticket == generation else { return }
                photos = [:]
                return
            } catch {
            guard ticket == generation else { return }
                continue
            }
        }
        guard ticket == generation else { return }
        photos = loaded
    }

    func buy() async {
        let ticket = generation
        guard !purchaseBusy else { return }
        guard access.configured, let productId = access.productId, !productId.isEmpty else {
            purchaseNotice = L10n.storyviewmodelSatinAlmaHenuzYapilandirilmadi
            return
        }
        purchaseBusy = true
        defer { if ticket == generation { purchaseBusy = false } }
        do {
            let receipt = try await checkout.purchase(productId: productId)
            guard ticket == generation else { return }
            let verifiedAccess = try await purchases.verify(receipt)
            guard ticket == generation else { return }
            access = verifiedAccess
            purchaseRecoveryPending = !access.entitled
            purchaseNotice = access.entitled ? nil : L10n.storyviewmodelSatinAlmaDogrulanamadiIslemDahaSonraYenidenKontrol
            if access.entitled {
                await checkout.finish(transactionId: receipt.transactionId)
            }
        } catch StoryCheckoutError.cancelled {
            guard ticket == generation else { return }
            purchaseNotice = nil
        } catch StoryCheckoutError.notConfigured {
            guard ticket == generation else { return }
            purchaseNotice = L10n.storyviewmodelSatinAlmaHenuzYapilandirilmadi
        } catch StoryCheckoutError.pending {
            guard ticket == generation else { return }
            purchaseNotice = L10n.storyviewmodelSatinAlmaBekliyorMagazaIslemiBitinceYenidenDene
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            purchaseRecoveryPending = true
            purchaseNotice = L10n.storyviewmodelOdemenizIslenmisOlabilirSatinAlmayiGeriYukleyerekTekrar + failure.message
        } catch let failure as StoryCheckoutError {
            guard ticket == generation else { return }
            if case .failed(let message) = failure {
                purchaseNotice = message
            }
        } catch {
            guard ticket == generation else { return }
            purchaseRecoveryPending = true
            purchaseNotice = L10n.storyviewmodelOdemenizIslenmisOlabilirSatinAlmayiGeriYukleyerekTekrar0151a0
        }
    }

    // Reconcile purchases that finish while the sheet is pending or after an interrupted verification.
    func observeTransactionUpdates() async {
        let ticket = generation
        for await update in Transaction.updates {
            guard !Task.isCancelled, ticket == generation else { return }
            guard case .verified(let transaction) = update,
                  transaction.productID == access.productId else { continue }
            do {
                let receipt = StoryReceipt(
                    store: "app_store",
                    productId: transaction.productID,
                    transactionId: String(transaction.id),
                    receipt: update.jwsRepresentation
                )
                let verified = try await purchases.verify(receipt)
                guard ticket == generation else { return }
                if verified.entitled {
                    access = verified
                    purchaseRecoveryPending = false
                    purchaseNotice = nil
                    await transaction.finish()
                }
            } catch {
            guard ticket == generation else { return }
                purchaseRecoveryPending = true
                purchaseNotice = L10n.storyviewmodelSatinAlmaIsleminizBekliyorGeriYuklemeyiDeneyin
            }
        }
    }

    func restorePurchases() async {
        let ticket = generation
        guard !purchaseBusy else { return }
        guard access.configured, let productId = access.productId, !productId.isEmpty else {
            purchaseNotice = L10n.storyviewmodelSatinAlmaHenuzYapilandirilmadi
            return
        }
        purchaseBusy = true
        defer { if ticket == generation { purchaseBusy = false } }
        do {
            try await checkout.syncStore()
            guard ticket == generation else { return }
            let receipts = try await checkout.restore(productId: productId)
            guard ticket == generation else { return }
            guard !receipts.isEmpty else {
                purchaseNotice = L10n.storyviewmodelGeriYuklenecekSatinAlmaYok
                return
            }
            let verifiedAccess = try await purchases.restore(receipts)
            guard ticket == generation else { return }
            access = verifiedAccess
            if access.entitled {
                purchaseRecoveryPending = false
                for receipt in receipts {
                    await checkout.finish(transactionId: receipt.transactionId)
                }
                purchaseNotice = nil
            }
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            purchaseNotice = failure.message
        } catch StoryCheckoutError.cancelled {
            guard ticket == generation else { return }
            purchaseNotice = nil
        } catch {
            guard ticket == generation else { return }
            purchaseNotice = L10n.storyviewmodelSatinAlmaDogrulanamadi
        }
    }

    func previewPdf() async {
        let ticket = generation
        guard !purchaseBusy else { return }
        purchaseBusy = true
        defer { if ticket == generation { purchaseBusy = false } }
        do {
            let data = try await purchases.previewPdf(title: title)
            guard ticket == generation else { return }
            let url = FileManager.default.temporaryDirectory.appendingPathComponent("yonababy-on-izleme.pdf")
            try data.write(to: url, options: .atomic)
            sharedPdf = SharedPdf(url: url)
            purchaseNotice = nil
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            purchaseNotice = failure.message
        } catch {
            guard ticket == generation else { return }
            purchaseNotice = L10n.storyviewmodelOnIzlemeOlusturulamadi
        }
    }

    func createPdf(trial: Bool = false) async {
        let ticket = generation
        guard (trial || access.entitled), !purchaseBusy else { return }
        purchaseBusy = true
        defer { if ticket == generation { purchaseBusy = false } }
        do {
            let data = try await purchases.downloadPdf(title: title)
            guard ticket == generation else { return }
            let url = FileManager.default.temporaryDirectory.appendingPathComponent("benim-hamilelik-hikayem.pdf")
            try data.write(to: url, options: .atomic)
            sharedPdf = SharedPdf(url: url)
            purchaseNotice = nil
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            purchaseNotice = failure.message
        } catch {
            guard ticket == generation else { return }
            purchaseNotice = L10n.storyviewmodelPdfOlusturulamadiSatinAlmaHakkinDuruyor
        }
    }

    private func refreshPurchase() async {
        let ticket = generation
        do {
            let latest = try await purchases.status()
            guard ticket == generation else { return }
            access = latest
            let storePrice = await storePrice(latest.productId)
            guard ticket == generation else { return }
            if let storePrice { access.priceLabel = storePrice }
            guard latest.configured, let productId = latest.productId, !latest.entitled else { return }
            let receipts = try await checkout.restore(productId: productId)
            guard ticket == generation else { return }
            guard !receipts.isEmpty else { return }
            let verifiedAccess = try await purchases.restore(receipts)
            guard ticket == generation else { return }
            access = verifiedAccess
            if let storePrice { access.priceLabel = storePrice }
            if access.entitled {
                purchaseRecoveryPending = false
                for receipt in receipts {
                    await checkout.finish(transactionId: receipt.transactionId)
                }
            }
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            purchaseNotice = failure.message
        } catch {
            guard ticket == generation else { return }
            purchaseNotice = L10n.storyviewmodelSatinAlmaDurumuAlinamadi
        }
    }

    private func storePrice(_ productId: String?) async -> String? {
        let ticket = generation
        guard let productId, !productId.isEmpty else { return nil }
        let price = await checkout.displayPrice(productId: productId)
        guard ticket == generation else { return nil }
        return price?.isEmpty == false ? price : nil
    }

    func saveTitle(_ value: String) {
        let clean = value.trimmingCharacters(in: .whitespacesAndNewlines)
        title = clean.isEmpty ? BirthRules.defaultTitle : String(clean.prefix(80))
        guard !userId.isEmpty else { return }
        titles.set(title, forKey: titleKey(userId))
    }

    private func pages() async throws -> [JournalEntry] {
        let ticket = generation
        var page = 1
        var collected: [JournalEntry] = []
        while page <= 10 {
            let result = try await journal.list(page: page)
            guard ticket == generation else { throw CancellationError() }
            collected.append(contentsOf: result.items)
            if !result.hasMore { break }
            page += 1
        }
        return collected
    }

    private func storedTitle(_ userId: String) -> String {
        let stored = titles.string(forKey: titleKey(userId))?.trimmingCharacters(in: .whitespacesAndNewlines)
        return stored?.nilIfEmpty ?? BirthRules.defaultTitle
    }

    func clearSession() {
        generation += 1
        userId = ""
        items = []
        title = BirthRules.defaultTitle
        photos = [:]
        sharedPdf = nil
        busy = false
        notice = nil
        access = .locked
        purchaseBusy = false
        purchaseNotice = nil
        purchaseRecoveryPending = false
    }

    private func titleKey(_ userId: String) -> String {
        "yonababy.story.title.\(userId)"
    }
}
