import Foundation

struct MeBody: Decodable {
    var id: String?
    var displayName: String?
    var status: String?
}

struct AuthUserBody: Decodable {
    var id: String?
    var displayName: String?
    var status: String?
}

struct AuthTokensBody: Decodable {
    var accessToken: String?
    var refreshToken: String?
}

struct AuthBody: Decodable {
    var user: AuthUserBody?
    var tokens: AuthTokensBody?
}

struct Session: Equatable {
    var userId: String
    var displayName: String?
    var status: String
    var accessToken: String
    var refreshToken: String

    static func make(_ body: AuthBody) -> Session? {
        guard let userId = body.user?.id, !userId.isEmpty,
              let access = body.tokens?.accessToken, !access.isEmpty,
              let refresh = body.tokens?.refreshToken, !refresh.isEmpty else {
            return nil
        }
        return Session(
            userId: userId,
            displayName: body.user?.displayName,
            status: body.user?.status ?? "",
            accessToken: access,
            refreshToken: refresh
        )
    }
}

struct PregnancyProfile: Decodable, Equatable {
    var startDate: String? = nil
    var week: Int? = nil
    var day: Int? = nil
    var dueDate: String? = nil
    var daysRemaining: Int? = nil
    var babyName: String? = nil
    var trimester: Int? = nil
    var message: String? = nil
    var status: String? = nil
    var birthDate: String? = nil

    var isBorn: Bool { status == "born" }
}

struct ContentPreferences: Decodable, Equatable {
    var growth: Bool?
    var spirit: Bool?
}

struct WeekSource: Codable, Equatable {
    var title: String?
    var organization: String?
}

struct WeekNote: Codable, Equatable {
    var title: String? = nil
    var summary: String? = nil
    var babyDevelopment: String? = nil
    var motherChanges: String? = nil
    var notes: String? = nil
    var sources: [WeekSource]? = nil
}

struct WeekLength: Codable, Equatable {
    var value: Double
    var unit: String
    var measurementType: String
}

struct WeekWeight: Codable, Equatable {
    var value: Double
    var unit: String
}

struct WeekSize: Codable, Equatable {
    var comparisonName: String
    var length: WeekLength
    var weight: WeekWeight?

    init(comparisonName: String, length: WeekLength, weight: WeekWeight?) {
        self.comparisonName = comparisonName
        self.length = length
        self.weight = weight
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        let name = try container.decode(String.self, forKey: .comparisonName).trimmingCharacters(in: .whitespacesAndNewlines)
        let length = try container.decode(WeekLength.self, forKey: .length)
        let weight = try container.decodeIfPresent(WeekWeight.self, forKey: .weight)
        let measurement = length.measurementType
        guard !name.isEmpty, length.unit == "cm", length.value > 0,
              measurement == "crown_rump" || measurement == "crown_heel" else {
            throw DecodingError.dataCorrupted(.init(codingPath: container.codingPath, debugDescription: "ölçü"))
        }
        comparisonName = name
        self.length = length
        if let weight, weight.unit == "g", weight.value > 0 {
            self.weight = weight
        } else {
            self.weight = nil
        }
    }
}

struct WeekPayload: Codable, Equatable {
    var week: Int?
    var currentWeek: Int?
    var timing: String?
    var content: WeekNote?
    var size: WeekSize?

    init(week: Int?, currentWeek: Int?, timing: String?, content: WeekNote?, size: WeekSize?) {
        self.week = week
        self.currentWeek = currentWeek
        self.timing = timing
        self.content = content
        self.size = size
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        week = try container.decodeIfPresent(Int.self, forKey: .week)
        currentWeek = try container.decodeIfPresent(Int.self, forKey: .currentWeek)
        timing = try container.decodeIfPresent(String.self, forKey: .timing)
        content = try container.decodeIfPresent(WeekNote.self, forKey: .content)
        size = try? container.decode(WeekSize.self, forKey: .size)
    }
}

