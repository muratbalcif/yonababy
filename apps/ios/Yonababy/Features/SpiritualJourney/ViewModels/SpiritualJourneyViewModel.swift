import Foundation
import Observation

@MainActor
@Observable
final class SpiritualJourneyViewModel {
    private let journey: any SpiritualJourneyRepositoryProtocol
    private var generation = 0
    private var userId: String?
    private var day: String?

    var page: JourneyPage?
    var busy = false
    var notice: String?

    init(journey: any SpiritualJourneyRepositoryProtocol) {
        self.journey = journey
    }

    var weekLine: String? {
        SpiritualJourneyCopy.weekLine(page?.week)
    }

    var stops: [SpiritStop] {
        guard let page else { return [] }
        return SpiritualJourneyCopy.stops(from: page)
    }

    func load(userId: String, now: Date = Date()) async {
        let day = IstanbulDay.key(for: now)
        if self.userId != userId || self.day != day {
            page = nil
            notice = nil
            self.userId = userId
            self.day = day
        }
        guard page == nil, !busy else { return }
        generation += 1
        let ticket = generation
        busy = true
        notice = nil
        defer {
            if ticket == generation {
                busy = false
            }
        }
        do {
            let next = try await journey.journey(userId: userId, now: now)
            guard ticket == generation, self.userId == userId, self.day == day else { return }
            page = next
        } catch is CancellationError {
            return
        } catch let failure as APIFailure {
            guard ticket == generation, self.userId == userId, self.day == day else { return }
            notice = failure.message
        } catch {
            guard ticket == generation, self.userId == userId, self.day == day else { return }
            notice = SpiritualJourneyCopy.failed
        }
    }

    func retry(userId: String, now: Date = Date()) async {
        guard !busy else { return }
        page = nil
        notice = nil
        await load(userId: userId, now: now)
    }

    func reset() {
        generation += 1
        page = nil
        notice = nil
        busy = false
        userId = nil
        day = nil
    }
}
