import Foundation

struct BabyTrait: Decodable, Equatable, Identifiable {
    var key: String
    var name: String
    var id: String { key }
}

struct BabyTraitList: Decodable {
    var items: [BabyTrait]
}

struct BabyNameCard: Decodable, Equatable, Identifiable {
    var id: String
    var name: String
    var gender: String?
    var origin: String?
    var meaning: String?
    var traitKeys: [String]
    var traitNames: [String]
    var callout: String?
    var favorited: Bool

    init(
        id: String,
        name: String,
        gender: String? = nil,
        origin: String? = nil,
        meaning: String? = nil,
        traitKeys: [String] = [],
        traitNames: [String] = [],
        callout: String? = nil,
        favorited: Bool = false
    ) {
        self.id = id
        self.name = name
        self.gender = gender
        self.origin = origin
        self.meaning = meaning
        self.traitKeys = traitKeys
        self.traitNames = traitNames
        self.callout = callout
        self.favorited = favorited
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decodeIfPresent(String.self, forKey: .id) ?? ""
        name = try container.decodeIfPresent(String.self, forKey: .name) ?? ""
        gender = try container.decodeIfPresent(String.self, forKey: .gender)
        origin = try container.decodeIfPresent(String.self, forKey: .origin)
        meaning = try container.decodeIfPresent(String.self, forKey: .meaning)
        traitKeys = try container.decodeIfPresent([String].self, forKey: .traitKeys) ?? []
        traitNames = try container.decodeIfPresent([String].self, forKey: .traitNames) ?? []
        callout = try container.decodeIfPresent(String.self, forKey: .callout)
        favorited = try container.decodeIfPresent(Bool.self, forKey: .favorited) ?? false
    }

    private enum CodingKeys: String, CodingKey {
        case id, name, gender, origin, meaning, traitKeys, traitNames, callout, favorited
    }
}

struct BabyNamePage: Decodable, Equatable {
    var items: [BabyNameCard]
    var nextCursor: String?
    var hasMore: Bool
}

struct BabyNameQuery: Equatable {
    var seed: String
    var gender: String
    var traits: [String]
    var search: String
    var cursor: String?
    var limit = 20

    var identity: String {
        "\(seed)|\(gender)|\(traits.joined(separator: ","))|\(search)"
    }
}

struct FavoriteBabyNameBody: Encodable {
    var favorite: Bool
}

struct FavoriteBabyNameResult: Decodable {
    var favorited: Bool
}

struct SaveBabyNameBody: Encodable {
    var babyName: String
}

enum BabyNameRules {
    static let pageSize = 20
    static let genders = ["female", "male", "unisex", "unknown"]

    static func toggle(_ selected: [String], key: String) -> [String]? {
        if selected.contains(key) {
            return selected.filter { $0 != key }
        }
        if selected.count >= 3 {
            return nil
        }
        return selected + [key]
    }

    static func emoji(_ key: String) -> String {
        switch key {
        case "strong": "🦁"
        case "adventurous": "🧭"
        case "peaceful": "🌿"
        case "bright": "✨"
        case "free": "🌊"
        case "loving": "💕"
        case "leader": "👑"
        case "mysterious": "🌙"
        case "elegant": "🌸"
        case "brave": "🔥"
        case "wise": "🧠"
        case "creative": "🎨"
        case "nature": "🌱"
        case "spiritual": "🤍"
        default: "•"
        }
    }

    static func genderLabel(_ key: String) -> String {
        switch key {
        case "female": "Kız"
        case "male": "Erkek"
        case "unisex": "Unisex"
        case "unknown": "Henüz bilmiyorum"
        default: ""
        }
    }

    static func marks(keys: [String], names: [String]) -> [String] {
        names.enumerated().map { index, name in
            let key = index < keys.count ? keys[index] : ""
            guard !key.isEmpty else { return name }
            return "\(emoji(key)) \(name)"
        }
    }

    static func seed() -> String {
        String(UUID().uuidString.replacingOccurrences(of: "-", with: "").prefix(16)).lowercased()
    }
}

enum BabyNameCopy {
    static let needTrait = "En az bir özellik seç."
    static let loading = "Yeni isimler geliyor..."
    static let empty = "Bu seçime uygun yayındaki isim yok."
    static let emptySearch = "Bu aramaya uygun yayındaki isim yok."
    static let end = "Şimdilik tüm önerileri gördün."
    static let failed = "İsimler alınamadı."

    static func message(_ error: Error) -> String {
        if let failure = error as? APIFailure, !failure.message.isEmpty {
            return failure.message
        }
        return failed
    }
}
