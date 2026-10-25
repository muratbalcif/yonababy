import Foundation
import Observation

@MainActor
@Observable
final class BabyNameListViewModel {
    private let namesStore: any BabyNamesRepositoryProtocol

    var step = "intro"
    var currentName: String?
    var typed = ""
    var gender = "unknown"
    var traits: [BabyTrait] = []
    var selected: [String] = []
    var names: [BabyNameCard] = []
    var cursor: String?
    var hasMore = false
    var seed = ""
    var searchText = ""
    var loading = false
    var loadingMore = false
    var error: String?
    var notice: String?
    var chosen: String?
    var saved: PregnancyProfile?
    var detail: BabyNameDetailViewModel?

    private var generation = 0
    private var loadedQuery: String?

    init(names: any BabyNamesRepositoryProtocol) {
        self.namesStore = names
    }

    func open(currentName: String?) async {
        let clean = currentName?.nilIfEmpty
        self.currentName = clean
        step = "intro"
        chosen = nil
        saved = nil
        error = nil
        notice = nil
        detail = nil
        guard traits.isEmpty else { return }
        await loadTraits()
    }

    func type(_ value: String) {
        typed = String(value.prefix(40))
        error = nil
    }

    func selectGender(_ value: String) async {
        guard BabyNameRules.genders.contains(value), value != gender else { return }
        gender = value
        guard step == "results" else { return }
        await reload()
    }

    func toggle(_ key: String) {
        guard let next = BabyNameRules.toggle(selected, key: key) else { return }
        selected = next
        if next.count >= 3 {
            notice = nil
        }
    }

    func traitsStep() {
        step = "traits"
        error = nil
        notice = nil
    }

    func discover() async {
        guard !selected.isEmpty else {
            notice = BabyNameCopy.needTrait
            return
        }
        seed = BabyNameRules.seed()
        step = "results"
        loadedQuery = nil
        await reload()
    }

    func applySearch() async {
        guard step == "results" else { return }
        await reload()
    }

    func more() async {
        guard hasMore, !loading, !loadingMore, step == "results" else { return }
        generation += 1
        let ticket = generation
        let query = makeQuery(cursor: cursor)
        loadingMore = true
        error = nil
        defer { if ticket == generation { loadingMore = false } }
        do {
            let page = try await namesStore.names(query)
            guard ticket == generation else { return }
            let known = Set(names.map(\.id))
            names.append(contentsOf: page.items.filter { !known.contains($0.id) })
            cursor = page.nextCursor
            hasMore = page.hasMore
        } catch {
            guard ticket == generation else { return }
            self.error = BabyNameCopy.message(error)
        }
    }

    func show(_ card: BabyNameCard) {
        let detail = BabyNameDetailViewModel(card: card, names: namesStore)
        detail.onFavorite = { [weak self] id, favorite in
            self?.applyFavorite(id, favorite)
        }
        self.detail = detail
    }

    func closeDetail() {
        detail = nil
    }

    func favorite(_ id: String) async {
        guard let card = names.first(where: { $0.id == id }) else { return }
        do {
            let saved = try await namesStore.favorite(id: id, favorite: !card.favorited)
            applyFavorite(id, saved)
        } catch {
            self.error = BabyNameCopy.message(error)
        }
    }

    func saveTyped() async -> PregnancyProfile? {
        await save(typed)
    }

    func choose(_ name: String) async -> PregnancyProfile? {
        await save(name)
    }

    func retry() async {
        if traits.isEmpty {
            await loadTraits()
        }
        if step == "results" {
            loadedQuery = nil
            await reload()
        }
    }

    func back() -> Bool {
        if detail != nil {
            detail = nil
            return true
        }
        let previous: String
        switch step {
        case "chosen": previous = "results"
        case "results": previous = "traits"
        case "traits": previous = "intro"
        default: return false
        }
        step = previous
        error = nil
        notice = nil
        return true
    }

    func reset() {
        generation += 1
        step = "intro"
        currentName = nil
        typed = ""
        gender = "unknown"
        traits = []
        selected = []
        names = []
        cursor = nil
        hasMore = false
        seed = ""
        searchText = ""
        loading = false
        loadingMore = false
        error = nil
        notice = nil
        chosen = nil
        saved = nil
        detail = nil
        loadedQuery = nil
    }

    var emptyCopy: String {
        searchText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? BabyNameCopy.empty : BabyNameCopy.emptySearch
    }

    private func save(_ raw: String) async -> PregnancyProfile? {
        let clean = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard clean.count >= 2 else { return nil }
        generation += 1
        let ticket = generation
        loading = true
        error = nil
        defer { if ticket == generation { loading = false } }
        do {
            let profile = try await namesStore.save(name: clean)
            guard ticket == generation else { return nil }
            saved = profile
            chosen = profile.babyName
            currentName = profile.babyName
            step = "chosen"
            detail = nil
            return profile
        } catch {
            guard ticket == generation else { return nil }
            self.error = BabyNameCopy.message(error)
            return nil
        }
    }

    private func loadTraits() async {
        generation += 1
        let ticket = generation
        loading = true
        error = nil
        defer { if ticket == generation { loading = false } }
        do {
            let loaded = try await namesStore.traits()
            guard ticket == generation else { return }
            traits = loaded
        } catch {
            guard ticket == generation else { return }
            self.error = BabyNameCopy.message(error)
        }
    }

    private func reload() async {
        let query = makeQuery(cursor: nil)
        if loadedQuery == query.identity, error == nil {
            return
        }
        generation += 1
        let ticket = generation
        loading = true
        loadingMore = false
        error = nil
        names = []
        cursor = nil
        hasMore = false
        defer { if ticket == generation { loading = false } }
        do {
            let page = try await namesStore.names(query)
            guard ticket == generation else { return }
            var seen = Set<String>()
            names = page.items.filter { seen.insert($0.id).inserted }
            cursor = page.nextCursor
            hasMore = page.hasMore
            loadedQuery = query.identity
        } catch {
            guard ticket == generation else { return }
            names = []
            loadedQuery = nil
            self.error = BabyNameCopy.message(error)
        }
    }

    private func makeQuery(cursor: String?) -> BabyNameQuery {
        BabyNameQuery(
            seed: seed,
            gender: gender,
            traits: selected,
            search: searchText.trimmingCharacters(in: .whitespacesAndNewlines),
            cursor: cursor,
            limit: BabyNameRules.pageSize
        )
    }

    private func applyFavorite(_ id: String, _ favorite: Bool) {
        guard let index = names.firstIndex(where: { $0.id == id }) else { return }
        names[index].favorited = favorite
    }
}
