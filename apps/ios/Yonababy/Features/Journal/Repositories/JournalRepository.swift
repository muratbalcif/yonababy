import Foundation

protocol JournalRepositoryProtocol: Sendable {
    func list(page: Int, limit: Int) async throws -> JournalListPage
    func list(page: Int, limit: Int, week: Int?) async throws -> JournalListPage
    func read(id: String) async throws -> JournalEntry
    func create(_ body: JournalWriteBody) async throws -> JournalEntry
    func update(id: String, body: JournalWriteBody) async throws -> JournalEntry
    func remove(id: String) async throws
    func photoAllowance(entryId: String) async throws -> PhotoAllowance
    func photoChallenge() async throws -> PhotoChallenge
    func uploadPhoto(entryId: String, jpeg: Data) async throws -> JournalMediaItem
    func mediaList(entryId: String) async throws -> [JournalMediaItem]
    func mediaContent(entryId: String, mediaId: String) async throws -> Data
    func cover(entryId: String) async throws -> Data?
}

private struct JournalMediaPage: Decodable {
    var items: [JournalMediaItem]
}

extension JournalRepositoryProtocol {
    func list(page: Int) async throws -> JournalListPage {
        try await list(page: page, limit: 20)
    }

    func list(page: Int, limit: Int, week: Int?) async throws -> JournalListPage {
        try await list(page: page, limit: limit)
    }

    func mediaList(entryId: String) async throws -> [JournalMediaItem] { [] }
    func mediaContent(entryId: String, mediaId: String) async throws -> Data { Data() }

    func cover(entryId: String) async throws -> Data? {
        guard let first = try await mediaList(entryId: entryId).first else { return nil }
        let data = try await mediaContent(entryId: entryId, mediaId: first.id)
        return data.isEmpty ? nil : data
    }
}

private struct PhotoChallengeBody: Encodable {}

struct JournalRepository: JournalRepositoryProtocol, Sendable {
    var api: APIClient

    func list(page: Int, limit: Int) async throws -> JournalListPage {
        try await list(page: page, limit: limit, week: nil)
    }

    func list(page: Int, limit: Int, week: Int?) async throws -> JournalListPage {
        try await api.get(Endpoint.journalList(page: page, limit: limit, week: week))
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

    func photoAllowance(entryId: String) async throws -> PhotoAllowance {
        try await api.get(Endpoint.journalPhotoAllowance(entryId))
    }

    func photoChallenge() async throws -> PhotoChallenge {
        try await api.post(Endpoint.journalPhotoChallenge, body: PhotoChallengeBody())
    }

    func uploadPhoto(entryId: String, jpeg: Data) async throws -> JournalMediaItem {
        try await api.postBytes(Endpoint.journalMedia(entryId), body: jpeg, contentType: "image/jpeg")
    }

    func mediaList(entryId: String) async throws -> [JournalMediaItem] {
        let page: JournalMediaPage = try await api.get(Endpoint.journalMedia(entryId))
        return page.items
    }

    func mediaContent(entryId: String, mediaId: String) async throws -> Data {
        try await api.bytes(Endpoint.journalMediaContent(entryId, mediaId))
    }
}
