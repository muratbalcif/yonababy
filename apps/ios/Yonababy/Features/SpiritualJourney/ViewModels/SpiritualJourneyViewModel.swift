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
    var refreshNotice: String?
    var refreshing: Set<String> = []
    var favoritesOpen = false
    var favorites: [SpiritCard] = []
    var favoritesBusy = false
    var favoritesNotice: String?
    var savedIds: Set<String> = []
    private var shown: [String: [String]] = [:]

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
            refreshNotice = nil
            refreshing = []
            shown = [:]
            savedIds = []
            favorites = []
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
            await refreshSaved()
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

    func refresh(role: String, now: Date = Date()) async {
        guard ["intention", "prayer", "reading", "reflection"].contains(role) else { return }
        guard page != nil, let userId, !refreshing.contains(role) else { return }
        let owner = userId
        let day = self.day
        let current = Self.card(page, role)?.id
        let exclude = Self.exclude(shown[role] ?? [], current)
        refreshing.insert(role)
        refreshNotice = nil
        defer { refreshing.remove(role) }
        do {
            let item = try await journey.refresh(userId: userId, role: role, exclude: exclude.joined(separator: ","))
            guard self.userId == owner, self.day == day, var latest = page else { return }
            guard Self.card(latest, role)?.id == current else { return }
            guard let item, item.id != current else {
                refreshNotice = "Yeni içerik alınamadı."
                return
            }
            shown[role] = exclude
            latest = Self.replace(latest, role, item)
            page = latest
            journey.remember(userId: owner, page: latest, now: now)
        } catch is CancellationError {
            return
        } catch {
            guard self.userId == owner, self.day == day else { return }
            refreshNotice = "Yeni içerik alınamadı."
        }
    }

    func toggleFavorite(_ id: String) async {
        let saved = savedIds.contains(id)
        savedIds = saved ? savedIds.subtracting([id]) : savedIds.union([id])
        do {
            try await journey.setFavorite(id: id, saved: !saved)
            favoritesNotice = nil
        } catch is CancellationError {
            savedIds = saved ? savedIds.union([id]) : savedIds.subtracting([id])
        } catch let failure as APIFailure {
            savedIds = saved ? savedIds.union([id]) : savedIds.subtracting([id])
            favoritesNotice = failure.message
        } catch {
            savedIds = saved ? savedIds.union([id]) : savedIds.subtracting([id])
            favoritesNotice = "Favori kaydedilemedi."
        }
    }

    private func refreshSaved() async {
        do {
            let items = try await journey.favorites()
            favorites = items
            savedIds = Set(items.map(\.id))
        } catch {
            return
        }
    }

    func openFavorites() async {
        favoritesOpen = true
        favoritesBusy = true
        favoritesNotice = nil
        defer { favoritesBusy = false }
        do {
            favorites = try await journey.favorites()
        } catch is CancellationError {
            return
        } catch let failure as APIFailure {
            favoritesNotice = failure.message
        } catch {
            favoritesNotice = "Favoriler alınamadı."
        }
    }

    func reset() {
        generation += 1
        page = nil
        notice = nil
        refreshNotice = nil
        refreshing = []
        favoritesOpen = false
        favorites = []
        favoritesBusy = false
        favoritesNotice = nil
        savedIds = []
        shown = [:]
        busy = false
        userId = nil
        day = nil
    }

    private static func card(_ page: JourneyPage?, _ role: String) -> SpiritCard? {
        switch role {
        case "intention": page?.intention
        case "prayer": page?.prayer
        case "reading": page?.reading
        case "reflection": page?.reflection
        default: nil
        }
    }

    private static func replace(_ page: JourneyPage, _ role: String, _ item: SpiritCard) -> JourneyPage {
        var next = page
        switch role {
        case "intention": next.intention = item
        case "prayer": next.prayer = item
        case "reading": next.reading = item
        case "reflection": next.reflection = item
        default: break
        }
        return next
    }

    private static func exclude(_ shown: [String], _ current: String?) -> [String] {
        var ids = shown
        if let current, !current.isEmpty { ids.append(current) }
        var unique: [String] = []
        for id in ids where !unique.contains(id) { unique.append(id) }
        if unique.count > 12 { unique = Array(unique.suffix(12)) }
        return unique
    }
}
