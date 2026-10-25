import Foundation

struct WatchFace: Equatable, Codable {
    var userId: String
    var accountStatus: String
    var week: Int?
    var day: Int?
    var weekLine: String?
    var dueLine: String?
    var daysRemaining: Int?
    var development: String
    var developmentMissing: Bool
    var dailyTitle: String
    var dailySummary: String
    var dailyMissing: Bool
    var syncedAt: String
    var syncedLabel: String
    var pregnancyStatus: String? = nil
    var intention: String = ""
    var prayer: String = ""
    var verse: String = ""
    var thought: String = ""
    var spiritDay: String = ""
    var step: String? = nil
    var intentionId: String? = nil
    var prayerId: String? = nil
    var verseId: String? = nil
    var thoughtId: String? = nil
    var stepId: String? = nil
    var length: String? = nil
    var weight: String? = nil

    func plist() -> [String: Any] {
        var body: [String: Any] = [
            "userId": userId,
            "accountStatus": accountStatus,
            "development": development,
            "developmentMissing": developmentMissing,
            "dailyTitle": dailyTitle,
            "dailySummary": dailySummary,
            "dailyMissing": dailyMissing,
            "syncedAt": syncedAt,
            "syncedLabel": syncedLabel,
        ]
        if let week { body["week"] = week }
        if let day { body["day"] = day }
        if let weekLine { body["weekLine"] = weekLine }
        if let dueLine { body["dueLine"] = dueLine }
        if let daysRemaining { body["daysRemaining"] = daysRemaining }
        if let pregnancyStatus, !pregnancyStatus.isEmpty { body["pregnancyStatus"] = pregnancyStatus }
        if !intention.isEmpty { body["intention"] = intention }
        if !prayer.isEmpty { body["prayer"] = prayer }
        if !verse.isEmpty { body["verse"] = verse }
        if !thought.isEmpty { body["thought"] = thought }
        if !spiritDay.isEmpty { body["spiritDay"] = spiritDay }
        if let step, !step.isEmpty { body["step"] = step }
        if let intentionId, !intentionId.isEmpty { body["intentionId"] = intentionId }
        if let prayerId, !prayerId.isEmpty { body["prayerId"] = prayerId }
        if let verseId, !verseId.isEmpty { body["verseId"] = verseId }
        if let thoughtId, !thoughtId.isEmpty { body["thoughtId"] = thoughtId }
        if let stepId, !stepId.isEmpty { body["stepId"] = stepId }
        if let length, !length.isEmpty { body["length"] = length }
        if let weight, !weight.isEmpty { body["weight"] = weight }
        return body
    }

    static func parse(_ raw: [String: Any]) -> WatchFace? {
        guard let userId = raw["userId"] as? String, !userId.isEmpty else { return nil }
        return WatchFace(
            userId: userId,
            accountStatus: raw["accountStatus"] as? String ?? "",
            week: integer(raw["week"]),
            day: integer(raw["day"]),
            weekLine: raw["weekLine"] as? String,
            dueLine: raw["dueLine"] as? String,
            daysRemaining: integer(raw["daysRemaining"]),
            development: raw["development"] as? String ?? "",
            developmentMissing: boolean(raw["developmentMissing"]),
            dailyTitle: raw["dailyTitle"] as? String ?? "",
            dailySummary: raw["dailySummary"] as? String ?? "",
            dailyMissing: boolean(raw["dailyMissing"]),
            syncedAt: raw["syncedAt"] as? String ?? "",
            syncedLabel: raw["syncedLabel"] as? String ?? "",
            pregnancyStatus: raw["pregnancyStatus"] as? String,
            intention: raw["intention"] as? String ?? "",
            prayer: raw["prayer"] as? String ?? "",
            verse: raw["verse"] as? String ?? "",
            thought: raw["thought"] as? String ?? "",
            spiritDay: raw["spiritDay"] as? String ?? "",
            step: text(raw["step"]),
            intentionId: text(raw["intentionId"]),
            prayerId: text(raw["prayerId"]),
            verseId: text(raw["verseId"]),
            thoughtId: text(raw["thoughtId"]),
            stepId: text(raw["stepId"]),
            length: text(raw["length"]),
            weight: text(raw["weight"])
        )
    }
}

