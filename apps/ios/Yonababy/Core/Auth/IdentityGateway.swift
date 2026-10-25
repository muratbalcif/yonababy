import AuthenticationServices
import CryptoKit
import Foundation

enum GoogleAttempt: Equatable {
    case cancelled
    case token(String, String?)
    case failed(String)
}

enum AppleAttempt: Equatable {
    case ready(String, String?)
    case failed(String)
}

let appleUnconfigured = L10n.identitygatewayAppleIleGirisYapilandirilmadiSahteGirisYapilmaz
let appleNeedsName = L10n.identitygatewayHesabiniTamamlamakIcinAdiniYaz

let googleUnconfigured = L10n.identitygatewayGoogleGirisiYapilandirilmadiSahteGirisYapilmaz
let googleNotLinked = L10n.identitygatewayGoogleIleGirisBuDerlemedeBagliDegil

enum GoogleReadiness {
    static func reversedClientID(_ clientID: String) -> String {
        let prefix = clientID.split(separator: ".").first.map(String.init) ?? ""
        return "com.googleusercontent.apps.\(prefix)"
    }

    static func failure(clientID: String?, urlSchemes: [String]) -> String {
        let id = clientID?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard !id.isEmpty, urlSchemes.contains(reversedClientID(id)) else {
            return googleUnconfigured
        }
        return googleNotLinked
    }
}

protocol IdentityGateway: Sendable {
    func google() async -> GoogleAttempt
    func apple(identityToken: String, rawNonce: String, displayName: String?) async -> AppleAttempt
}

struct UnavailableIdentity: IdentityGateway {
    var clientID: String?
    var urlSchemes: [String]

    init(clientID: String? = nil, urlSchemes: [String] = []) {
        self.clientID = clientID
        self.urlSchemes = urlSchemes
    }

    func google() async -> GoogleAttempt {
        .failed(GoogleReadiness.failure(clientID: clientID, urlSchemes: urlSchemes))
    }

    func apple(identityToken: String, rawNonce: String, displayName: String?) async -> AppleAttempt {
        .failed(appleUnconfigured)
    }
}

enum AppleSignInNonce {
    static func make() -> String {
        var bytes = [UInt8](repeating: 0, count: 32)
        let status = SecRandomCopyBytes(kSecRandomDefault, bytes.count, &bytes)
        guard status == errSecSuccess else { return UUID().uuidString.replacingOccurrences(of: "-", with: "") }
        return Data(bytes).base64EncodedString()
            .replacingOccurrences(of: "+", with: "-")
            .replacingOccurrences(of: "/", with: "_")
            .replacingOccurrences(of: "=", with: "")
    }

    static func sha256(_ raw: String) -> String {
        SHA256.hash(data: Data(raw.utf8)).map { String(format: "%02x", $0) }.joined()
    }
}

enum AppleAuthorization {
    static func isCancel(_ error: Error) -> Bool {
        (error as? ASAuthorizationError)?.code == .canceled
    }
}

enum AppleGivenName {
    private static let prefix = "apple.displayName."

    static func formatted(_ components: PersonNameComponents?) -> String? {
        guard let components else { return nil }
        let name = PersonNameComponentsFormatter.localizedString(from: components, style: .default)
            .trimmingCharacters(in: .whitespacesAndNewlines)
        return name.nilIfEmpty
    }

    static func remember(_ name: String?, user: String) {
        guard let name = name?.nilIfEmpty, !user.isEmpty else { return }
        UserDefaults.standard.set(name, forKey: prefix + user)
    }

    static func remembered(user: String) -> String? {
        UserDefaults.standard.string(forKey: prefix + user)?.nilIfEmpty
    }

    static func resolve(_ components: PersonNameComponents?, user: String, typed: String) -> String? {
        if let given = formatted(components) {
            remember(given, user: user)
            return given
        }
        if let stored = remembered(user: user) { return stored }
        return typed.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty
    }
}

enum GoogleServiceInfo {
    static func clientID(bundle: Bundle = .main) -> String? {
        guard let url = bundle.url(forResource: "GoogleService-Info", withExtension: "plist"),
              let data = try? Data(contentsOf: url),
              let plist = try? PropertyListSerialization.propertyList(from: data, format: nil) as? [String: Any] else {
            return nil
        }
        return plist["CLIENT_ID"] as? String
    }

    static func urlSchemes(bundle: Bundle = .main) -> [String] {
        let types = bundle.object(forInfoDictionaryKey: "CFBundleURLTypes") as? [[String: Any]] ?? []
        return types.flatMap { $0["CFBundleURLSchemes"] as? [String] ?? [] }
    }
}
