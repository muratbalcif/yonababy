import Foundation
import Observation

@MainActor
@Observable
final class CommunityListViewModel {
    private let community: any CommunityRepositoryProtocol

    var tab: CommunityTab = .latest
    var categories: [ForumCategory] = []
    var noticeText: String?
    var items: [ForumTopic] = []
    var categoryId: String?
    var categoryName: String?
    var page = 1
    var hasMore = false
    var busy = false
    var notice: String?
    var searchNotice: String?
    var query = ""
    var opened: String?
    var prompts: [ForumPrompt] = []
    var dailyPrompt: ForumPrompt?
    var promptCategoryId: String?
    var promptsNotice: String?
    var pendingPrompt: ForumPrompt?
    var accountPrompt = false
    var forumToday: @MainActor () -> String = { ForumPromptCache.istanbulDay() }

    private let promptStore: UserDefaults
    private let promptKey = "yonababy.forum.prompts"
    private var generation = 0
    private var searchTask: Task<Void, Never>?
    private var slices: [String: Slice] = [:]
    private var loadedMark = ""

    private struct Slice {
        var items: [ForumTopic]
        var page: Int
        var hasMore: Bool
        var notice: String?
    }

    init(community: any CommunityRepositoryProtocol, promptStore: UserDefaults = UserDefaults(suiteName: "yonababy.forum.prompts") ?? .standard) {
        self.community = community
        self.promptStore = promptStore
    }

    func load(guest: Bool) async {
        await loadPrompts()
        generation += 1
        let ticket = generation
        busy = true
        notice = nil
        if tab == .categories {
            items = []
        }
        defer { if ticket == generation { busy = false } }
        if categories.isEmpty {
            await loadCategories(ticket: ticket)
        }
        guard ticket == generation else { return }
        if tab == .categories { return }
        if tab == .following, guest {
            items = []
            hasMore = false
            notice = CommunityCopy.account
            return
        }
        do {
            let loaded = try await page(1, guest: guest)
            guard ticket == generation else { return }
            items = loaded.items
            page = loaded.page
            hasMore = loaded.hasMore
            loadedMark = sliceKey
            remember()
        } catch {
            guard ticket == generation else { return }
            if items.isEmpty {
                hasMore = false
            }
            notice = CommunityCopy.message(error)
        }
    }

    func select(_ next: CommunityTab, guest: Bool) async {
        let filtered = categoryId != nil
        guard next != tab || items.isEmpty || filtered else { return }
        remember()
        tab = next
        categoryId = nil
        categoryName = nil
        if let saved = slices[sliceKey] {
            items = saved.items
            page = saved.page
            hasMore = saved.hasMore
            notice = saved.notice
            loadedMark = sliceKey
            return
        }
        items = []
        hasMore = false
        await load(guest: guest)
    }

    func choose(_ category: ForumCategory, guest: Bool) async {
        categoryId = category.id
        categoryName = category.name
        tab = .latest
        await load(guest: guest)
    }

    func clearCategory(guest: Bool) async {
        categoryId = nil
        categoryName = nil
        await load(guest: guest)
    }

    func more(guest: Bool) async {
        guard hasMore, !busy, tab != .categories else { return }
        guard !(tab == .following && guest) else { return }
        generation += 1
        let ticket = generation
        busy = true
        defer { if ticket == generation { busy = false } }
        do {
            let loaded = try await page(page + 1, guest: guest)
            guard ticket == generation else { return }
            let known = Set(items.map(\.id))
            items.append(contentsOf: loaded.items.filter { !known.contains($0.id) })
            page = loaded.page
            hasMore = loaded.hasMore
            loadedMark = sliceKey
            remember()
        } catch {
            guard ticket == generation else { return }
            notice = CommunityCopy.message(error)
        }
    }

    func open(_ id: String) {
        opened = id
    }

    func reset() {
        generation += 1
        tab = .latest
        categories = []
        noticeText = nil
        items = []
        categoryId = nil
        categoryName = nil
        page = 1
        hasMore = false
        busy = false
        notice = nil
        opened = nil
        query = ""
        searchNotice = nil
        searchTask?.cancel()
        slices.removeAll()
        loadedMark = ""
    }

    var isSearching: Bool {
        query.trimmingCharacters(in: .whitespacesAndNewlines).count >= 2
    }

    func scheduleSearch(_ raw: String, guest: Bool) {
        query = String(raw.prefix(80))
        searchTask?.cancel()
        searchTask = Task {
            try? await Task.sleep(nanoseconds: 300_000_000)
            guard !Task.isCancelled else { return }
            await search(query, guest: guest)
        }
    }