struct WatchEnvelope: Equatable {
    var clear = false
    var failed = false
    var userId = ""
    var face: WatchFace?

    func plist() -> [String: Any] {
        var body: [String: Any] = ["clear": clear, "failed": failed, "userId": userId]
        if let face { body["face"] = face.plist() }
        return body
    }

    static func parse(_ raw: [String: Any]) -> WatchEnvelope {
        WatchEnvelope(
            clear: boolean(raw["clear"]),
            failed: boolean(raw["failed"]),
            userId: raw["userId"] as? String ?? "",
            face: (raw["face"] as? [String: Any]).flatMap(WatchFace.parse)
        )
    }
}

struct WatchDisk: Equatable {
    var face: WatchFace?
    var failed: Bool
}

enum WatchFaceRules {
    static let developmentLimit = 400
    static let dailyLimit = 160

    static func clip(_ text: String, limit: Int) -> String {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count > limit else { return trimmed }
        let end = trimmed.index(trimmed.startIndex, offsetBy: limit - 1)
        return String(trimmed[..<end]) + "…"
    }

    static func remainingLine(_ days: Int?) -> String? {
        guard let days else { return nil }
        if days > 0 { return L10n.watchfaceDogumaGunKaldi(String(describing: days)) }
        if days == 0 { return L10n.watchfaceTahminiDogumGunu }
        return L10n.watchfaceTahminiDogumTarihiGecti
    }

    static func receive(current: WatchFace?, envelope: WatchEnvelope) -> WatchDisk {
        if envelope.clear || (envelope.userId.isEmpty && envelope.face == nil && !envelope.failed) {
            return WatchDisk(face: nil, failed: false)
        }
        if envelope.failed {
            return WatchDisk(face: current, failed: true)
        }
        guard let face = envelope.face, !face.userId.isEmpty else {
            return WatchDisk(face: nil, failed: false)
        }
        return WatchDisk(face: face, failed: false)
    }

    static func sameStory(_ left: WatchFace, _ right: WatchFace) -> Bool {
        var first = left
        var second = right
        first.syncedAt = ""
        first.syncedLabel = ""
        second.syncedAt = ""
        second.syncedLabel = ""
        return first == second
    }

    static func istanbulDay(now: Date = Date()) -> String {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: "Europe/Istanbul")
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter.string(from: now)
    }

    static func spiritLines(_ face: WatchFace?, now: Date = Date()) -> [(title: String, body: String)] {
        guard let face, face.spiritDay == istanbulDay(now: now) else { return [] }
        let rows = [
            (L10n.spiritualjourneymodelsNiyet, face.intention),
            (L10n.spiritualjourneymodelsDua, face.prayer),
            (L10n.spiritualjourneymodelsAyet, face.verse),
            (L10n.watchfaceBugunDusun, face.thought),
            (L10n.spiritualjourneymodelsKucukAdim, face.step ?? ""),
        ]
        return rows.filter { !$0.1.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }
    }

    static func progress(week: Int, day: Int) -> Double {
        let total = week * 7 + day
        if total <= 0 { return 0 }
        if total >= 280 { return 1 }
        return Double(total) / 280
    }

    static func syncedLabel(now: Date = Date()) -> (iso: String, label: String) {
        let iso = ISO8601DateFormatter().string(from: now)
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul") ?? .current
        let names = [L10n.watchfaceOca, L10n.watchfaceSub, L10n.watchfaceMar, L10n.watchfaceNis, L10n.watchfaceMay, L10n.watchfaceHaz, L10n.watchfaceTem, L10n.watchfaceAgu, L10n.watchfaceEyl, L10n.watchfaceEki, L10n.watchfaceKas, L10n.calendarMonthDecemberShort]
        let month = calendar.component(.month, from: now)
        let day = calendar.component(.day, from: now)
        let hour = calendar.component(.hour, from: now)
        let minute = calendar.component(.minute, from: now)
        let label = String(format: L10n.watchfaceSonGuncellemeD02d02d, day, names[month - 1], hour, minute)
        return (iso, label)
    }
}

enum WatchSummaryKind: Equatable {
    case empty
    case needsDate
    case born
    case pregnant
}

