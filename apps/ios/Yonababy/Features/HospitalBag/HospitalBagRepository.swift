import Foundation

protocol HospitalBagRepositoryProtocol: Sendable {
    func load() async throws -> HospitalBag
    func add(_ body: HospitalBagWrite) async throws -> HospitalBag
    func update(id: String, body: HospitalBagWrite) async throws -> HospitalBag
    func remove(id: String) async throws -> HospitalBag
    func reset() async throws -> HospitalBag
    func lists() async throws -> [HospitalBagList]
    func list(code: String) async throws -> HospitalBagListDetail
    func applyList(code: String, itemIds: [String]?) async throws -> HospitalBagApply
    func guides() async throws -> [HospitalBagGuide]
}

struct HospitalBagRepository: HospitalBagRepositoryProtocol, Sendable {
    var api: APIClient

    func load() async throws -> HospitalBag {
        try await api.get("/api/v1/hospital-bag")
    }

    func add(_ body: HospitalBagWrite) async throws -> HospitalBag {
        try await api.post("/api/v1/hospital-bag/items", body: body)
    }

    func update(id: String, body: HospitalBagWrite) async throws -> HospitalBag {
        try await api.patch("/api/v1/hospital-bag/items/\(id)", body: body)
    }

    func remove(id: String) async throws -> HospitalBag {
        try await api.delete("/api/v1/hospital-bag/items/\(id)", body: EmptyBagBody())
    }

    func reset() async throws -> HospitalBag {
        try await api.post("/api/v1/hospital-bag/reset", body: EmptyBagBody())
    }

    func lists() async throws -> [HospitalBagList] {
        let page: HospitalBagListPage = try await api.get("/api/v1/hospital-bag/lists")
        return page.items
    }

    func list(code: String) async throws -> HospitalBagListDetail {
        try await api.get("/api/v1/hospital-bag/lists/\(code)")
    }

    func applyList(code: String, itemIds: [String]?) async throws -> HospitalBagApply {
        try await api.post("/api/v1/hospital-bag/lists/\(code)", body: HospitalBagApplyBody(itemIds: itemIds))
    }

    func guides() async throws -> [HospitalBagGuide] {
        let page: HospitalBagGuidePage = try await api.get("/api/v1/hospital-bag/guides")
        return page.items
    }
}

private struct EmptyBagBody: Encodable {}
