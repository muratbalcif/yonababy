import Foundation
import Observation

@MainActor
@Observable
final class GuideViewModel {
    private let guides: any GuideRepositoryProtocol
    var categories: [GuideCategory] = []
    var items: [GuideCard] = []
    var suggested: [GuideCard] = []
    var notice = ""
    var query = ""
    var category: String?
    var savedOnly = false
    var nextOffset: Int?
    var article: GuideArticle?
    var loading = false
    var error: String?
    private var request = 0
    private var suggestedRequest = 0

    init(guides: any GuideRepositoryProtocol) {
        self.guides = guides
    }

    func load(slug: String? = nil) async {
        let ticket = request + 1
        request = ticket
        loading = true
        error = nil
        categories = (try? await guides.categories()) ?? categories
        if let suggestion = try? await guides.suggested(), ticket == request {
            suggested = suggestion.items
            notice = suggestion.noticeTr
        }
        await refresh(reset: true)
        if let slug, !slug.isEmpty {
            await open(slug)
        }
    }

    func search() async { await refresh(reset: true) }

    func select(_ slug: String) async {
        category = category == slug ? nil : slug
        savedOnly = false
        await refresh(reset: true)
    }

    func toggleSavedFilter() async {
        savedOnly.toggle()
        category = nil
        await refresh(reset: true)
    }

    func loadMore() async {
        guard let nextOffset else { return }
        await refresh(reset: false, offset: nextOffset)
    }

    func open(_ slug: String) async {
        loading = true
        error = nil
        do {
            article = try await guides.detail(slug: slug)
            loading = false
        } catch {
            loading = false
            self.error = L10n.guideviewmodelYaziAcilamadi
        }
    }

    func closeArticle() { article = nil }

    func toggleSave() async {
        guard let article else { return }
        do {
            let next = try await guides.setSaved(slug: article.slug, saved: !article.saved)
            self.article = next
            items = marked(items, next)
            suggested = marked(suggested, next)
        } catch {
            self.error = L10n.guideviewmodelKayitGuncellenemedi
        }
    }

    /// Ana sayfa önerisi. Liste ekranının yükleme ve hata durumuna dokunmaz.
    func loadSuggested() async {
        let ticket = suggestedRequest + 1
        suggestedRequest = ticket
        guard let next = try? await guides.suggested(), ticket == suggestedRequest else { return }
        suggested = next.items
        notice = next.noticeTr
    }

    func clearSuggested() {
        suggestedRequest += 1
        suggested = []
    }

    func toggleSuggested(_ slug: String) async {
        guard let card = suggested.first(where: { $0.slug == slug }) else { return }
        do {
            let next = try await guides.setSaved(slug: slug, saved: !card.saved)
            suggested = marked(suggested, next)
            items = marked(items, next)
        } catch {
            self.error = L10n.guideviewmodelKayitGuncellenemedi
        }
    }

    private func marked(_ cards: [GuideCard], _ article: GuideArticle) -> [GuideCard] {
        cards.map { card in
            var copy = card
            if copy.slug == article.slug { copy.saved = article.saved }
            return copy
        }
    }

    private func refresh(reset: Bool, offset: Int = 0) async {
        let ticket = request + 1
        request = ticket
        loading = true
        do {
            let page = try await guides.page(category: category, query: query.trimmingCharacters(in: .whitespaces), saved: savedOnly, offset: offset)
            guard ticket == request else { return }
            items = reset ? page.items : items + page.items
            nextOffset = page.nextOffset
            loading = false
        } catch {
            guard ticket == request else { return }
            loading = false
            self.error = L10n.guideviewmodelListeAcilamadi
        }
    }
}