struct WatchSummary: Equatable {
    var kind: WatchSummaryKind
    var weekTitle: String?
    var detail: String?
    var progress: Double
    var progressPercent: Int
    var remaining: String?
    var development: String
    var syncedLabel: String
    var weekNumber: String?
    var daysRemaining: Int?
    var mark: String? = nil
    var length: String? = nil
    var weight: String? = nil
}

func watchSummary(_ face: WatchFace?) -> WatchSummary {
    guard let face else {
        return WatchSummary(kind: .empty, weekTitle: nil, detail: nil, progress: 0, progressPercent: 0, remaining: nil, development: "", syncedLabel: "", weekNumber: nil, daysRemaining: nil)
    }
    if face.pregnancyStatus == "born" {
        return WatchSummary(kind: .born, weekTitle: nil, detail: nil, progress: 0, progressPercent: 0, remaining: nil, development: L10n.watchfaceHamilelikAnilarinDuruyor, syncedLabel: face.syncedLabel, weekNumber: nil, daysRemaining: nil)
    }
    guard let week = face.week, let day = face.day else {
        return WatchSummary(kind: .needsDate, weekTitle: nil, detail: nil, progress: 0, progressPercent: 0, remaining: nil, development: "", syncedLabel: face.syncedLabel, weekNumber: nil, daysRemaining: nil)
    }
    let progress = WatchFaceRules.progress(week: week, day: day)
    let percent = Int((progress * 100).rounded())
    let development = face.developmentMissing || face.development.isEmpty
        ? L10n.homemodelsBuHaftayaAitGelisimBilgisiSuAndaBulunmuyor
        : face.development
    return WatchSummary(
        kind: .pregnant,
        weekTitle: L10n.babyviewHaftab922ed(String(describing: week)),
        detail: L10n.watchfaceHaftaGun(String(describing: week), String(describing: day)),
        progress: progress,
        progressPercent: percent,
        remaining: WatchFaceRules.remainingLine(face.daysRemaining),
        development: development,
        syncedLabel: face.syncedLabel,
        weekNumber: String(week),
        daysRemaining: face.daysRemaining,
        mark: L10n.watchfaceFormattedValue(String(describing: week), String(describing: day)),
        length: blank(face.length),
        weight: blank(face.weight)
    )
}

enum WatchCache {
    static let suite = "group.com.yonababy.app"
    static let key = "yonababy.watch.face"
    static let failedKey = "yonababy.watch.failed"
    static let dhikrKey = "yonababy.watch.dhikr"

    static func read() -> WatchFace? {
        for store in stores {
            guard let data = store.data(forKey: key),
                  let face = try? JSONDecoder().decode(WatchFace.self, from: data) else { continue }
            return face
        }
        return nil
    }

    static func readFailed() -> Bool {
        stores.contains { $0.bool(forKey: failedKey) }
    }

    static func readDhikr() -> DhikrClock? {
        for store in stores {
            if let raw = store.dictionary(forKey: dhikrKey), let clock = DhikrClock.parse(raw) { return clock }
        }
        return nil
    }

    static func writeDhikr(_ clock: DhikrClock?) {
        for store in stores {
            if let clock {
                store.set(clock.plist(), forKey: dhikrKey)
            } else {
                store.removeObject(forKey: dhikrKey)
            }
        }
    }

    static func write(_ face: WatchFace?, failed: Bool) {
        for store in stores {
            if let face, let data = try? JSONEncoder().encode(face) {
                store.set(data, forKey: key)
            } else {
                store.removeObject(forKey: key)
            }
            store.set(failed, forKey: failedKey)
        }
    }

    private static var stores: [UserDefaults] {
        [UserDefaults(suiteName: suite), UserDefaults.standard].compactMap { $0 }
    }
}

private func boolean(_ value: Any?) -> Bool {
    if let flag = value as? Bool { return flag }
    if let number = value as? NSNumber { return number.boolValue }
    return false
}

private func blank(_ value: String?) -> String? {
    guard let value else { return nil }
    let trimmed = value.trimmingCharacters(in: .whitespacesAndNewlines)
    return trimmed.isEmpty ? nil : trimmed
}

private func text(_ value: Any?) -> String? {
    guard let raw = value as? String else { return nil }
    let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
    return trimmed.isEmpty ? nil : trimmed
}

private func integer(_ value: Any?) -> Int? {
    if let number = value as? Int { return number }
    if let number = value as? NSNumber { return number.intValue }
    return nil
}
