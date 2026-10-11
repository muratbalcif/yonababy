import Foundation

protocol PrenatalRepositoryProtocol: Sendable {
    func load() async throws -> PrenatalBoard
    func add(_ body: PrenatalWrite) async throws -> PrenatalBoard
    func update(id: String, body: PrenatalWrite) async throws -> PrenatalBoard
    func remove(id: String) async throws -> PrenatalBoard
    func attach(id: String, bytes: Data, contentType: String) async throws -> PrenatalBoard
}

struct PrenatalRepository: PrenatalRepositoryProtocol, Sendable {
    var api: APIClient

    func load() async throws -> PrenatalBoard {
        try await api.get("/api/v1/prenatal-tests")
    }

    func add(_ body: PrenatalWrite) async throws -> PrenatalBoard {
        try await api.post("/api/v1/prenatal-tests/items", body: body)
    }

    func update(id: String, body: PrenatalWrite) async throws -> PrenatalBoard {
        try await api.patch("/api/v1/prenatal-tests/items/\(id)", body: body)
    }

    func remove(id: String) async throws -> PrenatalBoard {
        try await api.delete("/api/v1/prenatal-tests/items/\(id)", body: EmptyPrenatalBody())
    }

    func attach(id: String, bytes: Data, contentType: String) async throws -> PrenatalBoard {
        let _: PrenatalUpload = try await api.postBytes("/api/v1/prenatal-tests/items/\(id)/attachments", body: bytes, contentType: contentType)
        return try await load()
    }
}

private struct EmptyPrenatalBody: Encodable {}
