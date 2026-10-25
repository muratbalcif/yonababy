import Foundation
import WatchConnectivity

protocol WatchPublishing: AnyObject {
    var onOpen: ((URL) -> Void)? { get set }
    func activate()
    func publish(userId: String, status: String, board: HomeBoard)
    func publishSpirit(userId: String, draft: WatchSpiritDraft)
    func sendDhikr(_ clock: DhikrClock)
    var onDhikr: ((DhikrClock) -> Void)? { get set }
    func fail(userId: String)
    func clear()
}

struct WatchSpiritDraft: Equatable {
    var day: String
    var intention = ""
    var prayer = ""
    var verse = ""
    var thought = ""
    var step = ""
    var intentionId = ""
    var prayerId = ""
    var verseId = ""
    var thoughtId = ""
    var stepId = ""
}

enum WatchSnapshot {
    static func make(userId: String, status: String, board: HomeBoard, now: Date = Date()) -> WatchFace {
        let stamp = WatchFaceRules.syncedLabel(now: now)
        let development = WatchFaceRules.clip(board.development, limit: WatchFaceRules.developmentLimit)
        let summary = WatchFaceRules.clip(board.dailySummary, limit: WatchFaceRules.dailyLimit)
        let developmentMissing = development.isEmpty || board.developmentFailed
        let dailyMissing = board.dailyFailed || board.dailyTitle.isEmpty || board.dailyTitle == HomeCopy.missingDaily
        let page = board.spiritEnabled ? board.journey : nil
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
            pregnancyStatus: board.status,
            intention: watchSpiritCard(page?.intention),
            prayer: watchSpiritCard(page?.prayer),
            verse: watchSpiritCard(page?.reading),
            thought: watchSpiritCard(page?.reflection),
            spiritDay: page?.date ?? "",
            step: watchSpiritCard(page?.babyPrompt).nilIfEmpty,
            intentionId: page?.intention?.id.nilIfEmpty,
            prayerId: page?.prayer?.id.nilIfEmpty,
            verseId: page?.reading?.id.nilIfEmpty,
            thoughtId: page?.reflection?.id.nilIfEmpty,
            stepId: page?.babyPrompt?.id.nilIfEmpty,
            length: board.weekPage?.size.map { watchMeasure($0.length.value, $0.length.unit) },
            weight: board.weekPage?.size?.weight.map { watchMeasure($0.value, $0.unit) }
        )
    }
}

func watchSpiritCard(_ card: SpiritCard?) -> String {
    guard let card else { return "" }
    let verse = SpiritReadingText.plain(card.quranVerse?.translationText).nilIfEmpty
    let body: String
    if card.type == "ayet", let verse {
        body = verse
    } else {
        body = SpiritReadingText.plain(card.summary).nilIfEmpty ?? SpiritReadingText.plain(card.body).nilIfEmpty ?? ""
    }
    let title = SpiritReadingText.plain(card.title)
    let text = title.isEmpty ? body : L10n.homeviewFormattedValue(String(describing: title), String(describing: body))
    return WatchFaceRules.clip(text, limit: 220)
}

private func watchMeasure(_ value: Double, _ unit: String) -> String {
    let scaled = Int((value * 10).rounded())
    let shown = scaled % 10 == 0 ? String(scaled / 10) : "\(scaled / 10),\(abs(scaled % 10))"
    return L10n.homeviewFormattedValue8d677d(String(describing: shown), String(describing: unit))
}

final class IdleWatch: WatchPublishing {
    var onOpen: ((URL) -> Void)?
    var onDhikr: ((DhikrClock) -> Void)?
    func activate() {}
    func publish(userId: String, status: String, board: HomeBoard) {}
    func publishSpirit(userId: String, draft: WatchSpiritDraft) {}
    func sendDhikr(_ clock: DhikrClock) {}
    func fail(userId: String) {}
    func clear() {}
}

final class WatchPhoneRelay: NSObject, WatchPublishing, WCSessionDelegate {
    var onOpen: ((URL) -> Void)?
    var onDhikr: ((DhikrClock) -> Void)?
    private var pending: [String: Any]?
    private var lastFace: WatchFace?
    private var pendingSpirit: (userId: String, draft: WatchSpiritDraft)?

    func activate() {
        guard WCSession.isSupported() else { return }
        let session = WCSession.default
        session.delegate = self
        session.activate()
    }

    func publish(userId: String, status: String, board: HomeBoard) {
        var face = WatchSnapshot.make(userId: userId, status: status, board: board)
        if face.length == nil, let lastFace, lastFace.userId == userId, lastFace.week == face.week, lastFace.day == face.day {
            face.length = lastFace.length
            face.weight = lastFace.weight
        }
        if face.spiritDay.isEmpty, board.spiritEnabled, let lastFace, lastFace.userId == userId {
            face.intention = lastFace.intention
            face.prayer = lastFace.prayer
            face.verse = lastFace.verse
            face.thought = lastFace.thought
            face.spiritDay = lastFace.spiritDay
            face.step = lastFace.step
            face.intentionId = lastFace.intentionId
            face.prayerId = lastFace.prayerId
            face.verseId = lastFace.verseId
            face.thoughtId = lastFace.thoughtId
            face.stepId = lastFace.stepId
        } else if face.spiritDay.isEmpty, board.spiritEnabled, let pendingSpirit, pendingSpirit.userId == userId {
            apply(pendingSpirit.draft, to: &face)
            self.pendingSpirit = nil
        }
        if let lastFace, WatchFaceRules.sameStory(lastFace, face) { return }
        lastFace = face
        send(WatchEnvelope(userId: userId, face: face).plist())
    }

    func publishSpirit(userId: String, draft: WatchSpiritDraft) {
        guard !userId.isEmpty, !draft.day.isEmpty else { return }
        guard var face = lastFace, face.userId == userId else {
            pendingSpirit = (userId, draft)
            return
        }
        apply(draft, to: &face)
        let stamp = WatchFaceRules.syncedLabel()
        face.syncedAt = stamp.iso
        face.syncedLabel = stamp.label
        if let lastFace, WatchFaceRules.sameStory(lastFace, face) { return }
        lastFace = face
        send(WatchEnvelope(userId: userId, face: face).plist())
    }

    private func apply(_ draft: WatchSpiritDraft, to face: inout WatchFace) {
        face.intention = draft.intention
        face.prayer = draft.prayer
        face.verse = draft.verse
        face.thought = draft.thought
        face.spiritDay = draft.day
        face.step = draft.step.nilIfEmpty
        face.intentionId = draft.intentionId.nilIfEmpty
        face.prayerId = draft.prayerId.nilIfEmpty
        face.verseId = draft.verseId.nilIfEmpty
        face.thoughtId = draft.thoughtId.nilIfEmpty
        face.stepId = draft.stepId.nilIfEmpty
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
            do {
                try session.updateApplicationContext(payload)
            } catch let error as NSError where error.domain == WCErrorDomain && CrashContext.watchExpected(error.code) {
            } catch {
                CrashSignals.sync("watch")
            }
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
