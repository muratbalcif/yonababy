import Foundation
import Observation
import WatchConnectivity
import WatchKit
import WidgetKit

@MainActor
@Observable
final class WatchModel: NSObject, WCSessionDelegate {
    var face: WatchFace?
    var clock: DhikrClock?
    var syncFailed = false
    var phoneReachable = false

    override init() {
        super.init()
        face = WatchCache.read()
        syncFailed = WatchCache.readFailed()
        clock = visible(WatchCache.readDhikr(), face?.userId)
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
        if next.face == nil, !next.failed {
            clock = nil
            WatchCache.writeDhikr(nil)
        } else {
            clock = visible(clock, next.face?.userId)
        }
        WatchCache.write(next.face, failed: next.failed)
        WidgetCenter.shared.reloadAllTimelines()
    }

    func applyDhikr(_ raw: [String: Any]) {
        if (raw["dhikrClear"] as? Bool) == true || (raw["dhikrClear"] as? NSNumber)?.boolValue == true {
            clock = nil
            WatchCache.writeDhikr(nil)
            return
        }
        guard let body = raw["dhikr"] as? [String: Any], let remote = DhikrClock.parse(body) else { return }
        guard let next = DhikrClockRules.accept(local: clock, remote: remote) else { return }
        clock = visible(next, face?.userId)
        if let clock { WatchCache.writeDhikr(clock) }
    }

    func tick() {
        let current = ensured()
        let next = DhikrClockRules.tick(current, device: DhikrClockRules.watch, now: millis())
        guard next != current else { return }
        store(next)
        if next.haptic, next.completed, !current.completed {
            WKInterfaceDevice.current().play(.success)
        }
    }

    func retarget(_ target: Int) {
        let current = ensured()
        let next = DhikrClockRules.retarget(current, target: target, now: millis())
        guard next != current else { return }
        store(next)
    }

    func choose(_ name: String) {
        let current = ensured()
        let next = DhikrClockRules.choose(current, name: name, now: millis())
        guard next != current else { return }
        store(next)
    }

    func reset() {
        store(DhikrClockRules.reset(ensured(), now: millis()))
    }

    private func ensured() -> DhikrClock {
        if let clock { return clock }
        let next = DhikrClockRules.fresh(userId: face?.userId ?? "", now: millis())
        clock = next
        if !next.userId.isEmpty { WatchCache.writeDhikr(next) }
        return next
    }

    private func store(_ next: DhikrClock) {
        clock = next
        if !next.userId.isEmpty {
            WatchCache.writeDhikr(next)
            guard WCSession.isSupported() else { return }
            let session = WCSession.default
            guard session.activationState == .activated else { return }
            session.transferUserInfo(["dhikr": next.plist()])
        }
    }

    private func visible(_ clock: DhikrClock?, _ userId: String?) -> DhikrClock? {
        guard let clock else { return nil }
        guard let userId, !userId.isEmpty else { return clock }
        guard clock.userId == userId else {
            WatchCache.writeDhikr(nil)
            return nil
        }
        return clock
    }

    private func millis() -> Int64 { Int64(Date().timeIntervalSince1970 * 1000) }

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

    nonisolated func session(_ session: WCSession, didReceiveUserInfo userInfo: [String: Any] = [:]) {
        Task { @MainActor in
            applyDhikr(userInfo)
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
