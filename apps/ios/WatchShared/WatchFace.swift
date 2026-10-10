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
            syncedLabel: raw["syncedLabel"] as? String ?? ""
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
        if days > 0 { return "Doğuma \(days) gün kaldı" }
        if days == 0 { return "Tahmini doğum günü" }
        return "Tahmini doğum tarihi geçti"
    }

    static func receive(current: WatchFace?, envelope: WatchEnvelope) -> WatchDisk {
        if envelope.clear || (envelope.userId.isEmpty && envelope.face == nil && !envelope.failed) {
            return WatchDisk(face: nil, failed: false)
        }
        if envelope.failed {
            if let current, current.userId == envelope.userId, !envelope.userId.isEmpty {
                return WatchDisk(face: current, failed: true)
            }
            return WatchDisk(face: nil, failed: false)
        }
        guard let face = envelope.face, !face.userId.isEmpty else {
            return WatchDisk(face: nil, failed: false)
        }
        return WatchDisk(face: face, failed: false)
    }

    static func syncedLabel(now: Date = Date()) -> (iso: String, label: String) {
        let iso = ISO8601DateFormatter().string(from: now)
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul") ?? .current
        let names = ["Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara"]
        let month = calendar.component(.month, from: now)
        let day = calendar.component(.day, from: now)
        let hour = calendar.component(.hour, from: now)
        let minute = calendar.component(.minute, from: now)
        let label = String(format: "Son güncelleme %d %@ %02d:%02d", day, names[month - 1], hour, minute)
        return (iso, label)
    }
}

private func boolean(_ value: Any?) -> Bool {
    if let flag = value as? Bool { return flag }
    if let number = value as? NSNumber { return number.boolValue }
    return false
}

private func integer(_ value: Any?) -> Int? {
    if let number = value as? Int { return number }
    if let number = value as? NSNumber { return number.intValue }
    return nil
}
