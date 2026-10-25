import Foundation
import os

enum APITrace {
    static func event(_ message: String) {
        #if DEBUG
        Logger(subsystem: "com.yonababy.app", category: "api").debug("\(message, privacy: .public)")
        #endif
    }

    static func field(_ error: Error) -> String {
        guard let decoding = error as? DecodingError else { return "decode" }
        switch decoding {
        case .keyNotFound(let key, let context):
            return "\(joined(context.codingPath)).\(key.stringValue) missing"
        case .typeMismatch(_, let context), .valueNotFound(_, let context), .dataCorrupted(let context):
            let path = joined(context.codingPath)
            return path.isEmpty ? "decode" : path
        @unknown default:
            return "decode"
        }
    }

    private static func joined(_ path: [CodingKey]) -> String {
        path.map(\.stringValue).joined(separator: ".")
    }
}

protocol HTTPTransport: Sendable {
    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse)
}

struct URLSessionTransport: HTTPTransport {
    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let (data, response) = try await URLSession.shared.data(for: request)
        guard let http = response as? HTTPURLResponse else {
            throw APIFailure(status: nil, message: L10n.apiclientSunucuYanitiOkunamadi)
        }
        return (data, http)
    }
}

actor RefreshGate {
    private let currentTokens: @Sendable () -> StoredTokens?
    private let renew: @Sendable (String?) async throws -> String?
    private var pending: [String: Task<String?, Error>] = [:]

    init(currentTokens: @escaping @Sendable () -> StoredTokens? = { nil },
         renew: @escaping @Sendable (String?) async throws -> String? = { _ in nil }) {
        self.currentTokens = currentTokens
        self.renew = renew
    }

    func token(after stale: String?, sessionID: String?) async throws -> String? {
        let current = currentTokens()
        guard current?.sessionID == sessionID else { throw CancellationError() }
        if let latest = current?.accessToken, !latest.isEmpty, latest != stale { return latest }
        let key = sessionID ?? "anonymous"
        if let work = pending[key] {
            let result = await work.result
            guard currentTokens()?.sessionID == sessionID else { throw CancellationError() }
            return try result.get()
        }
        let work = Task { try await renew(sessionID) }
        pending[key] = work
        defer { pending[key] = nil }
        let result = await work.result
        guard currentTokens()?.sessionID == sessionID else { throw CancellationError() }
        return try result.get()
    }
}

struct APIClient: Sendable {
    var baseURL: URL
    var transport: any HTTPTransport
    var accessToken: @Sendable () -> String?
    var refreshGate = RefreshGate()
    var sessionTokens: (@Sendable () -> StoredTokens?)? = nil

    func bytes(_ path: String) async throws -> Data {
        let (data, http) = try await perform(path, method: "GET", body: Optional<String>.none)
        guard (200..<300).contains(http.statusCode) else {
            CrashSignals.http(status: http.statusCode, path: path)
            throw APIFailure(status: http.statusCode, message: APIFailure.readMessage(data), code: APIFailure.readCode(data))
        }
        return data
    }

    func get<T: Decodable>(_ path: String) async throws -> T {
        let (data, http) = try await perform(path, method: "GET", body: Optional<String>.none)
        return try decode(T.self, data: data, status: http.statusCode, path: path)
    }

    func getIfPresent<T: Decodable>(_ path: String) async throws -> T? {
        let (data, http) = try await perform(path, method: "GET", body: Optional<String>.none)
        if http.statusCode == 204 {
            return nil
        }
        return try decode(T.self, data: data, status: http.statusCode, path: path)
    }

    func post<T: Decodable>(_ path: String, body: some Encodable) async throws -> T {
        let (data, http) = try await perform(path, method: "POST", body: body)
        return try decode(T.self, data: data, status: http.statusCode, path: path)
    }

    func postBytes<T: Decodable>(_ path: String, body: Data, contentType: String) async throws -> T {
        let (data, http) = try await sendRaw(path, body: body, contentType: contentType)
        return try decode(T.self, data: data, status: http.statusCode, path: path)
    }

    func postEmpty(_ path: String, body: some Encodable) async throws {
        let (data, http) = try await perform(path, method: "POST", body: body)
        guard (200..<300).contains(http.statusCode) else {
            CrashSignals.http(status: http.statusCode, path: path)
            throw APIFailure(status: http.statusCode, message: APIFailure.readMessage(data), code: APIFailure.readCode(data))
        }
    }

    func patch<T: Decodable>(_ path: String, body: some Encodable) async throws -> T {
        let (data, http) = try await perform(path, method: "PATCH", body: body)
        return try decode(T.self, data: data, status: http.statusCode, path: path)
    }

    func put<T: Decodable>(_ path: String, body: some Encodable) async throws -> T {
        let (data, http) = try await perform(path, method: "PUT", body: body)
        return try decode(T.self, data: data, status: http.statusCode, path: path)
    }

    func delete<T: Decodable>(_ path: String, body: some Encodable) async throws -> T {
        let (data, http) = try await perform(path, method: "DELETE", body: body)
        return try decode(T.self, data: data, status: http.statusCode, path: path)
    }

