import Foundation

protocol HospitalBagRepositoryProtocol: Sendable {
    func load() async throws -> HospitalBag
    func add(_ body: HospitalBagWrite) async throws -> HospitalBag
    func update(id: String, body: HospitalBagWrite) async throws -> HospitalBag
    func remove(id: String) async throws -> HospitalBag
    func reset() async throws -> HospitalBag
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
        try await api.delete("/api/v1/hospital-bag/items/\(id)")
    }

    func reset() async throws -> HospitalBag {
        try await api.post("/api/v1/hospital-bag/reset", body: EmptyBagBody())
    }
}

private struct EmptyBagBody: Encodable {}
