import Foundation

struct JournalEntry: Decodable, Equatable, Identifiable {
    var id: String
    var title: String? = nil
    var displayTitle: String
    var body: String = ""
    var preview: String = ""
    var entryDate: String = ""
    var pregnancyWeek: Int? = nil
    var pregnancyDay: Int? = nil
    var mood: String? = nil
    var entryType: String = "note"
    var createdAt: String? = nil
    var updatedAt: String? = nil
}

struct JournalListPage: Decodable, Equatable {
    var items: [JournalEntry]
    var page: Int
    var limit: Int? = nil
    var hasMore: Bool
}

struct PhotoAllowance: Decodable, Equatable {
    var date: String
    var resetsOn: String
    var freeAvailable: Bool
    var freeUsed: Bool
    var rewardAvailable: Int
    var rewardRequired: Bool
    var entryPhotoCount: Int
    var entryPhotoRemaining: Int
    var entryPhotoLimit: Int
    var rewardVerification: Bool
    var userTotalPhotoCount: Int? = nil
    var freePhotoRemaining: Int? = nil
}

struct PhotoChallenge: Decodable, Equatable {
    var challengeId: String
    var customData: String
}

struct JournalMediaItem: Decodable, Equatable {
    var id: String
}

struct JournalWriteBody: Encodable, Equatable {
    var title: String?
    var body: String
    var entryDate: String
    var mood: String?
    var entryType: String

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        if let title, !title.isEmpty {
            try container.encode(title, forKey: .title)
        } else {
            try container.encodeNil(forKey: .title)
        }
        try container.encode(body, forKey: .body)
        try container.encode(entryDate, forKey: .entryDate)
        if let mood, !mood.isEmpty {
            try container.encode(mood, forKey: .mood)
        } else {
            try container.encodeNil(forKey: .mood)
        }
        try container.encode(entryType, forKey: .entryType)
    }

    private enum CodingKeys: String, CodingKey {
        case title, body, entryDate, mood, entryType
    }
}

enum JournalCopy {
    static let composerTypes = ["note", "letter", "feeling"]
    static let feelings = ["happy", "peaceful", "emotional", "anxious", "tired", "excited", "grateful", "overwhelmed"]
    static let emptyTitle = "Henüz bir anın yok."
    static let emptyNote = "Bugününü yazmaya ne dersin?"
    static let failed = "Anılar alınamadı."
    static let saveFailed = "Anı kaydedilemedi."
    static let photoFree = "İlk 3 fotoğraf ücretsiz."
    static let photoUsed = "3 ücretsiz fotoğraf hakkını kullandın."
    static let photoNeedsAd = "Bu fotoğrafı eklemek için bir ödüllü reklam izle."
    static let photoWatch = "Reklamı tamamla, 1 fotoğraf ekleme hakkı kazan."
    static let photoLimit = "Bu anıya en fazla 3 fotoğraf ekleyebilirsin."
    static let photoAdUnavailable = "Reklam şu anda kullanılamıyor. Fotoğrafın seçili olarak kaldı."
    static let photoKept = "Fotoğraf eklenemedi. Fotoğraf hakkın korunuyor."
    static let photoWithSave = "Seçtiğin fotoğraf Kaydet ile yüklenir."
    static let photoSaveFirst = "Fotoğraf eklemek için önce anıyı kaydet."
    static let disclaimer = "Bu kayıt tıbbi takip değildir. Hafta, gebelik tarihin varsa kayıt sırasında hesaplanır."
    static let guestNote = "Anılar bu misafir hesabında durur. Hesabını oluşturursan aynı kayıtlar kalır."

    static func typeLabel(_ type: String) -> String {
        switch type {
        case "note": return "Günlüğüm"
        case "moment": return "Özel an"
        case "letter": return "Bebeğime mektup"
        case "future": return "Geleceğe not"
        case "thought": return "Kişisel düşünce"
        case "feeling": return "Duygu"
        default: return "Anı"
        }
    }

    static func moodLabel(_ mood: String?) -> String? {
        switch mood {
        case "happy": return "Mutlu"
        case "peaceful": return "Huzurlu"
        case "emotional": return "Duygusal"
        case "anxious": return "Endişeli"
        case "tired": return "Yorgun"
        case "excited": return "Heyecanlı"
        case "grateful": return "Şükür dolu"
        case "overwhelmed": return "Bunalmış"
        case "huzur": return "Huzur"
        case "sevinç": return "Sevinç"
        case "merak": return "Merak"
        case "özlem": return "Özlem"
        case "minnet": return "Minnet"
        case "sakin": return "Sakin"
        default: return nil
        }
    }

    static func badge(type: String, mood: String?) -> String {
        if type == "letter" { return "Bebeğime mektup" }
        return moodLabel(mood) ?? typeLabel(type)
    }

    static func dateLabel(_ iso: String) -> String {
        let parts = iso.split(separator: "-")
        guard parts.count == 3, let day = Int(parts[2]), let month = Int(parts[1]), let year = Int(parts[0]),
              (1...12).contains(month), (1...31).contains(day) else {
            return iso
        }
        let names = ["Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"]
        return "\(day) \(names[month - 1]) \(year)"
    }

    static func weekLine(week: Int?, day: Int?) -> String? {
        guard let week else { return nil }
        guard let day else { return "\(week). hafta" }
        return "\(week). hafta, \(day). gün"
    }

    static func letterHeading(_ babyName: String?) -> String {
        let name = babyName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return name.isEmpty ? "Bebeğime mektup" : "\(name) için bir mektup yaz"
    }

    static func composerTypes(current: String?) -> [String] {
        guard let current, !current.isEmpty, !composerTypes.contains(current) else { return composerTypes }
        return composerTypes + [current]
    }

    static func canSave(type: String, body: String, mood: String?, date: String, today: String) -> Bool {
        guard date.range(of: #"^\d{4}-\d{2}-\d{2}$"#, options: .regularExpression) != nil, date <= today else {
            return false
        }
        if type == "feeling" { return mood?.nilIfEmpty != nil }
        return body.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty == false
    }
}
