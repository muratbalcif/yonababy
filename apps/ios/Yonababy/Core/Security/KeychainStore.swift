import Foundation
import Security

struct StoredTokens: Equatable, Sendable {
    var accessToken: String
    var refreshToken: String
}

protocol TokenStore: Sendable {
    func read() -> StoredTokens?
    @discardableResult
    func save(_ tokens: StoredTokens) -> OSStatus
    func clear()
}

struct MemoryTokenStore: TokenStore {
    private let box = Box()

    final class Box: @unchecked Sendable {
        var tokens: StoredTokens?
    }

    func read() -> StoredTokens? { box.tokens }
    @discardableResult
    func save(_ tokens: StoredTokens) -> OSStatus {
        box.tokens = tokens
        return errSecSuccess
    }
    func clear() { box.tokens = nil }
}

struct KeychainTokenStore: TokenStore {
    private let service = "com.yonababy.app.session"

    func read() -> StoredTokens? {
        guard let data = load(),
              let json = try? JSONDecoder().decode(Payload.self, from: data) else {
            return nil
        }
        return StoredTokens(accessToken: json.accessToken, refreshToken: json.refreshToken)
    }

    @discardableResult
    func save(_ tokens: StoredTokens) -> OSStatus {
        let payload = Payload(accessToken: tokens.accessToken, refreshToken: tokens.refreshToken)
        guard let data = try? JSONEncoder().encode(payload) else { return errSecParam }
        clear()
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: "session",
            kSecValueData as String: data,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
        ]
        return SecItemAdd(query as CFDictionary, nil)
    }

    func clear() {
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
    }
}
