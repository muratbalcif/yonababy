import Foundation
import WatchConnectivity

protocol WatchPublishing: AnyObject {
    var onOpen: ((URL) -> Void)? { get set }
    func activate()
    func publish(userId: String, status: String, board: HomeBoard)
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
    func activate() {}
    func publish(userId: String, status: String, board: HomeBoard) {}
    func fail(userId: String) {}
    func clear() {}
}

final class WatchPhoneRelay: NSObject, WatchPublishing, WCSessionDelegate {
    var onOpen: ((URL) -> Void)?
    private var pending: [String: Any]?
    private var lastFace: WatchFace?

    func activate() {
        guard WCSession.isSupported() else { return }
        let session = WCSession.default
        session.delegate = self
        session.activate()
    }

    func publish(userId: String, status: String, board: HomeBoard) {
        let face = WatchSnapshot.make(userId: userId, status: status, board: board)
        if let lastFace, WatchFaceRules.sameStory(lastFace, face) { return }
        lastFace = face
        send(WatchEnvelope(userId: userId, face: face).plist())
    }

    func fail(userId: String) {
        send(WatchEnvelope(failed: true, userId: userId).plist())
    }

    func clear() {
        lastFace = nil
        send(WatchEnvelope(clear: true).plist())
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
        open(userInfo)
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
