import Foundation

struct DhikrClock: Equatable {
    var userId: String
    var sessionId: String
    var name: String
    var target: Int
    var haptic: Bool
    var slots: [String: Int]
    var updatedAt: Int64

    var count: Int { slots.values.reduce(0, +) }
    var completed: Bool { target > 0 && count >= target }

    func plist() -> [String: Any] {
        [
            "userId": userId,
            "sessionId": sessionId,
            "name": name,
            "target": target,
            "haptic": haptic,
            "slots": slots,
            "updatedAt": NSNumber(value: updatedAt),
        ]
    }

    static func parse(_ raw: [String: Any]) -> DhikrClock? {
        guard let userId = raw["userId"] as? String, !userId.isEmpty else { return nil }
        let targetValue = integer(raw["target"]) ?? 33
        let target = DhikrClockRules.targets.contains(targetValue) ? targetValue : 33
        let slots = (raw["slots"] as? [String: Any] ?? [:]).reduce(into: [String: Int]()) { result, item in
            guard let value = integer(item.value), value > 0 else { return }
            result[item.key] = value
        }
        return DhikrClock(
            userId: userId,
            sessionId: raw["sessionId"] as? String ?? "",
            name: {
                let trimmed = (raw["name"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                return trimmed.isEmpty ? DhikrClockRules.names[0] : trimmed
            }(),
            target: target,
            haptic: raw["haptic"] as? Bool ?? true,
            slots: slots,
            updatedAt: int64(raw["updatedAt"]) ?? 0
        )
    }
}

enum DhikrClockRules {
    static let phone = "phone"
    static let watch = "watch"
    static let targets: Set<Int> = [33, 99, 100, 1000]
    // Stable persisted/synced preset identifiers. Localize only their display labels.
    static let names = ["Subhanallah", "Elhamdulillah", "Allahu Ekber", "La ilahe illallah", "Salavat", "Estağfirullah"]

    static func displayName(_ name: String) -> String {
        switch name {
        case "Subhanallah": L10n.dhikrmodelsSubhanallah
        case "Elhamdulillah": L10n.dhikrmodelsElhamdulillah
        case "Allahu Ekber": L10n.dhikrmodelsAllahuEkber
        case "La ilahe illallah": L10n.dhikrmodelsLaIlaheIllallah
        case "Salavat": L10n.dhikrmodelsSalavat
        case "Estağfirullah": L10n.dhikrmodelsEstagfirullah
        default: name
        }
    }

    static func fresh(userId: String, now: Int64) -> DhikrClock {
        DhikrClock(userId: userId, sessionId: String(now), name: names[0], target: 33, haptic: true, slots: [:], updatedAt: now)
    }

    static func tick(_ clock: DhikrClock, device: String, now: Int64) -> DhikrClock {
        if device.isEmpty || clock.completed { return clock }
        var slots = clock.slots
        slots[device] = (slots[device] ?? 0) + 1
        var next = clock
        next.slots = slots
        next.updatedAt = now
        return next
    }

    static func retarget(_ clock: DhikrClock, target: Int, now: Int64) -> DhikrClock {
        guard targets.contains(target), target != clock.target else { return clock }
        var next = clock
        next.target = target
        next.updatedAt = now
        return next
    }

    static func choose(_ clock: DhikrClock, name: String, now: Int64) -> DhikrClock {
        let clean = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty, clean.count <= 60, clean != clock.name else { return clock }
        var next = clock
        next.sessionId = String(now)
        next.name = clean
        next.slots = [:]
        next.updatedAt = now
        return next
    }

    static func reset(_ clock: DhikrClock, now: Int64) -> DhikrClock {
        var next = clock
        next.sessionId = String(now)
        next.slots = [:]
        next.updatedAt = now
        return next
    }

    static func accept(local: DhikrClock?, remote: DhikrClock?) -> DhikrClock? {
        guard let remote, !remote.userId.isEmpty else { return local }
        guard let local, local.userId == remote.userId else { return remote }
        if local.sessionId != remote.sessionId {
            return remote.updatedAt > local.updatedAt ? remote : local
        }
        let keys = Set(local.slots.keys).union(remote.slots.keys)
        let slots = Dictionary(uniqueKeysWithValues: keys.map { key in
            (key, max(local.slots[key] ?? 0, remote.slots[key] ?? 0))
        })
        var newer = remote.updatedAt >= local.updatedAt ? remote : local
        newer.slots = slots
        newer.updatedAt = max(local.updatedAt, remote.updatedAt)
        return newer
    }
}

private func integer(_ value: Any?) -> Int? {
    switch value {
    case let number as Int: return number
    case let number as NSNumber: return number.intValue
    default: return nil
    }
}

private func int64(_ value: Any?) -> Int64? {
    switch value {
    case let number as Int64: return number
    case let number as Int: return Int64(number)
    case let number as NSNumber: return number.int64Value
    default: return nil
    }
}
