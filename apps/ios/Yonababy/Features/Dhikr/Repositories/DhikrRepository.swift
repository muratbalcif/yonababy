import Foundation

protocol DhikrRepositoryProtocol: Sendable {
    func read(userId: String) throws -> String?
    func write(userId: String, raw: String) throws
}

struct DhikrRepository: DhikrRepositoryProtocol {
    var defaults: UserDefaults = .standard

    func read(userId: String) throws -> String? {
        guard !userId.isEmpty else { return nil }
        return defaults.string(forKey: key(userId))
    }

    func write(userId: String, raw: String) throws {
        guard !userId.isEmpty else { return }
        defaults.set(raw, forKey: key(userId))
    }

    private func key(_ userId: String) -> String { "dhikr.\(userId)" }
}
