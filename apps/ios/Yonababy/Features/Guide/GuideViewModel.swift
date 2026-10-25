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
            items = items.map { card in
                var copy = card
                if copy.slug == next.slug { copy.saved = next.saved }
                return copy
            }
        } catch {
            self.error = L10n.guideviewmodelKayitGuncellenemedi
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
