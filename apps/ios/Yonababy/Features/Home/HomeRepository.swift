import Foundation

protocol HomeRepositoryProtocol: Sendable {
    func pregnancy() async throws -> PregnancyProfile?
    func savePregnancy(kind: String, date: String) async throws -> PregnancyProfile
    func recordBirth(birthDate: String, babyName: String?) async throws -> PregnancyProfile
    func correctBirth(birthDate: String, babyName: String?) async throws -> PregnancyProfile
    func undoBirth() async throws -> PregnancyProfile
    func week(_ number: Int) async throws -> WeekPayload
    func load(userId: String, now: Date) async throws -> HomeBoard
    func cachedWeek(userId: String, week: Int) -> WeekPayload?
    func storeWeek(_ page: WeekPayload, userId: String)
}

extension HomeRepositoryProtocol {
    func load(userId: String) async throws -> HomeBoard {
        try await load(userId: userId, now: Date())
    }

    func cachedWeek(userId: String, week: Int) -> WeekPayload? { nil }

    func storeWeek(_ page: WeekPayload, userId: String) {}
}

struct HomeRepository: HomeRepositoryProtocol, Sendable {
    var api: APIClient
    var journeyCache: JourneyDayCache
    var weekPages = WeekPageStore()

    func pregnancy() async throws -> PregnancyProfile? {
        try await api.getIfPresent(Endpoint.pregnancy)
    }

    func savePregnancy(kind: String, date: String) async throws -> PregnancyProfile {
        try await api.post(Endpoint.pregnancy, body: PregnancyBody(kind: kind, date: date))
    }

    func recordBirth(birthDate: String, babyName: String?) async throws -> PregnancyProfile {
        try await api.post(Endpoint.pregnancyBirth, body: BirthBody(birthDate: birthDate, babyName: babyName))
    }

    func correctBirth(birthDate: String, babyName: String?) async throws -> PregnancyProfile {
        try await api.patch(Endpoint.pregnancyBirth, body: BirthBody(birthDate: birthDate, babyName: babyName))
    }

    func undoBirth() async throws -> PregnancyProfile {
        try await api.post(Endpoint.pregnancyBirthUndo, body: EmptyJSON())
    }

    func week(_ number: Int) async throws -> WeekPayload {
        var page: WeekPayload = try await api.get(Endpoint.week(number))
        if page.week == nil {
            page.week = number
        }
        return page
    }

    func cachedWeek(userId: String, week: Int) -> WeekPayload? {
        weekPages.read(userId: userId, week: week)
    }

    func storeWeek(_ page: WeekPayload, userId: String) {
        guard let week = page.week else { return }
        weekPages.write(userId: userId, week: week, page: page)
    }

    func load(userId: String, now: Date = Date()) async throws -> HomeBoard {
        let profile: PregnancyProfile? = try await api.getIfPresent(Endpoint.pregnancy)
        let preferences = await readPreferences()
        let daily = await readDaily()
        let journal = await readJournal()
        let journey = await readJourney(userId: userId, now: now)
        let growth = preferences.growth != false
        let spirit = preferences.spirit != false
        var development = ""
        var developmentFailed = false
        var weekPage: WeekPayload?
        if growth, let number = profile?.week {
            do {
                let page = try await week(number)
                storeWeek(page, userId: userId)
                weekPage = page
                development = page.content?.babyDevelopment?.nilIfEmpty
                    ?? page.content?.summary?.nilIfEmpty
                    ?? ""
            } catch {
                developmentFailed = true
            }
        }
        let entry = journal.entry
        let born = profile?.isBorn == true
        return HomeBoard(
            week: born ? nil : profile?.week,
            day: born ? nil : profile?.day,
            trimester: born ? nil : profile?.trimester,
            startDate: profile?.startDate,
            dueDate: profile?.dueDate,
            daysRemaining: born ? nil : profile?.daysRemaining,
            babyName: profile?.babyName,
            message: profile?.message,
            status: profile?.status,
            birthDate: profile?.birthDate,
            development: development,
            developmentFailed: developmentFailed,
            dailyTitle: daily.title,
            dailySummary: daily.summary,
            dailyFailed: daily.failed,
            intentionTitle: journey.title,
            intentionFailed: journey.failed,
            spiritEnabled: spirit,
            growthEnabled: growth,
            journalTitle: entry?.displayTitle?.nilIfEmpty ?? entry?.title?.nilIfEmpty,
            journalPreview: entry?.preview?.nilIfEmpty,
            journalFailed: journal.failed,
            weekPage: weekPage,
            journey: spirit ? journey.page : nil
        )
    }

    private func readPreferences() async -> ContentPreferences {
        (try? await api.get(Endpoint.preferences)) ?? ContentPreferences(growth: true, spirit: true)
    }

    private func readDaily() async -> (title: String, summary: String, failed: Bool) {
        do {
            let page: DailyPage = try await api.get(Endpoint.daily)
            return (page.item?.title?.nilIfEmpty ?? HomeCopy.missingDaily, page.item?.summary ?? "", false)
        } catch {
            return ("", "", true)
        }
    }

