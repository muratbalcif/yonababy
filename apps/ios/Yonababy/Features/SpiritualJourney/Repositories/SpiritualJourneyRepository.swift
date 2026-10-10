import Foundation

protocol SpiritualJourneyRepositoryProtocol: Sendable {
    func journey(userId: String, now: Date) async throws -> JourneyPage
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
}
