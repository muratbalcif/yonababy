import Foundation

enum GoogleAttempt: Equatable {
    case cancelled
    case token(String)
    case failed(String)
}

let googleUnconfigured = "Google girişi yapılandırılmadı. Sahte giriş yapılmaz."
let googleNotLinked = "Google ile giriş bu derlemede bağlı değil."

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
