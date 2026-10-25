import FirebaseCrashlytics
import Foundation
import Network

final class FirebaseCrashReporter: CrashReporting {
    private let crash = Crashlytics.crashlytics()

    func log(message: String) {
        guard let line = CrashContext.logLine(message) else { return }
        crash.log(line)
    }

    func recordException(name: String) {
        let error = NSError(domain: "yonababy", code: 1, userInfo: [NSLocalizedDescriptionKey: name])
        crash.record(error: error)
    }

    func setCustomKey(key: String, value: String) {
        guard CrashContext.keys.contains(key) else { return }
        let clean = String(value.trimmingCharacters(in: .whitespacesAndNewlines).prefix(40))
        guard !clean.unicodeScalars.contains(where: CharacterSet.controlCharacters.contains) else { return }
        crash.setCustomValue(clean, forKey: key)
    }

    func setUserId(id: String) {
        guard CrashContext.acceptableUserId(id) else { return }
        crash.setUserID(id)
    }

    func clearUserId() {
        crash.setUserID(nil)
    }
}

enum CrashInstallation {
    private static let network = NWPathMonitor()
    private static let flag = "yonababy.crashlytics.debugSend"

    static func start() {
        let reporter = FirebaseCrashReporter()
        CrashSignals.reporter = reporter
        let crash = Crashlytics.crashlytics()
        #if DEBUG
        let armed = UserDefaults.standard.bool(forKey: flag)
        crash.setCrashlyticsCollectionEnabled(armed)
        if armed { UserDefaults.standard.set(false, forKey: flag) }
        let environment = "debug"
        #else
        crash.setCrashlyticsCollectionEnabled(true)
        let environment = "release"
        #endif
        let version = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? ""
        let build = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? ""
        reporter.setCustomKey(key: "app_version", value: version)
        reporter.setCustomKey(key: "build_number", value: build)
        reporter.setCustomKey(key: "platform", value: "ios")
        reporter.setCustomKey(key: "environment", value: environment)
        reporter.setCustomKey(key: "network_status", value: "unknown")
        network.pathUpdateHandler = { path in
            reporter.setCustomKey(key: "network_status", value: path.status == .satisfied ? "online" : "offline")
        }
        network.start(queue: DispatchQueue(label: "yonababy.crash.network"))
    }
}

enum CrashlyticsDebug {
    static func sendNonFatal() {
        #if DEBUG
        arm(nextLaunch: false)
        CrashSignals.reporter.log(message: "crashlytics_test")
        CrashSignals.reporter.recordException(name: "crashlytics_test")
        #endif
    }

    static func crash() {
        #if DEBUG
        arm(nextLaunch: true)
        fatalError("yonababy_crashlytics_test_crash")
        #endif
    }

    private static func arm(nextLaunch: Bool) {
        #if DEBUG
        if nextLaunch { UserDefaults.standard.set(true, forKey: "yonababy.crashlytics.debugSend") }
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(true)
        #endif
    }
}