struct DailyItem: Decodable, Equatable {
    var id: String?
    var title: String?
    var summary: String?
}

struct DailyPage: Decodable {
    var date: String?
    var item: DailyItem?
}

struct SpiritVerseCard: Codable, Equatable {
    var arabicText: String?
    var translationText: String?
    var chapterName: String?
    var verseNumber: Int?
}

struct SpiritSource: Codable, Equatable {
    var title: String?
    var url: String?
    var organization: String?
}

struct SpiritHadithLink: Codable, Equatable {
    var id: String
    var title: String
    var collection: String?
    var hadithNumber: String?
}

struct SpiritCard: Codable, Equatable {
    var id: String
    var title: String
    var summary: String? = nil
    var body: String? = nil
    var type: String? = nil
    var arabicText: String? = nil
    var transliteration: String? = nil
    var mealSource: String? = nil
    var surahName: String? = nil
    var surahNumber: Int? = nil
    var ayahNumber: Int? = nil
    var quranVerse: SpiritVerseCard? = nil
    var sources: [SpiritSource]? = nil
    var relatedHadiths: [SpiritHadithLink]? = nil
}

struct JourneyPage: Codable, Equatable {
    var date: String
    var week: Int? = nil
    var intention: SpiritCard? = nil
    var prayer: SpiritCard? = nil
    var reading: SpiritCard? = nil
    var reflection: SpiritCard? = nil
    var dhikr: SpiritCard? = nil
    var babyPrompt: SpiritCard? = nil
    var babyNote: String? = nil
}

struct JournalCard: Decodable, Equatable {
    var id: String
    var title: String?
    var displayTitle: String?
    var preview: String?
}

struct JournalPage: Decodable {
    var items: [JournalCard]
}

struct HomeBoard: Equatable {
    var week: Int? = nil
    var day: Int? = nil
    var trimester: Int? = nil
    var startDate: String? = nil
    var dueDate: String? = nil
    var daysRemaining: Int? = nil
    var babyName: String? = nil
    var message: String? = nil
    var status: String? = nil
    var birthDate: String? = nil
    var development: String
    var developmentFailed = false
    var dailyTitle: String
    var dailySummary: String
    var dailyFailed = false
    var intentionTitle: String
    var intentionFailed = false
    var spiritEnabled = true
    var growthEnabled = true
    var journalTitle: String? = nil
    var journalPreview: String? = nil
    var journalFailed = false
    var weekPage: WeekPayload? = nil
    var journey: JourneyPage? = nil
}

enum HomeCopy {
    static let missingDevelopment = L10n.homemodelsBuHaftayaAitGelisimBilgisiSuAndaBulunmuyor
    static let missingDaily = L10n.homemodelsBugunIcinYayimlanmisBirGunlukIcerikYok
    static let missingIntention = L10n.homemodelsBugunIcinYayimlanmisBirNiyetYok
    static let missingPregnancy = L10n.homemodelsHaftaGunVeTahminiDogumTarihiBuradaGorunecek
    static let sizeDisclaimer = L10n.homemodelsDegerlerOrtalamaVeTemsilidirBenzetmeTibbiOlcumVeya

    static func gestationShare(week: Int, day: Int) -> Double {
        let totalDays = week * 7 + day
        if totalDays <= 0 { return 0 }
        if totalDays >= 280 { return 1 }
        return Double(totalDays) / 280
    }

    static func weekLine(week: Int?, day: Int?) -> String? {
        guard let week, let day else { return nil }
        return L10n.homemodelsHaftaGun(String(describing: week), String(describing: day))
    }

    /// Dört kutu yan yana okunmuyorsa (dar ekran veya büyük yazı) ikili ızgaraya iner.
    static func actionColumns(width: CGFloat, textScale: CGFloat, count: Int) -> Int {
        let wanted = min(max(count, 1), 4)
        return width / textScale / CGFloat(wanted) >= 76 ? wanted : min(2, wanted)
    }

