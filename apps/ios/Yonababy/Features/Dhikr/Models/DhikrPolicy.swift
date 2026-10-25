import Foundation

enum DhikrPolicy {
    static func millis(_ date: Date) -> Int64 { Int64(date.timeIntervalSince1970 * 1000) }

    static func fresh(_ now: Int64) -> DhikrSaved {
        DhikrSaved(session: blank(now), days: [:], history: [], customs: [])
    }

    static func tick(_ saved: DhikrSaved, day: String, now: Int64) -> DhikrSaved {
        let session = saved.session
        if session.completed || session.count >= session.target { return saved }
        let phone = phoneTaps(saved) + 1
        let count = min(phone + saved.watchSlot, session.target)
        let done = count >= session.target
        var next = session
        next.count = count
        next.completed = done
        var days = saved.days
        days[day] = (days[day] ?? 0) + 1
        let history = done ? archive(saved.history, next, true, now) : saved.history
        return DhikrSaved(session: next, days: days, history: history, customs: saved.customs, phoneSlot: phone, watchSlot: saved.watchSlot)
    }

    static func reset(_ saved: DhikrSaved, now: Int64) -> DhikrSaved {
        let session = saved.session
        let history = session.count > 0 && !session.completed ? archive(saved.history, session, false, now) : saved.history
        var next = session
        next.count = 0
        next.completed = false
        next.startedAt = now
        return DhikrSaved(session: next, days: saved.days, history: history, customs: saved.customs, phoneSlot: 0, watchSlot: 0)
    }

    static func choose(_ saved: DhikrSaved, name: String, now: Int64, target: Int? = nil, dhikrId: String? = nil) -> DhikrSaved {
        guard let clean = DhikrCatalog.accepted(name) else { return saved }
        let session = saved.session
        if clean == session.name { return saved }
        let nextTarget = target.flatMap { DhikrCatalog.targets.contains($0) ? $0 : nil } ?? session.target
        let history = session.count > 0 && !session.completed ? archive(saved.history, session, false, now) : saved.history
        let next = DhikrSession(
            name: clean, count: 0, target: nextTarget, hapticEnabled: session.hapticEnabled,
            startedAt: now, completed: false, dhikrId: dhikrId
        )
        return DhikrSaved(session: next, days: saved.days, history: history, customs: saved.customs, phoneSlot: 0, watchSlot: 0)
    }

    static func retarget(_ saved: DhikrSaved, target: Int) -> DhikrSaved {
        guard DhikrCatalog.targets.contains(target) else { return saved }
        var session = saved.session
        session.target = target
        session.completed = session.count >= target
        return DhikrSaved(session: session, days: saved.days, history: saved.history, customs: saved.customs, phoneSlot: saved.phoneSlot, watchSlot: saved.watchSlot)
    }

    static func again(_ saved: DhikrSaved, now: Int64) -> DhikrSaved {
        var session = saved.session
        if let custom = saved.customs.first(where: { $0.id == session.dhikrId }) {
            if DhikrCatalog.targets.contains(custom.defaultTarget) { session.target = custom.defaultTarget }
            session.name = custom.name
        }
        session.count = 0
        session.completed = false
        session.startedAt = now
        return DhikrSaved(session: session, days: saved.days, history: saved.history, customs: saved.customs, phoneSlot: 0, watchSlot: 0)
    }

    static func haptic(_ saved: DhikrSaved, enabled: Bool) -> DhikrSaved {
        var session = saved.session
        session.hapticEnabled = enabled
        return DhikrSaved(session: session, days: saved.days, history: saved.history, customs: saved.customs, phoneSlot: saved.phoneSlot, watchSlot: saved.watchSlot)
    }

    static func today(_ saved: DhikrSaved, day: String) -> Int { saved.days[day] ?? 0 }

    static func phoneTaps(_ saved: DhikrSaved) -> Int {
        if saved.phoneSlot >= 0 { return saved.phoneSlot }
        return max(saved.session.count - saved.watchSlot, 0)
    }

    static func export(_ userId: String, _ saved: DhikrSaved, now: Int64) -> DhikrClock {
        var slots: [String: Int] = [:]
        let phone = phoneTaps(saved)
        if phone > 0 { slots[DhikrClockRules.phone] = phone }
        if saved.watchSlot > 0 { slots[DhikrClockRules.watch] = saved.watchSlot }
        return DhikrClock(
            userId: userId,
            sessionId: String(saved.session.startedAt),
            name: saved.session.name,
            target: saved.session.target,
            haptic: saved.session.hapticEnabled,
            slots: slots,
            updatedAt: max(now, saved.session.startedAt)
        )
    }

