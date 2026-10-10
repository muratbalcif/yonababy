import Foundation

protocol JournalRepositoryProtocol: Sendable {
    func list(page: Int, limit: Int) async throws -> JournalListPage
    func read(id: String) async throws -> JournalEntry
    func create(_ body: JournalWriteBody) async throws -> JournalEntry
    func update(id: String, body: JournalWriteBody) async throws -> JournalEntry
    func remove(id: String) async throws
}

extension JournalRepositoryProtocol {
    func list(page: Int) async throws -> JournalListPage {
        try await list(page: page, limit: 20)
    }
}

struct JournalRepository: JournalRepositoryProtocol, Sendable {
    var api: APIClient

    func list(page: Int, limit: Int) async throws -> JournalListPage {
        try await api.get(Endpoint.journalList(page: page, limit: limit))
    }

    func read(id: String) async throws -> JournalEntry {
        try await api.get(Endpoint.journalEntry(id))
    }

    func create(_ body: JournalWriteBody) async throws -> JournalEntry {
        try await api.post(Endpoint.journal, body: body)
    }

    func update(id: String, body: JournalWriteBody) async throws -> JournalEntry {
        try await api.patch(Endpoint.journalEntry(id), body: body)
    }

    func remove(id: String) async throws {
        try await api.delete(Endpoint.journalEntry(id))
    }
}
