import Foundation
import StoreKit

struct StoryReceipt: Codable, Equatable {
    var store: String
    var productId: String
    var transactionId: String
    var receipt: String
}

struct StoryAccess: Equatable {
    var entitled: Bool
    var configured: Bool
    var productId: String?
    var priceLabel: String

    static let locked = StoryAccess(entitled: false, configured: false, productId: nil, priceLabel: L10n.storypurchase1990Tl)
}

enum StoryCheckoutError: Error, Equatable {
    case cancelled
    case notConfigured
    case pending
    case failed(String)
}

protocol StoryPurchaseRepository: Sendable {
    func status() async throws -> StoryAccess
    func verify(_ receipt: StoryReceipt) async throws -> StoryAccess
    func restore(_ receipts: [StoryReceipt]) async throws -> StoryAccess
    func previewPdf(title: String) async throws -> Data
    func downloadPdf(title: String) async throws -> Data
}

@MainActor
protocol StoryCheckout {
    func purchase(productId: String) async throws -> StoryReceipt
    func restore(productId: String) async throws -> [StoryReceipt]
    func finish(transactionId: String) async
    func displayPrice(productId: String) async -> String?
    func syncStore() async throws
}

extension StoryCheckout {
    func displayPrice(productId: String) async -> String? { nil }
    func syncStore() async throws {}
}

struct UnavailableStoryPurchaseRepository: StoryPurchaseRepository {
    func status() async throws -> StoryAccess { .locked }
    func verify(_ receipt: StoryReceipt) async throws -> StoryAccess { throw StoryCheckoutError.notConfigured }
    func restore(_ receipts: [StoryReceipt]) async throws -> StoryAccess { throw StoryCheckoutError.notConfigured }
    func previewPdf(title: String) async throws -> Data { throw StoryCheckoutError.notConfigured }
    func downloadPdf(title: String) async throws -> Data { throw StoryCheckoutError.notConfigured }
}

struct UnavailableStoryCheckout: StoryCheckout {
    func purchase(productId: String) async throws -> StoryReceipt { throw StoryCheckoutError.notConfigured }
    func restore(productId: String) async throws -> [StoryReceipt] { [] }
    func finish(transactionId: String) async {}
}

struct StoryPurchaseClient: StoryPurchaseRepository {
    var api: APIClient

    func status() async throws -> StoryAccess {
        let wire: StoryAccessWire = try await api.get(Endpoint.storyBookPurchase)
        return wire.access
    }

    func verify(_ receipt: StoryReceipt) async throws -> StoryAccess {
        let wire: StoryAccessWire = try await api.post(Endpoint.storyBookVerify, body: receipt)
        return wire.access
    }

    func restore(_ receipts: [StoryReceipt]) async throws -> StoryAccess {
        let wire: StoryAccessWire = try await api.post(Endpoint.storyBookRestore, body: StoryRestoreBody(store: "app_store", purchases: receipts))
        return wire.access
    }

    func previewPdf(title: String) async throws -> Data {
        var parts = URLComponents()
        parts.queryItems = [URLQueryItem(name: "title", value: title)]
        let query = parts.percentEncodedQuery.map { "?\($0)" } ?? ""
        return try await api.bytes(Endpoint.storyBookPreview + query)
    }

    func downloadPdf(title: String) async throws -> Data {
        var parts = URLComponents()
        parts.queryItems = [URLQueryItem(name: "title", value: title)]
        let query = parts.percentEncodedQuery.map { "?\($0)" } ?? ""
        return try await api.bytes(Endpoint.storyBookPdf + query)
    }
}

private struct StoryRestoreBody: Encodable {
    var store: String
    var purchases: [StoryReceipt]
}

private struct StoryAccessWire: Decodable {
    var entitled: Bool
    var stores: Stores
    var iosProductId: String?
    var priceLabel: String

    struct Stores: Decodable {
        var appStore: Bool
    }

    var access: StoryAccess {
        StoryAccess(
            entitled: entitled,
            configured: stores.appStore && !(iosProductId ?? "").isEmpty,
            productId: iosProductId,
            priceLabel: priceLabel.isEmpty ? StoryAccess.locked.priceLabel : priceLabel
        )
    }
}

@MainActor
final class StoreKitStoryCheckout: StoryCheckout {
    private var open: [String: Transaction] = [:]

    func displayPrice(productId: String) async -> String? {
        guard !productId.isEmpty else { return nil }
        return try? await Product.products(for: [productId]).first?.displayPrice
    }

    func purchase(productId: String) async throws -> StoryReceipt {
        guard !productId.isEmpty else { throw StoryCheckoutError.notConfigured }
        let products = try await Product.products(for: [productId])
        guard let product = products.first else { throw StoryCheckoutError.notConfigured }
        switch try await product.purchase() {
        case .success(let verification):
            guard case .verified(let transaction) = verification else {
                throw StoryCheckoutError.failed(L10n.storyviewmodelSatinAlmaDogrulanamadi)
            }
            let id = String(transaction.id)
            open[id] = transaction
            return StoryReceipt(store: "app_store", productId: transaction.productID, transactionId: id, receipt: verification.jwsRepresentation)
        case .userCancelled:
            throw StoryCheckoutError.cancelled
        case .pending:
            throw StoryCheckoutError.pending
        @unknown default:
            throw StoryCheckoutError.failed(L10n.storyviewmodelSatinAlmaDogrulanamadi)
        }
    }

    func syncStore() async throws {
        do {
            try await AppStore.sync()
        } catch StoreKitError.userCancelled {
            throw StoryCheckoutError.cancelled
        }
    }

    func restore(productId: String) async throws -> [StoryReceipt] {
        guard !productId.isEmpty else { return [] }
        var receipts: [StoryReceipt] = []
        for await result in Transaction.currentEntitlements {
            guard case .verified(let transaction) = result, transaction.productID == productId else { continue }
            let id = String(transaction.id)
            open[id] = transaction
            receipts.append(StoryReceipt(store: "app_store", productId: productId, transactionId: id, receipt: result.jwsRepresentation))
        }
        return receipts
    }

    func finish(transactionId: String) async {
        await open[transactionId]?.finish()
        open[transactionId] = nil
    }
}