    static func articles(_ cards: [GuideCard]) -> [GuideCard] {
        Array(cards.filter { $0.slug.nilIfEmpty != nil && $0.titleTr.nilIfEmpty != nil }.prefix(3))
    }

    static func dueDate(_ iso: String?) -> String? {
        guard let iso, !iso.isEmpty else { return nil }
        let parts = iso.split(separator: "-")
        guard parts.count == 3, let day = Int(parts[2]), let month = Int(parts[1]), let year = Int(parts[0]),
              (1...12).contains(month) else { return iso }
        return L10n.homeviewFormattedValue974b44(String(day), months[month - 1], String(year))
    }

    private static var months: [String] {
        [L10n.homeviewOcak, L10n.homeviewSubat, L10n.homeviewMart, L10n.homeviewNisan, L10n.homeviewMayis, L10n.homeviewHaziran, L10n.homeviewTemmuz, L10n.homeviewAgustos, L10n.homeviewEylul, L10n.homeviewEkim, L10n.homeviewKasim, L10n.homeviewAralik]
    }

    static func dueLine(_ iso: String?) -> String? {
        guard let iso, !iso.isEmpty else { return nil }
        let parts = iso.split(separator: "-")
        guard parts.count == 3, let day = Int(parts[2]), let month = Int(parts[1]), let year = Int(parts[0]),
              (1...12).contains(month) else {
            return L10n.homemodelsTahminiDogum(String(describing: iso))
        }
        return L10n.homemodelsTahminiDogumb245ae(String(describing: day), String(describing: months[month - 1]), String(describing: year))
    }

    static func greeting(now: Date = Date()) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul") ?? .current
        let hour = calendar.component(.hour, from: now)
        switch hour {
        case 5..<12: return L10n.homemodelsGunaydin
        case 12..<18: return L10n.homemodelsIyiGunler
        case 18..<22: return L10n.homemodelsIyiAksamlar
        default: return L10n.homemodelsIyiGeceler
        }
    }
}

struct JourneyCacheKey: Equatable {
    var userId: String
    var day: String
}

final class JourneyDayCache: @unchecked Sendable {
    private let lock = NSLock()
    private let defaults: UserDefaults?
    private var key: JourneyCacheKey?
    private var page: JourneyPage?
    private var flight: (JourneyCacheKey, UUID, Task<JourneyPage, Error>)?

    init(defaults: UserDefaults? = nil) {
        self.defaults = defaults
    }

    func read(userId: String, day: String) -> JourneyPage? {
        lock.lock()
        defer { lock.unlock() }
        guard key == JourneyCacheKey(userId: userId, day: day) else { return nil }
        return page
    }

    func write(userId: String, day: String, page: JourneyPage) {
        lock.lock()
        defer { lock.unlock() }
        key = JourneyCacheKey(userId: userId, day: day)
        self.page = page
    }

    func replace(userId: String, day: String, page: JourneyPage) {
        write(userId: userId, day: day, page: page)
        storeDisk(userId: userId, day: day, page: page)
    }

    func clear(userId: String) {
        lock.lock()
        if key?.userId == userId {
            key = nil
            page = nil
            flight = nil
        }
        let store = defaults
        lock.unlock()
        guard let store, !userId.isEmpty else { return }
        let prefix = "yonababy.journey.\(userId)."
        for name in store.dictionaryRepresentation().keys where name.hasPrefix(prefix) {
            store.removeObject(forKey: name)
        }
        APITrace.event("journey cache cleared")
    }

    func load(userId: String, day: String, fetch: @escaping @Sendable () async throws -> JourneyPage) async throws -> JourneyPage {
        let wanted = JourneyCacheKey(userId: userId, day: day)
        switch start(wanted, fetch: fetch) {
        case .cached(let page):
            return page
        case .joined(let task):
            return try await task.value
        case .owner(let id, let task):
            do {
                let page = try await task.value
                finish(id)
                return page
            } catch {
                finish(id)
                throw error
            }
        }
    }

