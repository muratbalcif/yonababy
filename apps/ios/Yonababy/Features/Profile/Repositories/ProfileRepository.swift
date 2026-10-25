import Foundation

protocol ProfileRepositoryProtocol: Sendable {
    func account() async throws -> ProfileAccount
    func pregnancy() async throws -> PregnancyProfile?
    func preferences() async throws -> ProfilePreferences
    func savePreferences(_ body: PreferenceWrite) async throws -> ProfilePreferences
    func saveName(_ body: DisplayNameBody) async throws -> ProfileAccount
    func requestDeletion() async throws -> DeletionRequest
    func cancelDeletion() async throws -> DeletionRequest
}

struct ProfileRepository: ProfileRepositoryProtocol {
    var api: APIClient

    func account() async throws -> ProfileAccount {
        try await api.get(Endpoint.me)
    }

    func pregnancy() async throws -> PregnancyProfile? {
        try await api.getIfPresent(Endpoint.pregnancy)
    }

    func preferences() async throws -> ProfilePreferences {
        try await api.get(Endpoint.preferences)
    }

    func savePreferences(_ body: PreferenceWrite) async throws -> ProfilePreferences {
        try await api.patch(Endpoint.preferences, body: body)
    }

    func saveName(_ body: DisplayNameBody) async throws -> ProfileAccount {
        try await api.patch(Endpoint.userProfile, body: body)
    }

    func requestDeletion() async throws -> DeletionRequest {
        try await api.delete(Endpoint.me, body: EmptyJSON())
    }

    func cancelDeletion() async throws -> DeletionRequest {
        try await api.post(Endpoint.deletionCancel, body: EmptyJSON())
    }
}
