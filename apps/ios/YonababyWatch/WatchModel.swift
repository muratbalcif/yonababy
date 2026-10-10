import Foundation
import Observation
import WatchConnectivity

@MainActor
@Observable
final class WatchModel: NSObject, WCSessionDelegate {
    var face: WatchFace?
    var syncFailed = false
    var phoneReachable = false

    private let defaults: UserDefaults
    private let storageKey = "yonababy.watch.face"

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        super.init()
        if let data = defaults.data(forKey: storageKey),
           let saved = try? JSONDecoder().decode(WatchFace.self, from: data) {
            face = saved
        }
    }

    func activate() {
        guard WCSession.isSupported() else { return }
        let session = WCSession.default
        session.delegate = self
        session.activate()
    }

    func openOnPhone() {
        guard WCSession.isSupported() else { return }
        let session = WCSession.default
        guard session.activationState == .activated else { return }
        let body = ["open": "nur://home"]
        if session.isReachable {
            session.sendMessage(body, replyHandler: nil, errorHandler: nil)
        } else {
            session.transferUserInfo(body)
        }
    }

    func apply(_ raw: [String: Any]) {
        let next = WatchFaceRules.receive(current: face, envelope: .parse(raw))
        face = next.face
        syncFailed = next.failed
        if let face, let data = try? JSONEncoder().encode(face) {
            defaults.set(data, forKey: storageKey)
        } else if next.face == nil {
            defaults.removeObject(forKey: storageKey)
        }
    }

    nonisolated func session(
        _ session: WCSession,
        activationDidCompleteWith activationState: WCSessionActivationState,
        error: Error?
    ) {
        let context = session.receivedApplicationContext
        let reachable = session.isReachable
        Task { @MainActor in
            phoneReachable = reachable
            if !context.isEmpty {
                apply(context)
            }
        }
    }

    nonisolated func session(_ session: WCSession, didReceiveApplicationContext applicationContext: [String: Any]) {
        Task { @MainActor in
            apply(applicationContext)
        }
    }

    nonisolated func sessionReachabilityDidChange(_ session: WCSession) {
        let reachable = session.isReachable
        Task { @MainActor in
            phoneReachable = reachable
        }
    }
}