    static func absorb(_ saved: DhikrSaved, remote: DhikrClock, day: String, now: Int64) -> DhikrSaved {
        if remote.userId.isEmpty { return saved }
        let localId = String(saved.session.startedAt)
        if remote.sessionId != localId {
            if remote.updatedAt <= saved.session.startedAt { return saved }
            let phone = remote.slots[DhikrClockRules.phone] ?? 0
            let watch = remote.slots[DhikrClockRules.watch] ?? 0
            let target = DhikrCatalog.targets.contains(remote.target) ? remote.target : saved.session.target
            let count = min(phone + watch, target)
            let history = saved.session.count > 0 && !saved.session.completed
                ? archive(saved.history, saved.session, false, now) : saved.history
            var session = saved.session
            session.name = DhikrCatalog.accepted(remote.name) ?? saved.session.name
            session.count = count
            session.target = target
            session.hapticEnabled = remote.haptic
            session.completed = count >= target
            session.startedAt = remote.updatedAt
            return DhikrSaved(session: session, days: saved.days, history: history, customs: saved.customs, phoneSlot: phone, watchSlot: watch)
        }
        let phone = max(phoneTaps(saved), remote.slots[DhikrClockRules.phone] ?? 0)
        let watch = max(saved.watchSlot, remote.slots[DhikrClockRules.watch] ?? 0)
        let added = (phone - phoneTaps(saved)) + (watch - saved.watchSlot)
        let count = min(phone + watch, saved.session.target)
        var days = saved.days
        if added > 0 { days[day] = (days[day] ?? 0) + added }
        var session = saved.session
        let wasDone = session.completed
        session.count = count
        session.completed = count >= session.target
        let history = !wasDone && session.completed ? archive(saved.history, session, true, now) : saved.history
        return DhikrSaved(session: session, days: days, history: history, customs: saved.customs, phoneSlot: phone, watchSlot: watch)
    }

    static func weekBars(_ days: [String: Int], today: Date) -> [DhikrBar] {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul") ?? .current
        return (0...6).reversed().map { offset in
            let date = calendar.date(byAdding: .day, value: -offset, to: today) ?? today
            let key = IstanbulDay.key(for: date)
            return DhikrBar(label: weekdayLabel(date, calendar), total: days[key] ?? 0)
        }
    }

    static func encode(_ saved: DhikrSaved) -> String {
        let session = saved.session
        var payload: [String: Any] = [
            "name": session.name,
            "count": session.count,
            "target": session.target,
            "haptic": session.hapticEnabled,
            "startedAt": NSNumber(value: session.startedAt),
            "completed": session.completed,
            "customs": saved.customs.map { customJSON($0) },
            "days": saved.days,
            "history": saved.history.map { recordJSON($0) },
            "phoneSlot": saved.phoneSlot,
            "watchSlot": saved.watchSlot,
        ]
        if let dhikrId = session.dhikrId { payload["dhikrId"] = dhikrId }
        guard let data = try? JSONSerialization.data(withJSONObject: payload), let text = String(data: data, encoding: .utf8) else {
            return "{}"
        }
        return text
    }

    static func decode(_ raw: String?, now: Int64) -> DhikrSaved {
        guard let raw, let data = raw.data(using: .utf8),
              let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else {
            return fresh(now)
        }
        return normalize(json, now)
    }

    private static func blank(_ now: Int64) -> DhikrSession {
        DhikrSession(name: DhikrClockRules.names[0], count: 0, target: 33, hapticEnabled: true, startedAt: now, completed: false, dhikrId: nil)
    }

    private static func archive(_ history: [DhikrRecord], _ session: DhikrSession, _ completed: Bool, _ at: Int64) -> [DhikrRecord] {
        guard session.count > 0 else { return history }
        if history.contains(where: { $0.startedAt == session.startedAt && $0.dhikrName == session.name }) { return history }
        let record = DhikrRecord(
            id: "\(session.startedAt):\(session.name):\(session.count)",
            dhikrName: session.name,
            target: session.target,
            count: session.count,
            completed: completed,
            startedAt: session.startedAt,
            completedAt: completed ? at : nil,
            dhikrId: session.dhikrId
        )
        return Array((history + [record]).suffix(40))
    }

    private static func normalize(_ json: [String: Any], _ now: Int64) -> DhikrSaved {
        let target = int(json["target"]).flatMap { DhikrCatalog.targets.contains($0) ? $0 : nil } ?? 33
        let name = DhikrCatalog.accepted(json["name"] as? String ?? "") ?? DhikrClockRules.names[0]
        let count = min(max(int(json["count"]) ?? 0, 0), target)
        let started = int64(json["startedAt"]).flatMap { $0 > 0 ? $0 : nil } ?? now
        let session = DhikrSession(
            name: name, count: count, target: target,
            hapticEnabled: json["haptic"] as? Bool ?? true,
            startedAt: started, completed: count >= target,
            dhikrId: (json["dhikrId"] as? String)?.nilIfEmpty
        )
        let days = (json["days"] as? [String: Any] ?? [:]).reduce(into: [String: Int]()) { result, item in
            guard item.key.count == 10, let total = int(item.value), total > 0 else { return }
            result[item.key] = total
        }
        let history = ((json["history"] as? [[String: Any]]) ?? []).compactMap(record).suffix(40)
        return DhikrSaved(
            session: session, days: days, history: Array(history), customs: customs(json),
            phoneSlot: int(json["phoneSlot"]) ?? -1, watchSlot: max(int(json["watchSlot"]) ?? 0, 0)
        )
    }

