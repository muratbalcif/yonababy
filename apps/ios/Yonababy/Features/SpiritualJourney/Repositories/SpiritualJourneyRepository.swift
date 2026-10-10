import Foundation

protocol SpiritualJourneyRepositoryProtocol: Sendable {
    func journey(userId: String, now: Date) async throws -> JourneyPage
    func refresh(userId: String, role: String, exclude: String) async throws -> SpiritCard?
    func favorites() async throws -> [SpiritCard]
    func remember(userId: String, page: JourneyPage, now: Date)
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
        return try await journeyCache.load(userId: userId, day: day) {
            try await api.get(Endpoint.journey)
        }
    }

    func refresh(userId: String, role: String, exclude: String) async throws -> SpiritCard? {
        let loaded: JourneyRefresh = try await api.get(Endpoint.journeyRefresh(role: role, exclude: exclude))
        return loaded.item
    }

    func favorites() async throws -> [SpiritCard] {
        let loaded: SpiritFavoriteList = try await api.get(Endpoint.contentFavorites)
        return loaded.items
    }

    func remember(userId: String, page: JourneyPage, now: Date) {
        journeyCache.write(userId: userId, day: IstanbulDay.key(for: now), page: page)
    }
}
