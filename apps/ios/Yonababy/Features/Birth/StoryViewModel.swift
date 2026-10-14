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
        self.userId = userId
        title = storedTitle(userId)
        guard !busy else { return }
        busy = true
        notice = nil
        defer { busy = false }
        do {
            items = try await pages()
            await loadPhotos()
        } catch let failure as APIFailure {
            items = []
            notice = failure.message
        } catch {
            items = []
            notice = JournalCopy.failed
        }
        await refreshPurchase()
    }

    private func loadPhotos() async {
        var loaded: [String: [Data]] = [:]
        for entry in items {
            do {
                let refs = try await journal.mediaList(entryId: entry.id)
                var images: [Data] = []
                for ref in refs {
                    if let data = try? await journal.mediaContent(entryId: entry.id, mediaId: ref.id), !data.isEmpty {
                        images.append(data)
                    }
                }
                if !images.isEmpty {
                    loaded[entry.id] = images
                }
            } catch let failure as APIFailure where failure.status == 404 {
                photos = [:]
                return
            } catch {
                continue
            }
        }
        photos = loaded
    }

    func buy() async {
        guard !purchaseBusy else { return }
        guard access.configured, let productId = access.productId, !productId.isEmpty else {
            purchaseNotice = "Satın alma henüz yapılandırılmadı."
            return
        }
        purchaseBusy = true
        defer { purchaseBusy = false }
        do {
            let receipt = try await checkout.purchase(productId: productId)
            access = try await purchases.verify(receipt)
            purchaseRecoveryPending = !access.entitled
            purchaseNotice = access.entitled ? nil : "Satın alma doğrulanamadı. İşlem daha sonra yeniden kontrol edilecek."
            if access.entitled {
                await checkout.finish(transactionId: receipt.transactionId)
            }
        } catch StoryCheckoutError.cancelled {
            purchaseNotice = nil
        } catch StoryCheckoutError.notConfigured {
            purchaseNotice = "Satın alma henüz yapılandırılmadı."
        } catch StoryCheckoutError.pending {
            purchaseNotice = "Satın alma bekliyor. Mağaza işlemi bitince yeniden dene."
        } catch let failure as APIFailure {
            purchaseRecoveryPending = true
            purchaseNotice = "Ödemeniz işlenmiş olabilir. Satın almayı geri yükleyerek tekrar doğrulayın. " + failure.message
        } catch let failure as StoryCheckoutError {
            if case .failed(let message) = failure {
                purchaseNotice = message
            }
        } catch {
            purchaseRecoveryPending = true
            purchaseNotice = "Ödemeniz işlenmiş olabilir. Satın almayı geri yükleyerek tekrar doğrulayın."
        }
    }

    // Reconcile purchases that finish while the sheet is pending or after an interrupted verification.
    func observeTransactionUpdates() async {
        for await update in Transaction.updates {
            guard !Task.isCancelled else { return }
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
                if verified.entitled {
                    access = verified
                    purchaseRecoveryPending = false
                    purchaseNotice = nil
                    await transaction.finish()
                }
            } catch {
                purchaseRecoveryPending = true
                purchaseNotice = "Satın alma işleminiz bekliyor. Geri yüklemeyi deneyin."
            }
        }
    }

    func restorePurchases() async {
        guard !purchaseBusy else { return }
        guard access.configured, let productId = access.productId, !productId.isEmpty else {
            purchaseNotice = "Satın alma henüz yapılandırılmadı."
            return
        }
        purchaseBusy = true
        defer { purchaseBusy = false }
        do {
            let receipts = try await checkout.restore(productId: productId)
            guard !receipts.isEmpty else {
                purchaseNotice = "Geri yüklenecek satın alma yok."
                return
            }
            access = try await purchases.restore(receipts)
            if access.entitled {
                purchaseRecoveryPending = false
                for receipt in receipts {
                    await checkout.finish(transactionId: receipt.transactionId)
                }
                purchaseNotice = nil
            }
        } catch let failure as APIFailure {
            purchaseNotice = failure.message
        } catch {
            purchaseNotice = "Satın alma doğrulanamadı."
        }
    }

    func previewPdf() async {
        guard !purchaseBusy else { return }
        purchaseBusy = true
        defer { purchaseBusy = false }
        do {
            let data = try await purchases.previewPdf(title: title)
            let url = FileManager.default.temporaryDirectory.appendingPathComponent("yonababy-on-izleme.pdf")
            try data.write(to: url, options: .atomic)
            sharedPdf = SharedPdf(url: url)
            purchaseNotice = nil
        } catch let failure as APIFailure {
            purchaseNotice = failure.message
        } catch {
            purchaseNotice = "Ön izleme oluşturulamadı."
        }
    }

    func createPdf(trial: Bool = false) async {
        guard (trial || access.entitled), !purchaseBusy else { return }
        purchaseBusy = true
        defer { purchaseBusy = false }
        do {
            let data = try await purchases.downloadPdf(title: title)
            let url = FileManager.default.temporaryDirectory.appendingPathComponent("benim-hamilelik-hikayem.pdf")
            try data.write(to: url, options: .atomic)
            sharedPdf = SharedPdf(url: url)
            purchaseNotice = nil
        } catch let failure as APIFailure {
            purchaseNotice = failure.message
        } catch {
            purchaseNotice = "PDF oluşturulamadı. Satın alma hakkın duruyor."
        }
    }

    private func refreshPurchase() async {
        do {
            let latest = try await purchases.status()
            access = latest
            let storePrice = await storePrice(latest.productId)
            if let storePrice { access.priceLabel = storePrice }
            guard latest.configured, let productId = latest.productId, !latest.entitled else { return }
            let receipts = try await checkout.restore(productId: productId)
            guard !receipts.isEmpty else { return }
            access = try await purchases.restore(receipts)
            if let storePrice { access.priceLabel = storePrice }
            if access.entitled {
                purchaseRecoveryPending = false
                for receipt in receipts {
                    await checkout.finish(transactionId: receipt.transactionId)
                }
            }
        } catch let failure as APIFailure {
            purchaseNotice = failure.message
        } catch {
            purchaseNotice = "Satın alma durumu alınamadı."
        }
    }

    private func storePrice(_ productId: String?) async -> String? {
        guard let productId, !productId.isEmpty else { return nil }
        let price = await checkout.displayPrice(productId: productId)
        return price?.isEmpty == false ? price : nil
    }

    func saveTitle(_ value: String) {
        let clean = value.trimmingCharacters(in: .whitespacesAndNewlines)
        title = clean.isEmpty ? BirthRules.defaultTitle : String(clean.prefix(80))
        guard !userId.isEmpty else { return }
        titles.set(title, forKey: titleKey(userId))
    }

    private func pages() async throws -> [JournalEntry] {
        var page = 1
        var collected: [JournalEntry] = []
        while page <= 10 {
            let result = try await journal.list(page: page)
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

    private func titleKey(_ userId: String) -> String {
        "yonababy.story.title.\(userId)"
    }
}
