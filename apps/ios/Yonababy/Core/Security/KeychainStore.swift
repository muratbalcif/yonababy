import Foundation
import Security

struct StoredTokens: Equatable, Sendable {
    var accessToken: String
    var refreshToken: String
    var sessionID: String = UUID().uuidString
}

protocol TokenStore: Sendable {
    func read() -> StoredTokens?
    @discardableResult
    func save(_ tokens: StoredTokens) -> OSStatus
    func clear()
    func rotate(_ tokens: StoredTokens, matching previous: StoredTokens) -> Bool
}

struct MemoryTokenStore: TokenStore {
    private let box = Box()

    final class Box: @unchecked Sendable {
        let lock = NSLock()
        var tokens: StoredTokens?
    }

    func read() -> StoredTokens? {
        box.lock.lock(); defer { box.lock.unlock() }
        return box.tokens
    }
    @discardableResult
    func save(_ tokens: StoredTokens) -> OSStatus {
        box.lock.lock(); defer { box.lock.unlock() }
        box.tokens = tokens
        return errSecSuccess
    }
    func clear() {
        box.lock.lock(); defer { box.lock.unlock() }
        box.tokens = nil
    }
    func rotate(_ tokens: StoredTokens, matching previous: StoredTokens) -> Bool {
        box.lock.lock(); defer { box.lock.unlock() }
        guard box.tokens == previous else { return false }
        box.tokens = tokens
        return true
    }
}

struct KeychainTokenStore: TokenStore {
    private let service = "com.yonababy.app.session"
    private static let lock = NSLock()

    func read() -> StoredTokens? {
        Self.lock.lock(); defer { Self.lock.unlock() }
        return readUnlocked()
    }

    private func readUnlocked() -> StoredTokens? {
        guard let data = load(),
              let json = try? JSONDecoder().decode(Payload.self, from: data) else {
            return nil
        }
        return StoredTokens(accessToken: json.accessToken, refreshToken: json.refreshToken, sessionID: json.sessionID ?? "legacy-keychain-session")
    }

    @discardableResult
    func save(_ tokens: StoredTokens) -> OSStatus {
        Self.lock.lock(); defer { Self.lock.unlock() }
        return saveUnlocked(tokens)
    }

    func rotate(_ tokens: StoredTokens, matching previous: StoredTokens) -> Bool {
        Self.lock.lock(); defer { Self.lock.unlock() }
        guard readUnlocked() == previous else { return false }
        return saveUnlocked(tokens) == errSecSuccess
    }

    private func saveUnlocked(_ tokens: StoredTokens) -> OSStatus {
        let payload = Payload(accessToken: tokens.accessToken, refreshToken: tokens.refreshToken, sessionID: tokens.sessionID)
        guard let data = try? JSONEncoder().encode(payload) else { return errSecParam }
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: "session",
            kSecValueData as String: data,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
        ]
        let match: [String: Any] = [kSecClass as String: kSecClassGenericPassword, kSecAttrService as String: service, kSecAttrAccount as String: "session"]
        let updated = SecItemUpdate(match as CFDictionary, [kSecValueData as String: data] as CFDictionary)
        return updated == errSecItemNotFound ? SecItemAdd(query as CFDictionary, nil) : updated
    }

    func clear() {
        Self.lock.lock(); defer { Self.lock.unlock() }
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: "session",
        ]
        SecItemDelete(query as CFDictionary)
    }

    private func load() -> Data? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: "session",
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne,
        ]
        var item: CFTypeRef?
        guard SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess else { return nil }
        return item as? Data
    }

    private struct Payload: Codable {
        var accessToken: String
        var refreshToken: String
        var sessionID: String?
    }
}

