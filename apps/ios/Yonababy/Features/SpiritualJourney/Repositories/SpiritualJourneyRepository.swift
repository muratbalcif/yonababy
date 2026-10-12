import Foundation

protocol SpiritualJourneyRepositoryProtocol: Sendable {
    func journey(userId: String, now: Date) async throws -> JourneyPage
    func refresh(userId: String, role: String, exclude: String) async throws -> SpiritCard?
    func favorites() async throws -> [SpiritCard]
    func setFavorite(id: String, saved: Bool) async throws
    func history() async throws -> [SpiritCard]
    func themes() async throws -> [SpiritTheme]
    func content(id: String) async throws -> SpiritCard?
    func catalog() async throws -> [SpiritCard]
    func birthPreparation() async throws -> JourneyPage
    func remember(userId: String, page: JourneyPage, now: Date)
}

struct SpiritTheme: Decodable, Equatable {
    var slug: String
    var label: String
}

struct SpiritThemeList: Decodable {
    var items: [SpiritTheme]

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        items = try box.decodeIfPresent([SpiritTheme].self, forKey: .items) ?? []
    }

    private enum CodingKeys: String, CodingKey { case items }
}

struct SpiritCatalogList: Decodable {
    var items: [SpiritCard]

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        items = try box.decodeIfPresent([SpiritCard].self, forKey: .items) ?? []
    }

    private enum CodingKeys: String, CodingKey { case items }
}

struct SpiritFavoriteList: Decodable {
    var items: [SpiritCard]

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        items = try box.decodeIfPresent([SpiritCard].self, forKey: .items) ?? []
    }

    private enum CodingKeys: String, CodingKey {
        case items
    }
}

struct JourneyRefresh: Decodable {
    var item: SpiritCard?
}

struct SpiritualJourneyRepository: SpiritualJourneyRepositoryProtocol, Sendable {
    var api: APIClient
    var journeyCache: JourneyDayCache

    func journey(userId: String, now: Date) async throws -> JourneyPage {
        let day = IstanbulDay.key(for: now)
        let api = self.api
        do {
            let page = try await journeyCache.load(userId: userId, day: day) {
                try await api.get(Endpoint.journey)
            }
            APITrace.event("journey repository day=\(day) cards=\(Self.cardCount(page))")
            return page
        } catch {
            APITrace.event("journey repository failed day=\(day)")
            throw error
        }
    }

    private static func cardCount(_ page: JourneyPage) -> Int {
        [page.intention, page.prayer, page.reading, page.reflection, page.babyPrompt].compactMap { $0 }.count
    }

    func refresh(userId: String, role: String, exclude: String) async throws -> SpiritCard? {
        let loaded: JourneyRefresh = try await api.get(Endpoint.journeyRefresh(role: role, exclude: exclude))
        return loaded.item
    }

    func favorites() async throws -> [SpiritCard] {
        let loaded: SpiritFavoriteList = try await api.get(Endpoint.contentFavorites)
        return loaded.items
    }

    func setFavorite(id: String, saved: Bool) async throws {
        let path = Endpoint.contentFavorite(id)
        if saved {
            try await api.postEmpty(path, body: EmptyJSON())
        } else {
            try await api.delete(path)
        }
    }

    func history() async throws -> [SpiritCard] {
        let loaded: SpiritFavoriteList = try await api.get(Endpoint.contentHistory)
        return loaded.items
    }

    func themes() async throws -> [SpiritTheme] {
        let loaded: SpiritThemeList = try await api.get(Endpoint.contentThemes)
        return loaded.items
    }

    func content(id: String) async throws -> SpiritCard? {
        let loaded: SpiritCard? = try await api.getIfPresent(Endpoint.contentItem(id))
        return loaded
    }

    func catalog() async throws -> [SpiritCard] {
        let loaded: SpiritCatalogList = try await api.get(Endpoint.contentCatalog)
        return loaded.items
    }

    func birthPreparation() async throws -> JourneyPage {
        try await api.get(Endpoint.birthPreparation)
    }

    func remember(userId: String, page: JourneyPage, now: Date) {
        journeyCache.replace(userId: userId, day: IstanbulDay.key(for: now), page: page)
    }
}
