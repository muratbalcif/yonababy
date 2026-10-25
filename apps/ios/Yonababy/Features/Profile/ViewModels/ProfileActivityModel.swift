import Foundation
import Observation

enum ProfileActivityTab: String, CaseIterable, Identifiable {
    case replies
    case topics
    case comments
    case following

    var id: String { rawValue }

    var title: String {
        switch self {
        case .replies: L10n.profileactivitymodelYanitlar
        case .topics: L10n.profileactivitymodelKonularim
        case .comments: L10n.profileactivitymodelYorumlarim
        case .following: L10n.profileactivitymodelTakip
        }
    }
}

@MainActor
@Observable
final class ProfileActivityModel {
    private let community: any CommunityRepositoryProtocol

    var guest = true
    var loading = false
    var loadingMore = false
    var notice: String?
    var nickname: String?
    var topicCount = 0
    var replyCount = 0
    var unreadReplyCount = 0
    var tab = ProfileActivityTab.replies
    var topics: [ForumTopic] = []
    var comments: [ForumReply] = []
    var replies: [ForumReply] = []
    var following: [ForumTopic] = []
    var hasMore = false
    var ready = false

    private var pages: [ProfileActivityTab: Int] = [:]
    private var more: [ProfileActivityTab: Bool] = [:]
    private var loaded: Set<ProfileActivityTab> = []
    private var owner = ""

    init(community: any CommunityRepositoryProtocol) {
        self.community = community
    }

    func open(guest: Bool, userId: String) async {
        if guest {
            reset(guest: true)
            return
        }
        if owner == userId, ready, notice == nil { return }
        owner = userId
        loaded = []
        pages = [:]
        more = [:]
        self.guest = false
        loading = true
        notice = nil
        defer { loading = false }
        do {
            let summary = try await community.activitySummary()
            nickname = summary.nickname
            topicCount = summary.topicCount
            replyCount = summary.replyCount
            unreadReplyCount = summary.unreadReplyCount
            try await loadTab(tab, reset: true)
            ready = true
        } catch is CancellationError {
            return
        } catch {
            ready = false
            notice = CommunityCopy.message(error)
        }
    }

    func select(_ next: ProfileActivityTab) async {
        guard guest == false else { return }
        tab = next
        notice = nil
        if loaded.contains(next) {
            hasMore = more[next] == true
            return
        }
        do {
            try await loadTab(next, reset: true)
        } catch is CancellationError {
            return
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func retry(userId: String) async {
        owner = ""
        await open(guest: guest, userId: userId)
    }

    func refresh(guest: Bool, userId: String) async {
        owner = ""
        await open(guest: guest, userId: userId)
    }

    func loadMore() async {
        guard guest == false, loading == false, loadingMore == false, hasMore else { return }
        loadingMore = true
        defer { loadingMore = false }
        do {
            try await loadTab(tab, reset: false)
        } catch is CancellationError {
            return
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func unfollow(_ id: String) async {
        do {
            _ = try await community.unfollow(topicId: id)
            following.removeAll { $0.id == id }
        } catch is CancellationError {
            return
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func reset(guest: Bool = true) {
        owner = ""
        loaded = []
        pages = [:]
        more = [:]
        self.guest = guest
        loading = false
        loadingMore = false
        notice = nil
        nickname = nil
        topicCount = 0
        replyCount = 0
        unreadReplyCount = 0
        topics = []
        comments = []
        replies = []
        following = []
        hasMore = false
        ready = false
    }

    private func loadTab(_ tab: ProfileActivityTab, reset: Bool) async throws {
        let page = reset ? 1 : (pages[tab] ?? 1) + 1
        switch tab {
        case .replies:
            let result = try await community.directReplies(page: page)
            store(tab, page: result.page, hasMore: result.hasMore, reset: reset)
            replies = merge(replies, result.items, reset: reset)
        case .topics:
            let result = try await community.myTopics(page: page)
            store(tab, page: result.page, hasMore: result.hasMore, reset: reset)
            topics = merge(topics, result.items, reset: reset)
        case .comments:
            let result = try await community.myComments(page: page)
            store(tab, page: result.page, hasMore: result.hasMore, reset: reset)
            comments = merge(comments, result.items, reset: reset)
        case .following:
            let result = try await community.myFollowing(page: page)
            store(tab, page: result.page, hasMore: result.hasMore, reset: reset)
            following = merge(following, result.items, reset: reset)
        }
    }

    private func store(_ tab: ProfileActivityTab, page: Int, hasMore: Bool, reset: Bool) {
        pages[tab] = page
        more[tab] = hasMore
        loaded.insert(tab)
        if self.tab == tab || reset {
            self.hasMore = self.tab == tab && hasMore
        }
        ready = true
        notice = nil
    }

    private func merge<Item: Identifiable>(_ current: [Item], _ next: [Item], reset: Bool) -> [Item] where Item.ID == String {
        if reset { return next }
        let known = Set(current.map(\.id))
        return current + next.filter { known.contains($0.id) == false }
    }
}
