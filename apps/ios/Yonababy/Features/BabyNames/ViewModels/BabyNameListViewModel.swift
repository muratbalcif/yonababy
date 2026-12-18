import Foundation
import Observation

@MainActor
@Observable
final class BabyNameListViewModel {
    private let namesStore: any BabyNamesRepositoryProtocol

    var favorites = false
    var currentName: String?
    var searchText = ""
    var gender = "unknown"
    var traits: [BabyTrait] = []
    var selected: [String] = []
    var names: [BabyNameCard] = []
    var hasMore = false
    var loading = false
    var loadingMore = false
    var saving = false
    var error: String?
    var detail: BabyNameDetailViewModel?

    private var cursor: String?
    private var seed = ""
    private var generation = 0

    init(names: any BabyNamesRepositoryProtocol) {
        self.namesStore = names
    }

    var ownName: String? {
        favorites || loading ? nil : BabyNameRules.ownName(searchText, listed: names)
    }

    var emptyCopy: String {
        searchText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? BabyNameCopy.empty : BabyNameCopy.emptySearch
    }

    func open(currentName: String?) async {
        reset()
        self.currentName = currentName?.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty
        seed = BabyNameRules.seed()
        await reload()
        await loadTraits()
    }

    func showFavorites(_ value: Bool) async {
        guard value != favorites else { return }
        favorites = value
        await reload()
    }

    func selectGender(_ value: String) async {
        guard BabyNameRules.genders.contains(value), value != gender else { return }
        gender = value
        await reload()
    }

    func toggle(_ key: String) async {
        guard let next = BabyNameRules.toggle(selected, key: key) else { return }
        selected = next
        await reload()
    }

    func applySearch(pause: Duration = .milliseconds(350)) async {
        await reload(pause: pause)
    }

    func more() async {
        guard hasMore, !loading, !loadingMore else { return }
        loadingMore = true
        await load()
    }

    func retry() async {
        if names.isEmpty { await reload() } else { await more() }
        await loadTraits()
    }

    func show(_ card: BabyNameCard) {
        let detail = BabyNameDetailViewModel(card: card, names: namesStore)
        detail.onFavorite = { [weak self] id, favorite in
            self?.applyFavorite(id, favorite)
        }
        error = nil
        self.detail = detail
    }

    func closeDetail() {
        detail = nil
    }

    func favorite(_ id: String) async {
        guard let card = names.first(where: { $0.id == id }) else { return }
        do {
            let saved = try await namesStore.favorite(id: id, favorite: !card.favorited)
            error = nil
            applyFavorite(id, saved)
        } catch {
            self.error = BabyNameCopy.message(error)
        }
    }

    func choose(_ name: String) async -> PregnancyProfile? {
        guard !saving else { return nil }
        saving = true
        error = nil
        detail?.notice = nil
        defer { saving = false }
        do {
            let profile = try await namesStore.save(name: name)
            currentName = profile.babyName
            detail = nil
            return profile
        } catch {
            let message = BabyNameCopy.message(error)
            if let detail { detail.notice = message } else { self.error = message }
            return nil
        }
    }

    func reset() {
        generation += 1
        favorites = false
        currentName = nil
        searchText = ""
        gender = "unknown"
        traits = []
        selected = []
        names = []
        cursor = nil
        hasMore = false
        loading = false
        loadingMore = false
        saving = false
        error = nil
        detail = nil
    }

    private func loadTraits() async {
        guard traits.isEmpty else { return }
        do {
            traits = try await namesStore.traits()
        } catch {
            self.error = BabyNameCopy.message(error)
        }
    }

    private func reload(pause: Duration = .zero) async {
        loading = true
        loadingMore = false
        names = []
        cursor = nil
        hasMore = false
        await load(pause: pause)
    }

    /// Filtre değişince eski istek düşer; geç gelen yanıt yeni listeyi ezmez.
    private func load(pause: Duration = .zero) async {
        generation += 1
        let ticket = generation
        error = nil
        if pause > .zero {
            try? await Task.sleep(for: pause)
            guard ticket == generation else { return }
        }
        do {
            let page = try await namesStore.names(makeQuery())
            guard ticket == generation else { return }
            var seen = Set(names.map(\.id))
            names += page.items.filter { seen.insert($0.id).inserted }
            cursor = page.nextCursor
            hasMore = page.hasMore
        } catch {
            guard ticket == generation else { return }
            self.error = BabyNameCopy.message(error)
        }
        loading = false
        loadingMore = false
    }

    private func makeQuery() -> BabyNameQuery {
        if favorites {
            return BabyNameQuery(seed: seed, gender: "unknown", traits: [], search: "", favorites: true, cursor: cursor)
        }
        return BabyNameQuery(
            seed: seed,
            gender: gender,
            traits: selected,
            search: searchText.trimmingCharacters(in: .whitespacesAndNewlines),
            cursor: cursor
        )
    }

    private func applyFavorite(_ id: String, _ favorite: Bool) {
        guard let index = names.firstIndex(where: { $0.id == id }) else { return }
        names[index].favorited = favorite
    }
}
