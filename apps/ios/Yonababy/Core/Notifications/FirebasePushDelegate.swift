import FirebaseCore
import FirebaseMessaging
import UIKit
import UserNotifications

extension Notification.Name {
    static let yonababyPushTokenChanged = Notification.Name("yonababy.pushTokenChanged")
}

@MainActor
final class APNsRegistrationWaiter {
    static let shared = APNsRegistrationWaiter()
    private var waiters: [UUID: CheckedContinuation<Bool, Never>] = [:]

    func register() async -> Bool {
        if Messaging.messaging().apnsToken != nil { return true }
        let id = UUID()
        return await withCheckedContinuation { continuation in
            waiters[id] = continuation
            UIApplication.shared.registerForRemoteNotifications()
            Task { @MainActor in
                try? await Task.sleep(for: .seconds(10))
                waiters.removeValue(forKey: id)?.resume(returning: false)
            }
        }
    }

    func complete(_ success: Bool) {
        let pending = waiters.values
        waiters = [:]
        pending.forEach { $0.resume(returning: success) }
    }
}

@MainActor
final class PushEventRelay {
    static let shared = PushEventRelay()
    private var pending: [(RemoteNotice, Bool)] = []
    private var receiver: ((RemoteNotice, Bool) -> Void)?

    func bind(_ receiver: @escaping (RemoteNotice, Bool) -> Void) {
        self.receiver = receiver
        let queued = pending
        pending = []
        queued.forEach { receiver($0.0, $0.1) }
    }

    func deliver(_ notice: RemoteNotice, foreground: Bool) {
        if let receiver { receiver(notice, foreground) }
        else { pending.append((notice, foreground)) }
    }
}

final class FirebasePushDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate, MessagingDelegate {
    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        if FirebaseApp.app() == nil { FirebaseApp.configure() }
        CrashInstallation.start()
        UNUserNotificationCenter.current().delegate = self
        Messaging.messaging().delegate = self
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
        Task { @MainActor in APNsRegistrationWaiter.shared.complete(true) }
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        Task { @MainActor in APNsRegistrationWaiter.shared.complete(false) }
    }

    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard let fcmToken, isFcmRegistrationToken(fcmToken) else { return }
        Task { @MainActor in
            NotificationCenter.default.post(name: .yonababyPushTokenChanged, object: nil)
        }
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification, withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        forward(notification.request.content, foreground: true)
        completionHandler([])
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse, withCompletionHandler completionHandler: @escaping () -> Void) {
        if response.actionIdentifier != UNNotificationDismissActionIdentifier {
            forward(response.notification.request.content, foreground: false)
        }
        completionHandler()
    }

    private func forward(_ content: UNNotificationContent, foreground: Bool) {
        var payload = content.userInfo.reduce(into: [String: String]()) { result, pair in
            if let key = pair.key as? String, let value = pair.value as? String { result[key] = value }
        }
        if payload["title"] == nil { payload["title"] = content.title }
        if payload["body"] == nil { payload["body"] = content.body }
        guard let notice = remoteNotice(payload: payload) else { return }
        Task { @MainActor in PushEventRelay.shared.deliver(notice, foreground: foreground) }
    }
}
