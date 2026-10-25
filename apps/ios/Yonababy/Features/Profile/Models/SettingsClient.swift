import Foundation

struct NoticePreference: Decodable, Equatable {
    var enabled: Bool
    var time: String
    var pushEnabled: Bool
    var types: [String: Bool]

    init(enabled: Bool = true, time: String = "09:00", pushEnabled: Bool = true, types: [String: Bool] = [:]) {
        self.enabled = enabled
        self.time = time
        self.pushEnabled = pushEnabled
        self.types = types
    }

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        enabled = try box.decodeIfPresent(Bool.self, forKey: .enabled) ?? true
        let clock = try box.decodeIfPresent(String.self, forKey: .time)?.trimmingCharacters(in: .whitespacesAndNewlines)
        time = clock?.isEmpty == false ? clock! : "09:00"
        pushEnabled = try box.decodeIfPresent(Bool.self, forKey: .pushEnabled) ?? true
        types = try box.decodeIfPresent([String: Bool].self, forKey: .types) ?? [:]
    }

    private enum CodingKeys: String, CodingKey {
        case enabled, time, pushEnabled, types
    }
}

struct DailyCategoryMap: Decodable, Equatable {
    var categories: [String: Bool]

    init(categories: [String: Bool] = [:]) {
        self.categories = categories
    }
}

struct UnreadCountBody: Decodable {
    var count: Int?
}

struct DailyNoticeBody: Encodable {
    var enabled: Bool
    var time: String
}

struct DailyCategoryBody: Encodable {
    var categories: [String: Bool]
}

struct NoticeTypeBody: Encodable {
    var pushEnabled: Bool?
    var types: [String: Bool]?

    func encode(to encoder: Encoder) throws {
        var box = encoder.container(keyedBy: CodingKeys.self)
        try box.encodeIfPresent(pushEnabled, forKey: .pushEnabled)
        try box.encodeIfPresent(types, forKey: .types)
    }

    private enum CodingKeys: String, CodingKey {
        case pushEnabled, types
    }
}

struct PasswordChangeBody: Encodable {
    var currentPassword: String
    var password: String
}

struct SettingsClient {
    var api: APIClient

    func preferences() async throws -> NoticePreference {
        try await api.get(Endpoint.notificationPreferences)
    }

    func saveDaily(enabled: Bool, time: String) async throws -> NoticePreference {
        try await api.patch(Endpoint.notificationPreferences, body: DailyNoticeBody(enabled: enabled, time: time))
    }

    func saveType(_ type: String, enabled: Bool) async throws -> NoticePreference {
        let body = type == "push"
            ? NoticeTypeBody(pushEnabled: enabled, types: nil)
            : NoticeTypeBody(pushEnabled: nil, types: [type: enabled])
        return try await api.patch(Endpoint.notificationPreferences, body: body)
    }

    func categories() async throws -> DailyCategoryMap {
        try await api.get(Endpoint.dailyCategories)
    }

    func saveCategory(_ category: String, enabled: Bool) async throws -> DailyCategoryMap {
        try await api.patch(Endpoint.dailyCategories, body: DailyCategoryBody(categories: [category: enabled]))
    }

    func unreadCount() async throws -> Int {
        let body: UnreadCountBody = try await api.get(Endpoint.notificationUnread)
        return body.count ?? 0
    }
}
