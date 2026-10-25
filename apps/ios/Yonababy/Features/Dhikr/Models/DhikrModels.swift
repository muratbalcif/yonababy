import Foundation

enum DhikrCatalog {
    static let names = ["Subhanallah", "Elhamdulillah", "Allahu Ekber", "La ilahe illallah", "Salavat", "Estağfirullah"]
    static let targets = [33, 99, 100, 1000]
    static let nameEmpty = "Zikir adını girin."
    static let nameShort = "Zikir adı en az 2 karakter olmalı."
    static let nameLong = "Zikir adı en fazla 60 karakter olabilir."
    static let nameDuplicate = "Bu zikir zaten eklenmiş."
    static let customLimit = "En fazla 40 zikir ekleyebilirsin."
    static let targetInvalid = "Hedef 33, 99, 100 veya 1000 olabilir."
    static let storeFailed = "Sayaç kaydedilemedi."

    static func clean(_ name: String) -> String {
        name.replacingOccurrences(of: "\n", with: " ").replacingOccurrences(of: "\r", with: " ").trimmingCharacters(in: .whitespacesAndNewlines)
    }

    static func nameKey(_ name: String) -> String {
        clean(name).lowercased(with: Locale(identifier: "tr"))
    }

    static func accepted(_ name: String) -> String? {
        let clean = clean(name)
        guard !clean.isEmpty, clean.count <= 60 else { return nil }
        return clean
    }
}

struct DhikrSession: Equatable {
    var name: String
    var count: Int
    var target: Int
    var hapticEnabled: Bool
    var startedAt: Int64
    var completed: Bool
    var dhikrId: String?

    var remaining: Int { max(target - count, 0) }
}

struct DhikrRecord: Equatable, Identifiable {
    var id: String
    var dhikrName: String
    var target: Int
    var count: Int
    var completed: Bool
    var startedAt: Int64
    var completedAt: Int64?
    var dhikrId: String?
}

struct CustomDhikr: Equatable, Identifiable {
    var id: String
    var name: String
    var defaultTarget: Int
    var createdAt: Int64
    var updatedAt: Int64
}

struct DhikrSaved: Equatable {
    var session: DhikrSession
    var days: [String: Int]
    var history: [DhikrRecord]
    var customs: [CustomDhikr]
    var phoneSlot: Int = -1
    var watchSlot: Int = 0
}

struct DhikrBar: Equatable, Identifiable {
    var label: String
    var total: Int
    var id: String { label }
}

enum DhikrRules {
    static func nameError(_ name: String, customs: [CustomDhikr], ignoreId: String? = nil) -> String? {
        let clean = DhikrCatalog.clean(name)
        if clean.isEmpty { return DhikrCatalog.nameEmpty }
        if clean.count < 2 { return DhikrCatalog.nameShort }
        if clean.count > 60 { return DhikrCatalog.nameLong }
        let key = DhikrCatalog.nameKey(clean)
        let taken = DhikrCatalog.names.contains { DhikrCatalog.nameKey($0) == key }
            || customs.contains { $0.id != ignoreId && DhikrCatalog.nameKey($0.name) == key }
        return taken ? DhikrCatalog.nameDuplicate : nil
    }

    static func create(_ saved: DhikrSaved, name: String, target: Int, now: Int64, id: String) -> (DhikrSaved, String?) {
        guard DhikrCatalog.targets.contains(target), !id.isEmpty else {
            return (saved, DhikrCatalog.targetInvalid)
        }
        if let error = nameError(name, customs: saved.customs) { return (saved, error) }
        if saved.customs.count >= 40 { return (saved, DhikrCatalog.customLimit) }
        let item = CustomDhikr(id: id, name: DhikrCatalog.clean(name), defaultTarget: target, createdAt: now, updatedAt: now)
        return (DhikrSaved(session: saved.session, days: saved.days, history: saved.history, customs: [item] + saved.customs), nil)
    }

    static func update(_ saved: DhikrSaved, id: String, name: String, target: Int, now: Int64) -> (DhikrSaved, String?) {
        guard saved.customs.contains(where: { $0.id == id }) else { return (saved, nil) }
        guard DhikrCatalog.targets.contains(target) else { return (saved, DhikrCatalog.targetInvalid) }
        if let error = nameError(name, customs: saved.customs, ignoreId: id) { return (saved, error) }
        let customs = saved.customs.map { item in
            item.id == id
                ? CustomDhikr(id: item.id, name: DhikrCatalog.clean(name), defaultTarget: target, createdAt: item.createdAt, updatedAt: now)
                : item
        }
        return (DhikrSaved(session: saved.session, days: saved.days, history: saved.history, customs: customs), nil)
    }

    static func delete(_ saved: DhikrSaved, id: String) -> DhikrSaved {
        DhikrSaved(session: saved.session, days: saved.days, history: saved.history, customs: saved.customs.filter { $0.id != id })
    }

    static func use(_ saved: DhikrSaved, id: String, now: Int64) -> DhikrSaved {
        guard let custom = saved.customs.first(where: { $0.id == id }) else { return saved }
        return DhikrPolicy.choose(saved, name: custom.name, now: now, target: custom.defaultTarget, dhikrId: custom.id)
    }
}
