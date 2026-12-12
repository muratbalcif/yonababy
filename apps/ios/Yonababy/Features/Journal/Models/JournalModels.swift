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
    static let emptyTitle = L10n.birthviewsHenuzBirAninYok
    static let emptyNote = L10n.journalmodelsBugununuYazmayaNeDersin
    static let failed = L10n.journalmodelsAnilarAlinamadi
    static let saveFailed = L10n.journalmodelsAniKaydedilemedi
    static let photoFree = L10n.journalmodelsBugununUcretsizFotografHakkiKullanilabilir
    static let photoUsed = L10n.journalmodelsGunlukUcretsizFotografHakkiniKullandin
    static let photoNeedsAd = L10n.journalmodelsBuFotografiEklemekIcinBirOdulluReklamIzle
    static let photoWatch = L10n.journalmodelsReklamiTamamla1FotografEklemeHakkiKazan
    static let photoLimit = L10n.journalmodelsBuAniyaEnFazla3FotografEkleyebilirsin
    static let photoAdUnavailable = L10n.journalmodelsReklamSuAndaKullanilamiyorFotografinSeciliOlarakKaldi
    static let photoKept = L10n.journalmodelsFotografEklenemediFotografHakkinKorunuyor
    static let photoWithSave = L10n.journalmodelsSectiginFotografKaydetIleYuklenir
    static let photoSaveFirst = L10n.journalmodelsFotografEklemekIcinOnceAniyiKaydet
    static let disclaimer = L10n.journalmodelsBuKayitTibbiTakipDegildirHaftaGebelikTarihin
    static let guestNote = L10n.journalmodelsAnilarBuMisafirHesabindaDururHesabiniOlusturursanAyni

    static func typeLabel(_ type: String) -> String {
        switch type {
        case "note": return L10n.journalmodelsGunlugum
        case "moment": return L10n.journalmodelsOzelAn
        case "letter": return L10n.journalmodelsBebegimeMektup
        case "future": return L10n.journalmodelsGelecegeNot
        case "thought": return L10n.journalmodelsKisiselDusunce
        case "feeling": return L10n.journalmodelsDuygu
        default: return L10n.journalmodelsAni
        }
    }

    static func moodLabel(_ mood: String?) -> String? {
        switch mood {
        case "happy": return L10n.journalmodelsMutlu
        case "peaceful": return L10n.journalmodelsHuzurlu
        case "emotional": return L10n.journalmodelsDuygusal
        case "anxious": return L10n.journalmodelsEndiseli
        case "tired": return L10n.journalmodelsYorgun
        case "excited": return L10n.journalmodelsHeyecanli
        case "grateful": return L10n.journalmodelsSukurDolu
        case "overwhelmed": return L10n.journalmodelsBunalmis
        case "huzur": return L10n.journalmodelsHuzur
        case "sevinç": return L10n.journalmodelsSevinceac92c
        case "merak": return L10n.journalmodelsMerak
        case "özlem": return L10n.journalmodelsOzlem683dc4
        case "minnet": return L10n.journalmodelsMinnet
        case "sakin": return L10n.journalmodelsSakin
        default: return nil
        }
    }

    static func badge(type: String, mood: String?) -> String {
        if type == "letter" { return L10n.journalmodelsBebegimeMektup }
        return moodLabel(mood) ?? typeLabel(type)
    }

    static func dateLabel(_ iso: String) -> String {
        let parts = iso.split(separator: "-")
        guard parts.count == 3, let day = Int(parts[2]), let month = Int(parts[1]), let year = Int(parts[0]),
              (1...12).contains(month), (1...31).contains(day) else {
            return iso
        }
        let names = [L10n.homeviewOcak, L10n.homeviewSubat, L10n.homeviewMart, L10n.homeviewNisan, L10n.homeviewMayis, L10n.homeviewHaziran, L10n.homeviewTemmuz, L10n.homeviewAgustos, L10n.homeviewEylul, L10n.homeviewEkim, L10n.homeviewKasim, L10n.homeviewAralik]
        return L10n.homeviewFormattedValue974b44(String(describing: day), String(describing: names[month - 1]), String(describing: year))
    }

    static func weekLine(week: Int?, day: Int?) -> String? {
        guard let week else { return nil }
        guard let day else { return L10n.homeviewHaftad56d40(String(describing: week)) }
        return L10n.homemodelsHaftaGun(String(describing: week), String(describing: day))
    }

    static func metaLine(_ entry: JournalEntry) -> String {
        [dateLabel(entry.entryDate), weekLine(week: entry.pregnancyWeek, day: entry.pregnancyDay)]
            .compactMap { $0 }.joined(separator: " · ")
    }

    static func letterHeading(_ babyName: String?) -> String {
        let name = babyName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return name.isEmpty ? L10n.journalmodelsBebegimeMektup : L10n.journalmodelsIcinBirMektupYaz(String(describing: name))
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
