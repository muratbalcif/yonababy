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

struct SpiritVerseCard: Decodable, Equatable {
    var arabicText: String?
    var translationText: String?
    var chapterName: String?
    var verseNumber: Int?
}

struct SpiritCard: Decodable, Equatable {
    var id: String
    var title: String
    var summary: String? = nil
    var body: String? = nil
    var type: String? = nil
    var arabicText: String? = nil
    var quranVerse: SpiritVerseCard? = nil
}

struct JourneyPage: Decodable, Equatable {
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
    static let missingDevelopment = "Bu haftaya ait gelişim bilgisi şu anda bulunmuyor."
    static let missingDaily = "Bugün için yayımlanmış bir günlük içerik yok."
    static let missingIntention = "Bugün için yayımlanmış bir niyet yok."
    static let missingPregnancy = "Hafta, gün ve tahmini doğum tarihi burada görünecek."
    static let sizeDisclaimer = "Değerler ortalama ve temsilidir. Benzetme tıbbi ölçüm veya gelişim değerlendirmesi değildir."

    static func gestationShare(week: Int, day: Int) -> Double {
        let totalDays = week * 7 + day
        if totalDays <= 0 { return 0 }
        if totalDays >= 280 { return 1 }
        return Double(totalDays) / 280
    }

    static func weekLine(week: Int?, day: Int?) -> String? {
        guard let week, let day else { return nil }
        return "\(week). hafta, \(day). gün"
    }

    static func dueLine(_ iso: String?) -> String? {
        guard let iso, !iso.isEmpty else { return nil }
        let parts = iso.split(separator: "-")
        guard parts.count == 3, let day = Int(parts[2]), let month = Int(parts[1]), let year = Int(parts[0]),
              (1...12).contains(month) else {
            return "Tahmini doğum \(iso)"
        }
        let names = ["Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"]
        return "Tahmini doğum \(day) \(names[month - 1]) \(year)"
    }

    static func greeting(now: Date = Date()) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul") ?? .current
        let hour = calendar.component(.hour, from: now)
        switch hour {
        case 5..<12: return "Günaydın"
        case 12..<18: return "İyi günler"
        case 18..<22: return "İyi akşamlar"
        default: return "İyi geceler"
        }
    }
}

struct JourneyCacheKey: Equatable {
    var userId: String
    var day: String
}

final class JourneyDayCache: @unchecked Sendable {
    private let lock = NSLock()
    private var key: JourneyCacheKey?
    private var page: JourneyPage?
    private var flight: (JourneyCacheKey, UUID, Task<JourneyPage, Error>)?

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
        if key == wanted, let page {
            return .cached(page)
        }
        if let flight, flight.0 == wanted {
            return .joined(flight.2)
        }
        let id = UUID()
        let task = Task {
            let loaded = try await fetch()
            self.write(userId: wanted.userId, day: wanted.day, page: loaded)
            return loaded
        }
        flight = (wanted, id, task)
        return .owner(id, task)
    }

    private func finish(_ id: UUID) {
        lock.lock()
        defer { lock.unlock() }
        if flight?.1 == id {
            flight = nil
        }
    }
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
