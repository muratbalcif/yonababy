import Foundation
import WatchConnectivity

protocol WatchPublishing: AnyObject {
    var onOpen: ((URL) -> Void)? { get set }
    func activate()
    func publish(userId: String, status: String, board: HomeBoard)
    func publishSpirit(userId: String, day: String, intention: String, prayer: String, verse: String, thought: String)
    func sendDhikr(_ clock: DhikrClock)
    var onDhikr: ((DhikrClock) -> Void)? { get set }
    func fail(userId: String)
    func clear()
}

enum WatchSnapshot {
    static func make(userId: String, status: String, board: HomeBoard, now: Date = Date()) -> WatchFace {
        let stamp = WatchFaceRules.syncedLabel(now: now)
        let development = WatchFaceRules.clip(board.development, limit: WatchFaceRules.developmentLimit)
        let summary = WatchFaceRules.clip(board.dailySummary, limit: WatchFaceRules.dailyLimit)
        let developmentMissing = development.isEmpty || board.developmentFailed
        let dailyMissing = board.dailyFailed || board.dailyTitle.isEmpty || board.dailyTitle == HomeCopy.missingDaily
        return WatchFace(
            userId: userId,
            accountStatus: status,
            week: board.week,
            day: board.day,
            weekLine: HomeCopy.weekLine(week: board.week, day: board.day),
            dueLine: HomeCopy.dueLine(board.dueDate),
            daysRemaining: board.daysRemaining,
            development: developmentMissing ? "" : development,
            developmentMissing: developmentMissing,
            dailyTitle: dailyMissing ? "" : WatchFaceRules.clip(board.dailyTitle, limit: 80),
            dailySummary: dailyMissing ? "" : summary,
            dailyMissing: dailyMissing,
            syncedAt: stamp.iso,
            syncedLabel: stamp.label,
            pregnancyStatus: board.status
        )
    }
}

final class IdleWatch: WatchPublishing {
    var onOpen: ((URL) -> Void)?
    var onDhikr: ((DhikrClock) -> Void)?
    func activate() {}
    func publish(userId: String, status: String, board: HomeBoard) {}
    func publishSpirit(userId: String, day: String, intention: String, prayer: String, verse: String, thought: String) {}
    func sendDhikr(_ clock: DhikrClock) {}
    func fail(userId: String) {}
    func clear() {}
}

final class WatchPhoneRelay: NSObject, WatchPublishing, WCSessionDelegate {
    var onOpen: ((URL) -> Void)?
    var onDhikr: ((DhikrClock) -> Void)?
    private var pending: [String: Any]?
    private var lastFace: WatchFace?
    private var pendingSpirit: (userId: String, day: String, intention: String, prayer: String, verse: String, thought: String)?

    func activate() {
        guard WCSession.isSupported() else { return }
        let session = WCSession.default
        session.delegate = self
        session.activate()
    }

    func publish(userId: String, status: String, board: HomeBoard) {
        var face = WatchSnapshot.make(userId: userId, status: status, board: board)
        if let lastFace, lastFace.userId == userId {
            face.intention = lastFace.intention
            face.prayer = lastFace.prayer
            face.verse = lastFace.verse
            face.thought = lastFace.thought
            face.spiritDay = lastFace.spiritDay
        } else if let pendingSpirit, pendingSpirit.userId == userId {
            face.intention = pendingSpirit.intention
            face.prayer = pendingSpirit.prayer
            face.verse = pendingSpirit.verse
            face.thought = pendingSpirit.thought
            face.spiritDay = pendingSpirit.day
            self.pendingSpirit = nil
        }
        if let lastFace, WatchFaceRules.sameStory(lastFace, face) { return }
        lastFace = face
        send(WatchEnvelope(userId: userId, face: face).plist())
    }

    func publishSpirit(userId: String, day: String, intention: String, prayer: String, verse: String, thought: String) {
        guard !userId.isEmpty, !day.isEmpty else { return }
        guard var face = lastFace, face.userId == userId else {
            pendingSpirit = (userId, day, intention, prayer, verse, thought)
            return
        }
        face.intention = intention
        face.prayer = prayer
        face.verse = verse
        face.thought = thought
        face.spiritDay = day
        let stamp = WatchFaceRules.syncedLabel()
        face.syncedAt = stamp.iso
        face.syncedLabel = stamp.label
        if let lastFace, WatchFaceRules.sameStory(lastFace, face) { return }
        lastFace = face
        send(WatchEnvelope(userId: userId, face: face).plist())
    }

    func sendDhikr(_ clock: DhikrClock) {
        guard !clock.userId.isEmpty else { return }
        transfer(["dhikr": clock.plist()])
    }

    func fail(userId: String) {
        send(WatchEnvelope(failed: true, userId: userId).plist())
    }

    func clear() {
        lastFace = nil
        pendingSpirit = nil
        send(WatchEnvelope(clear: true).plist())
        transfer(["dhikrClear": true])
    }

    func session(
        _ session: WCSession,
        activationDidCompleteWith activationState: WCSessionActivationState,
        error: Error?
    ) {
        guard activationState == .activated, let pending else { return }
        try? session.updateApplicationContext(pending)
    }

    func sessionDidBecomeInactive(_ session: WCSession) {}

    func sessionDidDeactivate(_ session: WCSession) {
        session.activate()
    }

    func session(_ session: WCSession, didReceiveMessage message: [String: Any]) {
        open(message)
    }

    func session(_ session: WCSession, didReceiveUserInfo userInfo: [String: Any] = [:]) {
        if let raw = userInfo["dhikr"] as? [String: Any], let clock = DhikrClock.parse(raw) {
            let handler = onDhikr
            Task { @MainActor in handler?(clock) }
            return
        }
        open(userInfo)
    }

    private func transfer(_ payload: [String: Any]) {
        guard WCSession.isSupported() else { return }
        let session = WCSession.default
        if session.activationState == .activated {
            session.transferUserInfo(payload)
        }
    }

    private func send(_ payload: [String: Any]) {
        pending = payload
        guard WCSession.isSupported() else { return }
        let session = WCSession.default
        if session.activationState == .activated {
            try? session.updateApplicationContext(payload)
        } else if session.delegate == nil {
            activate()
        }
    }

    private func open(_ message: [String: Any]) {
        guard let link = message["open"] as? String, link.hasPrefix("nur://"), let url = URL(string: link) else { return }
        let handler = onOpen
        Task { @MainActor in handler?(url) }
    }
}