    func delete(_ path: String) async throws {
        let (data, http) = try await perform(path, method: "DELETE", body: Optional<String>.none)
        guard (200..<300).contains(http.statusCode) else {
            CrashSignals.http(status: http.statusCode, path: path)
            throw APIFailure(status: http.statusCode, message: APIFailure.readMessage(data), code: APIFailure.readCode(data))
        }
    }

    private func decode<T: Decodable>(_ type: T.Type, data: Data, status: Int, path: String) throws -> T {
        guard (200..<300).contains(status) else {
            CrashSignals.http(status: status, path: path)
            throw APIFailure(status: status, message: APIFailure.readMessage(data), code: APIFailure.readCode(data))
        }
        do {
            let value = try JSONDecoder().decode(type, from: data)
            APITrace.event("decode ok \(path)")
            return value
        } catch {
            APITrace.event("decode fail \(path) field=\(APITrace.field(error))")
            CrashSignals.parse()
            throw APIFailure(status: status, message: L10n.apiclientYanitOkunamadi)
        }
    }

    private func perform<Body: Encodable>(_ path: String, method: String, body: Body?) async throws -> (Data, HTTPURLResponse) {
        guard let url = APIConfiguration.url(baseURL, path) else {
            CrashSignals.unexpected("bad_url")
            throw APIFailure(status: nil, message: L10n.apiclientAdresKurulamadi)
        }
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        let snapshot = sessionTokens?()
        if let token = sessionTokens == nil ? accessToken() : snapshot?.accessToken, !token.isEmpty {
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        if let body {
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = try JSONEncoder().encode(body)
        }
        return try await send(request, path: path, sessionID: snapshot?.sessionID)
    }

    private func send(_ original: URLRequest, path: String, sessionID: String?) async throws -> (Data, HTTPURLResponse) {
        var request = original
        let stale = request.value(forHTTPHeaderField: "Authorization").map { String($0.dropFirst(7)) }
        let first: (Data, HTTPURLResponse)
        do { first = try await transport.send(request) }
        catch { try checkSession(sessionID); throw error }
        try checkSession(sessionID)
        APITrace.event("\(request.httpMethod ?? "GET") \(path) status \(first.1.statusCode)")
        guard first.1.statusCode == 401, canRefresh(path) else {
            return first
        }
        let renewed: String?
        do {
            renewed = try await refreshGate.token(after: stale, sessionID: sessionID)
        } catch is CancellationError {
            throw CancellationError()
        } catch let failure as APIFailure where failure.status == 401 || failure.status == 403 {
            try checkSession(sessionID)
            throw failure
        } catch is URLError {
            try checkSession(sessionID)
            throw APIFailure(status: nil, message: L10n.appmodelBaglantiKurulamadiOturumDuruyor)
        } catch {
            try checkSession(sessionID)
            throw APIFailure(status: nil, message: L10n.apiclientOturumYenilenemediTekrarDeneyebilirsin)
        }
        guard let renewed, !renewed.isEmpty else {
            return first
        }
        request.setValue("Bearer \(renewed)", forHTTPHeaderField: "Authorization")
        try checkSession(sessionID)
        let result: (Data, HTTPURLResponse)
        do { result = try await transport.send(request) }
        catch { try checkSession(sessionID); throw error }
        try checkSession(sessionID)
        APITrace.event("\(request.httpMethod ?? "GET") \(path) status \(result.1.statusCode) refreshed")
        return result
    }

    private func sendRaw(_ path: String, body: Data, contentType: String) async throws -> (Data, HTTPURLResponse) {
        guard let url = APIConfiguration.url(baseURL, path) else {
            CrashSignals.unexpected("bad_url")
            throw APIFailure(status: nil, message: L10n.apiclientAdresKurulamadi)
        }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue(contentType, forHTTPHeaderField: "Content-Type")
        request.httpBody = body
        let snapshot = sessionTokens?()
        if let token = sessionTokens == nil ? accessToken() : snapshot?.accessToken, !token.isEmpty {
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        return try await send(request, path: path, sessionID: snapshot?.sessionID)
    }

    private func checkSession(_ sessionID: String?) throws {
        if let sessionTokens, sessionTokens()?.sessionID != sessionID { throw CancellationError() }
    }

    private func canRefresh(_ path: String) -> Bool {
        let blocked = [
            "/api/v1/auth/login",
            "/api/v1/auth/guest",
            "/api/v1/auth/register",
            "/api/v1/auth/refresh",
            "/api/v1/auth/google",
            "/api/v1/auth/firebase",
            "/api/v1/auth/password-reset",
        ]
        return !blocked.contains { path.contains($0) }
    }
}

enum APIConfiguration {
    static let fallback = URL(string: "https://api.yonababy.com")!

    static func baseURL(bundle: Bundle = .main) -> URL {
        let raw = bundle.object(forInfoDictionaryKey: "YONABABY_API_BASE_URL") as? String
        let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard let url = URL(string: trimmed), url.scheme == "https" else {
            return fallback
        }
        return url
    }

    static func url(_ base: URL, _ path: String) -> URL? {
        var root = base.absoluteString
        if root.hasSuffix("/") { root.removeLast() }
        let suffix = path.hasPrefix("/") ? path : "/" + path
        return URL(string: root + suffix)
    }
}

