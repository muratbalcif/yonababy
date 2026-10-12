import Foundation
import Observation
import WatchConnectivity
import WidgetKit

@MainActor
@Observable
final class WatchModel: NSObject, WCSessionDelegate {
    var face: WatchFace?
    var syncFailed = false
    var phoneReachable = false

    override init() {
        super.init()
        face = WatchCache.read()
        syncFailed = WatchCache.readFailed()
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
        if face == next.face, syncFailed == next.failed { return }
        face = next.face
        syncFailed = next.failed
        WatchCache.write(next.face, failed: next.failed)
        WidgetCenter.shared.reloadAllTimelines()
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