    private static func customs(_ json: [String: Any]) -> [CustomDhikr] {
        let objects = (json["customs"] as? [[String: Any]])?.enumerated().compactMap { index, item in
            custom(item["id"] as? String, item["name"] as? String, int(item["defaultTarget"]) ?? 33, int64(item["createdAt"]) ?? 0, int64(item["updatedAt"]) ?? 0, index)
        }
        let raw = objects ?? ((json["custom"] as? [String]) ?? []).enumerated().compactMap { index, name in
            custom(nil, name, 33, Int64(index), Int64(index), index)
        }
        var seen = Set<String>()
        return raw.sorted { $0.createdAt > $1.createdAt }.filter { seen.insert(DhikrCatalog.nameKey($0.name)).inserted }.prefix(40).map { $0 }
    }

    private static func custom(_ id: String?, _ name: String?, _ target: Int, _ createdAt: Int64, _ updatedAt: Int64, _ index: Int) -> CustomDhikr? {
        guard let clean = DhikrCatalog.accepted(name ?? ""), clean.count >= 2 else { return nil }
        if DhikrCatalog.names.contains(where: { DhikrCatalog.nameKey($0) == DhikrCatalog.nameKey(clean) }) { return nil }
        let stamp = createdAt > 0 ? createdAt : Int64(index)
        return CustomDhikr(
            id: id?.nilIfEmpty ?? "legacy:\(DhikrCatalog.nameKey(clean))",
            name: clean,
            defaultTarget: DhikrCatalog.targets.contains(target) ? target : 33,
            createdAt: stamp,
            updatedAt: updatedAt > 0 ? updatedAt : stamp
        )
    }

    private static func record(_ json: [String: Any]) -> DhikrRecord? {
        guard let name = DhikrCatalog.accepted(json["dhikrName"] as? String ?? "") else { return nil }
        let target = int(json["target"]).flatMap { DhikrCatalog.targets.contains($0) ? $0 : nil } ?? 33
        let started = int64(json["startedAt"]) ?? 0
        return DhikrRecord(
            id: (json["id"] as? String)?.nilIfEmpty ?? "\(started):\(name)",
            dhikrName: name, target: target, count: max(int(json["count"]) ?? 0, 0),
            completed: json["completed"] as? Bool ?? false, startedAt: started,
            completedAt: int64(json["completedAt"]), dhikrId: (json["dhikrId"] as? String)?.nilIfEmpty
        )
    }

    private static func customJSON(_ item: CustomDhikr) -> [String: Any] {
        [
            "id": item.id, "name": item.name, "defaultTarget": item.defaultTarget,
            "createdAt": NSNumber(value: item.createdAt), "updatedAt": NSNumber(value: item.updatedAt),
        ]
    }

    private static func recordJSON(_ item: DhikrRecord) -> [String: Any] {
        var json: [String: Any] = [
            "id": item.id, "dhikrName": item.dhikrName, "target": item.target, "count": item.count,
            "completed": item.completed, "startedAt": NSNumber(value: item.startedAt),
        ]
        if let completedAt = item.completedAt { json["completedAt"] = NSNumber(value: completedAt) }
        if let dhikrId = item.dhikrId { json["dhikrId"] = dhikrId }
        return json
    }

    private static func int(_ value: Any?) -> Int? {
        if let number = value as? Int { return number }
        if let number = value as? Int64 { return Int(number) }
        if let number = value as? NSNumber { return number.intValue }
        return nil
    }

    private static func int64(_ value: Any?) -> Int64? {
        if let number = value as? Int64 { return number }
        if let number = value as? Int { return Int64(number) }
        if let number = value as? NSNumber { return number.int64Value }
        return nil
    }

    private static func weekdayLabel(_ date: Date, _ calendar: Calendar) -> String {
        switch calendar.component(.weekday, from: date) {
        case 2: L10n.dhikrpolicyPzt
        case 3: L10n.dhikrpolicySal
        case 4: L10n.dhikrpolicyCar
        case 5: L10n.dhikrpolicyPer
        case 6: L10n.dhikrpolicyCum
        case 7: L10n.dhikrpolicyCmt
        default: L10n.dhikrpolicyPaz
        }
    }
}