    private enum Start {
        case cached(JourneyPage)
        case joined(Task<JourneyPage, Error>)
        case owner(UUID, Task<JourneyPage, Error>)
    }

    private func start(_ wanted: JourneyCacheKey, fetch: @escaping @Sendable () async throws -> JourneyPage) -> Start {
        lock.lock()
        defer { lock.unlock() }
        if key == wanted, let page, hasCard(page) {
            APITrace.event("journey cache hit memory day=\(wanted.day)")
            return .cached(page)
        }
        if let stored = diskPage(userId: wanted.userId, day: wanted.day), hasCard(stored) {
            key = wanted
            page = stored
            APITrace.event("journey cache hit disk day=\(wanted.day)")
            return .cached(stored)
        }
        APITrace.event("journey cache miss day=\(wanted.day)")
        if let flight, flight.0 == wanted {
            return .joined(flight.2)
        }
        let id = UUID()
        let task = Task {
            let loaded = try await fetch()
            if self.keepsStored(userId: wanted.userId, day: wanted.day, incoming: loaded),
               let kept = self.diskPage(userId: wanted.userId, day: wanted.day) {
                self.write(userId: wanted.userId, day: wanted.day, page: kept)
                APITrace.event("journey cache kept day=\(wanted.day)")
                return kept
            }
            guard self.hasCard(loaded) else {
                APITrace.event("journey empty not stored day=\(wanted.day)")
                return loaded
            }
            self.write(userId: wanted.userId, day: wanted.day, page: loaded)
            self.storeDisk(userId: wanted.userId, day: wanted.day, page: loaded)
            APITrace.event("journey stored day=\(wanted.day)")
            return loaded
        }
        flight = (wanted, id, task)
        return .owner(id, task)
    }

    private func diskPage(userId: String, day: String) -> JourneyPage? {
        guard let defaults, !userId.isEmpty, let data = defaults.data(forKey: diskKey(userId, day)) else { return nil }
        return try? JSONDecoder().decode(StoredJourney.self, from: data).page
    }

    private func keepsStored(userId: String, day: String, incoming: JourneyPage) -> Bool {
        guard !hasCard(incoming), let existing = diskPage(userId: userId, day: day) else { return false }
        return hasCard(existing)
    }

    private func hasCard(_ page: JourneyPage) -> Bool {
        page.intention != nil || page.prayer != nil || page.reading != nil
            || page.reflection != nil || page.dhikr != nil || page.babyPrompt != nil
            || page.babyNote?.isEmpty == false
    }

    private func storeDisk(userId: String, day: String, page: JourneyPage) {
        guard let defaults, !userId.isEmpty, hasCard(page), let data = try? JSONEncoder().encode(StoredJourney(page: page)) else { return }
        defaults.set(data, forKey: diskKey(userId, day))
    }

    private func diskKey(_ userId: String, _ day: String) -> String {
        "yonababy.journey.\(userId).\(day)"
    }

    private func finish(_ id: UUID) {
        lock.lock()
        defer { lock.unlock() }
        if flight?.1 == id {
            flight = nil
        }
    }
}

private struct StoredJourney: Codable {
    var page: JourneyPage
}

struct EmptyJSON: Encodable {}

struct LoginBody: Encodable {
    var email: String
    var password: String
}

struct PregnancyBody: Encodable {
    var kind: String
    var date: String
}

struct BirthBody: Encodable {
    var birthDate: String
    var babyName: String?

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(birthDate, forKey: .birthDate)
        if let babyName {
            try container.encode(babyName, forKey: .babyName)
        } else {
            try container.encodeNil(forKey: .babyName)
        }
    }

    private enum CodingKeys: String, CodingKey {
        case birthDate, babyName
    }
}