    private func readJournal() async -> (entry: JournalCard?, failed: Bool) {
        do {
            let page: JournalPage = try await api.get(Endpoint.journalLatest)
            return (page.items.first, false)
        } catch {
            return (nil, true)
        }
    }

    private func readJourney(userId: String, now: Date) async -> (title: String, failed: Bool, page: JourneyPage?) {
        let day = IstanbulDay.key(for: now)
        let api = self.api
        do {
            let loaded = try await journeyCache.load(userId: userId, day: day) {
                try await api.get(Endpoint.journey)
            }
            return (loaded.intention?.title.nilIfEmpty ?? HomeCopy.missingIntention, false, loaded)
        } catch {
            return ("", true, nil)
        }
    }
}

extension String {
    var nilIfEmpty: String? {
        let trimmed = trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.isEmpty ? nil : trimmed
    }
}

struct AuthRepository: Sendable {
    var api: APIClient

    func guest() async throws -> Session {
        let body: AuthBody = try await api.post(Endpoint.guest, body: EmptyJSON())
        guard let session = Session.make(body) else {
            throw APIFailure(status: nil, message: L10n.homerepositoryOturumOkunamadi)
        }
        return session
    }

    func login(email: String, password: String) async throws -> Session {
        let body: AuthBody = try await api.post(
            Endpoint.login,
            body: LoginBody(email: email, password: password)
        )
        guard let session = Session.make(body) else {
            throw APIFailure(status: nil, message: L10n.homerepositoryOturumOkunamadi)
        }
        return session
    }

    func register(email: String, password: String, displayName: String) async throws -> Session {
        try await session(Endpoint.register, RegisterBody(email: email, password: password, displayName: displayName))
    }

    func refresh(refreshToken: String) async throws -> Session {
        try await session(Endpoint.refresh, RefreshBody(refreshToken: refreshToken))
    }

    func firebase(idToken: String, displayName: String?) async throws -> Session {
        try await session(Endpoint.firebase, FirebaseBody(idToken: idToken, displayName: displayName))
    }

    func upgradeGuest(idToken: String, displayName: String) async throws -> Session {
        try await session(
            Endpoint.upgradeGuest,
            UpgradeGuestFirebaseBody(method: "firebase", idToken: idToken, displayName: displayName)
        )
    }

    func requestPasswordReset(email: String) async throws -> String {
        let body: MessageBody = try await api.post(Endpoint.passwordResetRequest, body: EmailBody(email: email))
        return body.message?.nilIfEmpty ?? L10n.homerepositoryEPostaAdresinKayitliysaSifirlamaKoduGonderilir
    }

    func confirmPasswordReset(token: String, password: String) async throws {
        try await api.postEmpty(Endpoint.passwordResetConfirm, body: ResetConfirmBody(token: token, password: password))
    }

    func logout(refreshToken: String) async throws {
        try await api.postEmpty(Endpoint.logout, body: RefreshBody(refreshToken: refreshToken))
    }

    func changePassword(currentPassword: String, password: String) async throws -> Session {
        try await session(Endpoint.passwordChange, PasswordChangeBody(currentPassword: currentPassword, password: password))
    }

    func linkFirebase(idToken: String) async throws -> Session {
        try await session(Endpoint.linkFirebase, FirebaseBody(idToken: idToken, displayName: nil))
    }

    private func session(_ path: String, _ body: some Encodable) async throws -> Session {
        let response: AuthBody = try await api.post(path, body: body)
        guard let session = Session.make(response) else {
            throw APIFailure(status: nil, message: L10n.homerepositoryOturumOkunamadi)
        }
        return session
    }
}

struct RegisterBody: Encodable {
    var email: String
    var password: String
    var displayName: String
}

struct FirebaseBody: Encodable {
    var idToken: String
    var displayName: String?
}

struct UpgradeGuestFirebaseBody: Encodable {
    var method: String
    var idToken: String
    var displayName: String
}

struct EmailBody: Encodable {
    var email: String
}

struct ResetConfirmBody: Encodable {
    var token: String
    var password: String
}

struct MessageBody: Decodable {
    var message: String?
}

struct RefreshBody: Encodable {
    var refreshToken: String
}

struct StoredWeekPage: Codable {
    var version: Int
    var page: WeekPayload
}

final class WeekPageStore: @unchecked Sendable {
    static let version = 2
    private let defaults: UserDefaults

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    func read(userId: String, week: Int) -> WeekPayload? {
        guard !userId.isEmpty, let data = defaults.data(forKey: key(userId, week)) else { return nil }
        guard let stored = try? JSONDecoder().decode(StoredWeekPage.self, from: data), stored.version == Self.version else {
            return nil
        }
        return stored.page
    }

    func write(userId: String, week: Int, page: WeekPayload) {
        guard !userId.isEmpty, let data = try? JSONEncoder().encode(StoredWeekPage(version: Self.version, page: page)) else { return }
        defaults.set(data, forKey: key(userId, week))
    }

    func key(_ userId: String, _ week: Int) -> String {
        "yonababy.week.\(userId).\(week)"
    }
}