    func search(_ raw: String, guest: Bool) async {
        query = String(raw.prefix(80))
        let term = query.trimmingCharacters(in: .whitespacesAndNewlines)
        if !term.isEmpty, term.count < 2 {
            searchNotice = CommunityCopy.shortQuery
            return
        }
        searchNotice = nil
        await load(guest: guest)
    }

    func toggleLike(id: String, guest: Bool) async {
        guard let index = items.firstIndex(where: { $0.id == id }) else { return }
        if guest {
            accountPrompt = true
            return
        }
        let current = items[index]
        let body = ForumTargetBody(targetType: "topic", targetId: id)
        do {
            let result = try await (current.liked ? community.unlike(body) : community.like(body))
            guard items.indices.contains(index), items[index].id == id else { return }
            items[index].liked = result.liked
            items[index].likeCount = result.likeCount
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func toggleFollow(id: String, guest: Bool) async {
        guard let index = items.firstIndex(where: { $0.id == id }) else { return }
        if guest {
            accountPrompt = true
            return
        }
        let current = items[index]
        do {
            let result = try await (current.followed ? community.unfollow(topicId: id) : community.follow(topicId: id))
            guard items.indices.contains(index), items[index].id == id else { return }
            if listShouldDropUnfollow(result.following) {
                items.removeAll { $0.id == id }
            } else {
                items[index].followed = result.following
            }
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    private func listShouldDropUnfollow(_ following: Bool) -> Bool {
        !following && tab == .following
    }

    func replace(_ topic: ForumTopic) {
        guard let index = items.firstIndex(where: { $0.id == topic.id }) else { return }
        items[index].title = topic.title
        if let body = topic.body, !body.isEmpty {
            items[index].preview = body
        } else if let preview = topic.preview {
            items[index].preview = preview
        }
        items[index].replyCount = topic.replyCount
        items[index].likeCount = topic.likeCount
        remember()
    }

    func hold(_ prompt: ForumPrompt) {
        pendingPrompt = prompt
        accountPrompt = true
    }

    func remove(_ id: String) {
        items.removeAll { $0.id == id }
        if opened == id { opened = nil }
        remember()
    }

    private func loadPrompts() async {
        let today = forumToday()
        if let cached = readPrompts(), !ForumPromptCache.needsFetch(cachedDay: cached.day, today: today) {
            apply(cached)
            return
        }
        do {
            let remote = try await community.questionTemplates()
            let board = ForumPromptBoard(day: remote.date.isEmpty ? today : remote.date, daily: remote.item, items: remote.items)
            writePrompts(board)
            apply(board)
        } catch {
            if let cached = ForumPromptCache.offline(readPrompts(), today: today) {
                apply(cached)
            } else if prompts.isEmpty {
                promptsNotice = CommunityCopy.message(error)
            }
        }
    }

    private func apply(_ board: ForumPromptBoard) {
        prompts = board.items
        dailyPrompt = board.daily
        promptsNotice = nil
        if promptCategoryId == nil || !board.items.contains(where: { $0.categoryId == promptCategoryId }) {
            promptCategoryId = board.items.first?.categoryId
        }
    }

    private func readPrompts() -> ForumPromptBoard? {
        guard let data = promptStore.data(forKey: promptKey) else { return nil }
        return try? JSONDecoder().decode(ForumPromptBoard.self, from: data)
    }

    private func writePrompts(_ board: ForumPromptBoard) {
        guard let data = try? JSONEncoder().encode(board) else { return }
        promptStore.set(data, forKey: promptKey)
    }

    private func loadCategories(ticket: Int) async {
        do {
            let catalog = try await community.categories()
            guard ticket == generation else { return }
            categories = catalog.categories
            noticeText = catalog.notice
        } catch {
            guard ticket == generation else { return }
            if tab == .categories {
                notice = CommunityCopy.message(error)
            }
        }
    }

    private func page(_ number: Int, guest: Bool) async throws -> ForumTopicPage {
        let term = activeQuery
        if tab == .following {
            return try await community.following(page: number, query: term)
        }
        let sort = tab == .popular ? "popular" : "latest"
        return try await community.topics(page: number, categoryId: categoryId, sort: sort, query: term)
    }

    private var sliceKey: String {
        "\(tab.rawValue)|\(categoryId ?? "")|\(activeQuery ?? "")"
    }

    private func remember() {
        guard tab != .categories, loadedMark == sliceKey else { return }
        slices[sliceKey] = Slice(items: items, page: page, hasMore: hasMore, notice: notice)
    }

    private var activeQuery: String? {
        let term = query.trimmingCharacters(in: .whitespacesAndNewlines)
        return term.count >= 2 ? term : nil
    }
}
