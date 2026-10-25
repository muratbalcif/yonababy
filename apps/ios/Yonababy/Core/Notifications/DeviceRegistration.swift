import Foundation
import UserNotifications
import FirebaseCore
import FirebaseMessaging

protocol NoticePreferences: Sendable {
    func choice() -> String?
    func saveChoice(_ value: String)
    func installationId() -> String
    func serverDeviceId() -> String?
    func savedToken() -> String?
    func savedOwner() -> String?
    func saveServerDevice(id: String, token: String, userId: String)
    func clearServerDevice()
}

struct MemoryNoticePreferences: NoticePreferences {
    final class Box: @unchecked Sendable {
        var choice: String?
        var installation = "ios-install-1"
        var serverDeviceId: String?
        var token: String?
        var owner: String?
    }

    private let box = Box()

    func choice() -> String? { box.choice }
    func saveChoice(_ value: String) { box.choice = value }
    func installationId() -> String { box.installation }
    func serverDeviceId() -> String? { box.serverDeviceId }
    func savedToken() -> String? { box.token }
    func savedOwner() -> String? { box.owner }
    func saveServerDevice(id: String, token: String, userId: String) {
        box.serverDeviceId = id
        box.token = token
        box.owner = userId
    }
    func clearServerDevice() {
        box.serverDeviceId = nil
        box.owner = nil
    }
}

struct DefaultsNoticePreferences: NoticePreferences {
    private let defaults: UserDefaults

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    func choice() -> String? { defaults.string(forKey: "yonababy.noticeChoice") }
    func saveChoice(_ value: String) { defaults.set(value, forKey: "yonababy.noticeChoice") }
    func installationId() -> String {
        if let stored = defaults.string(forKey: "yonababy.installationId"), stored.count >= 8 {
            return stored
        }
        let created = UUID().uuidString
        defaults.set(created, forKey: "yonababy.installationId")
        return created
    }
    func serverDeviceId() -> String? { defaults.string(forKey: "yonababy.pushDeviceId") }
    func savedToken() -> String? { defaults.string(forKey: "yonababy.pushToken") }
    func savedOwner() -> String? { defaults.string(forKey: "yonababy.pushOwner") }
    func saveServerDevice(id: String, token: String, userId: String) {
        defaults.set(id, forKey: "yonababy.pushDeviceId")
        defaults.set(token, forKey: "yonababy.pushToken")
        defaults.set(userId, forKey: "yonababy.pushOwner")
    }
    func clearServerDevice() {
        defaults.removeObject(forKey: "yonababy.pushDeviceId")
        defaults.removeObject(forKey: "yonababy.pushOwner")
    }
}

enum PushAuthorization: Equatable {
    case notDetermined
    case denied
    case authorized
}

protocol PushClient: Sendable {
    func authorization() async -> PushAuthorization
    func requestAuthorization() async -> PushAuthorization
    func token() async -> String?
}

struct UnavailablePushClient: PushClient {
    func authorization() async -> PushAuthorization { .notDetermined }
    func requestAuthorization() async -> PushAuthorization { .notDetermined }
    func token() async -> String? { nil }
}

struct SystemPushClient: PushClient {
    func authorization() async -> PushAuthorization {
        let settings = await UNUserNotificationCenter.current().notificationSettings()
        return map(settings.authorizationStatus)
    }

    func requestAuthorization() async -> PushAuthorization {
        let granted = (try? await UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge])) ?? false
        return granted ? .authorized : .denied
    }

    func token() async -> String? {
        guard await authorization() == .authorized, FirebaseApp.app() != nil else { return nil }
        guard await APNsRegistrationWaiter.shared.register() else { return nil }
        Messaging.messaging().isAutoInitEnabled = true
        return try? await Messaging.messaging().token()
    }

    private func map(_ status: UNAuthorizationStatus) -> PushAuthorization {
        switch status {
        case .authorized, .provisional, .ephemeral: return .authorized
        case .denied: return .denied
        default: return .notDetermined
        }
    }
}

struct DeviceRecord: Decodable {
    var id: String
}

struct DeviceBody: Encodable {
    var deviceId: String
    var fcmToken: String
    var platform = "IOS"
}

struct DeviceRegistrationClient {
    var api: APIClient

    func register(installationId: String, token: String) async throws -> String {
        let body: DeviceRecord = try await api.post(Endpoint.devices, body: DeviceBody(deviceId: installationId, fcmToken: token))
        guard !body.id.isEmpty else {
            throw APIFailure(status: nil, message: L10n.appmodelCihazKaydiYapilamadi)
        }
        return body.id
    }

    func deactivate(_ id: String) async throws {
        try await api.delete(Endpoint.device(id))
    }
}

