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
    private var favoritesLoaded = false
    var detail: SpiritCard?
    var detailBusy = false
    var detailNotice: String?
    private var shown: [String: [String]] = [:]
    private var detailTicket = 0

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
            favoritesLoaded = false
            self.userId = userId
            self.day = day
        }
        if Self.hasContent(page) || busy { return }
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
            APITrace.event("spirit state day=\(day) stops=\(stops.filter { !$0.empty }.count)")
            await refreshSaved()
        } catch is CancellationError {
            return
        } catch let failure as APIFailure {
            guard ticket == generation, self.userId == userId, self.day == day else { return }
            notice = Self.notice(failure)
            APITrace.event("spirit state failed status=\(failure.status.map(String.init) ?? "none")")
        } catch is URLError {
            guard ticket == generation, self.userId == userId, self.day == day else { return }
            notice = SpiritualJourneyCopy.offline
            APITrace.event("spirit state offline")
        } catch {
            guard ticket == generation, self.userId == userId, self.day == day else { return }
            notice = SpiritualJourneyCopy.failed
            APITrace.event("spirit state failed")
        }
    }

    private static func notice(_ failure: APIFailure) -> String {
        if failure.message == SpiritualJourneyCopy.decode { return failure.message }
        if failure.status == nil { return SpiritualJourneyCopy.offline }
        return failure.message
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
        guard let current = Self.card(page, role)?.id, !current.isEmpty else { return }
        let exclude = Self.exclude(shown[role] ?? [], current)
        refreshing.insert(role)
        refreshNotice = nil
        defer { refreshing.remove(role) }
        do {
            let item = try await journey.refresh(userId: userId, role: role, exclude: exclude.joined(separator: ","))
            guard self.userId == owner, self.day == day, var latest = page else { return }
            guard Self.card(latest, role)?.id == current else { return }
            guard let item, item.id != current else {
                refreshNotice = L10n.spiritualjourneyviewmodelYeniIcerikAlinamadi
                APITrace.event("journey refresh role=\(role) empty")
                return
            }
            shown[role] = exclude
            latest = Self.replace(latest, role, item)
            page = latest
            journey.remember(userId: owner, page: latest, now: now)
            APITrace.event("journey refresh role=\(role) replaced")
        } catch is CancellationError {
            return
        } catch let failure as APIFailure {
            guard self.userId == owner, self.day == day else { return }
            refreshNotice = failure.message
            let status = failure.status.map(String.init) ?? "none"
            APITrace.event("journey refresh role=\(role) status=\(status) code=\(failure.code ?? "none")")
        } catch is URLError {
            guard self.userId == owner, self.day == day else { return }
            refreshNotice = SpiritualJourneyCopy.offline
            APITrace.event("journey refresh role=\(role) offline")
        } catch {
            guard self.userId == owner, self.day == day else { return }
            refreshNotice = L10n.spiritualjourneyviewmodelYeniIcerikAlinamadi
            APITrace.event("journey refresh role=\(role) failed")
        }
    }

    func toggleFavorite(_ id: String) async {
        let saved = savedIds.contains(id)
        let previousIds = savedIds
        let previousFavorites = favorites
        savedIds = saved ? savedIds.subtracting([id]) : savedIds.union([id])
        if saved {
            favorites = favorites.filter { $0.id != id }
        } else if !favorites.contains(where: { $0.id == id }), let card = knownCard(id) {
            favorites.insert(card, at: 0)
        }
        do {
            try await journey.setFavorite(id: id, saved: !saved)
            favoritesNotice = nil
        } catch is CancellationError {
            savedIds = previousIds
            favorites = previousFavorites
        } catch let failure as APIFailure {
            savedIds = previousIds
            favorites = previousFavorites
            favoritesNotice = failure.message
        } catch {
            savedIds = previousIds
            favorites = previousFavorites
            favoritesNotice = L10n.spiritualjourneyviewmodelFavoriKaydedilemedi
        }
    }

    private func knownCard(_ id: String) -> SpiritCard? {
        if detail?.id == id { return detail }
        return [page?.intention, page?.prayer, page?.reading, page?.reflection, page?.dhikr, page?.babyPrompt]
            .compactMap { $0 }
            .first { $0.id == id }
    }

    private func refreshSaved() async {
        do {
            let items = try await journey.favorites()
            favorites = items
            savedIds = Set(items.map(\.id))
            favoritesLoaded = true
        } catch {
            return
        }
    }

    func loadContent(_ id: String) async {
        let trimmed = id.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        detailTicket += 1
        let ticket = detailTicket
        detailBusy = true
        detailNotice = nil
        let known = loadedCard(trimmed)
        if detail?.id != trimmed {
            detail = known
        }
        defer {
            if ticket == detailTicket {
                detailBusy = false
            }
        }
        do {
            let item = try await journey.content(id: trimmed)
            guard ticket == detailTicket else { return }
            if let item {
                detail = item
                detailNotice = nil
                APITrace.event("spirit detail id=\(trimmed) result=ok")
            } else if known != nil {
                detail = known
                detailNotice = nil
                APITrace.event("spirit detail id=\(trimmed) result=journey")
            } else {
                detail = nil
                detailNotice = L10n.spiritualjourneyviewmodelIcerikYok
                APITrace.event("spirit detail id=\(trimmed) result=missing")
            }
        } catch is CancellationError {
            return
        } catch let failure as APIFailure {
            guard ticket == detailTicket else { return }
            if let known {
                detail = known
                detailNotice = nil
                APITrace.event("spirit detail id=\(trimmed) result=journey")
            } else {
                detail = nil
                detailNotice = failure.message
            }
            let status = failure.status.map(String.init) ?? "none"
            APITrace.event("spirit detail id=\(trimmed) result=http status=\(status) code=\(failure.code ?? "none")")
        } catch is URLError {
            guard ticket == detailTicket else { return }
            if let known {
                detail = known
                detailNotice = nil
                APITrace.event("spirit detail id=\(trimmed) result=journey")
            } else {
                detail = nil
                detailNotice = SpiritualJourneyCopy.offline
                APITrace.event("spirit detail id=\(trimmed) result=offline")
            }
        } catch {
            guard ticket == detailTicket else { return }
            if let known = loadedCard(trimmed) {
                detail = known
                detailNotice = nil
                APITrace.event("spirit detail id=\(trimmed) result=journey")
            } else {
                detail = nil
                detailNotice = SpiritualJourneyCopy.failed
                APITrace.event("spirit detail id=\(trimmed) result=failed")
            }
        }
    }

    func openFavorites() async {
        favoritesOpen = true
        guard !favoritesLoaded, !favoritesBusy else { return }
        await fetchFavorites()
    }

    func reloadFavorites() async {
        favoritesLoaded = false
        favoritesNotice = nil
        favoritesOpen = true
        await fetchFavorites()
    }

    private func fetchFavorites() async {
        favoritesBusy = true
        defer { favoritesBusy = false }
        do {
            let items = try await journey.favorites()
            favorites = items
            savedIds = Set(items.map(\.id))
            favoritesLoaded = true
            favoritesNotice = nil
        } catch is CancellationError {
            return
        } catch let failure as APIFailure {
            favoritesNotice = failure.message
        } catch {
            favoritesNotice = L10n.spiritualjourneyviewmodelFavorilerAlinamadi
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
        favoritesLoaded = false
        savedIds = []
        detail = nil
        detailBusy = false
        detailNotice = nil
        detailTicket += 1
        shown = [:]
        busy = false
        userId = nil
        day = nil
    }

    private func loadedCard(_ id: String) -> SpiritCard? {
        [page?.intention, page?.prayer, page?.reading, page?.reflection, page?.dhikr, page?.babyPrompt]
            .compactMap { $0 }
            .first { $0.id == id }
    }

    private static func hasContent(_ page: JourneyPage?) -> Bool {
        guard let page else { return false }
        return page.intention != nil || page.prayer != nil || page.reading != nil
            || page.reflection != nil || page.dhikr != nil || page.babyPrompt != nil
            || page.babyNote?.isEmpty == false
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
