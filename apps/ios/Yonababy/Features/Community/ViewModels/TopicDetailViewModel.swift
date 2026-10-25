import Foundation
import Observation

@MainActor
@Observable
final class TopicDetailViewModel {
    private let community: any CommunityRepositoryProtocol
    private let ads: any AdServing

    var topic: ForumTopic?
    var replies: [ForumReply] = []
    var noticeText: String?
    var page = 1
    var hasMore = false
    var busy = false
    var replying = false
    var liking = false
    var reporting = false
    var followingBusy = false
    var replyText = ""
    var reportOpen = false
    var reportTarget = "topic"
    var reportId = ""
    var reason = "spam"
    var note = ""
    var reported = false
    var notice: String?
    var ownTopicIds: Set<String> = []
    var ownReplyIds: Set<String> = []
    var editingTopic = false
    var editTitle = ""
    var editBody = ""
    var savingTopic = false
    var confirmDeleteTopic = false
    var deletingTopic = false
    var removedTopicId: String?
    var editingReplyId: String?
    var editReplyText = ""
    var savingReply = false
    var confirmDeleteReply = false
    var pendingReplyId = ""
    var deletingReply = false
    var changedTopic: ForumTopic?
    var rewardPrompt = false
    var focusReplyId: String?
    var focusToken = 0
    var highlightReplyId: String?
    var replyToId: String?
    var replyToName: String?
    var threads: [String: [ForumReply]] = [:]
    var threadOpen: Set<String> = []
    var threadMore: [String: Bool] = [:]
    var threadPage: [String: Int] = [:]

    init(community: any CommunityRepositoryProtocol, ads: (any AdServing)? = nil) {
        self.community = community
        self.ads = ads ?? QuietAds()
    }

    func load(id: String, guest: Bool = false, replyId: String? = nil) async {
        guard !busy else { return }
        busy = true
        notice = nil
        editingTopic = false
        editingReplyId = nil
        confirmDeleteTopic = false
        confirmDeleteReply = false
        let focus = replyId ?? focusReplyId
        defer { busy = false }
        do {
            let detail = try await community.focusedTopic(id: id, page: 1, replyId: focus)
            topic = detail.topic
            replies = detail.replies
            threads = [:]
            threadOpen = []
            threadMore = [:]
            threadPage = [:]
            replyToId = nil
            replyToName = nil
            if let focused = detail.focus, let parent = focused.parentReplyId {
                focusReplyId = focused.id
                highlightReplyId = focused.id
                await loadThread(parent, page: 1, ensure: focused)
            } else {
                if let focused = detail.focus, replies.contains(where: { $0.id == focused.id }) == false {
                    replies.insert(focused, at: 0)
                }
                focusReplyId = detail.focus?.id ?? focus
                highlightReplyId = focusReplyId
            }
            if focusReplyId != nil { focusToken += 1 }
            let marked = highlightReplyId
            if let marked {
                Task { @MainActor in
                    try? await Task.sleep(nanoseconds: 1_600_000_000)
                    if highlightReplyId == marked { highlightReplyId = nil }
                }
            }
            noticeText = detail.notice
            page = detail.page
            hasMore = detail.hasMore
            await refreshOwnership(guest: guest)
        } catch {
            topic = nil
            replies = []
            notice = CommunityCopy.message(error)
        }
    }

    var ownsTopic: Bool { topic.map { ownTopicIds.contains($0.id) } ?? false }

    func ownsReply(_ id: String) -> Bool { ownReplyIds.contains(id) }

    func beginEditTopic() {
        guard ownsTopic, let topic else { return }
        editTitle = topic.title
        editBody = topic.body ?? ""
        notice = nil
        editingTopic = true
    }

    func saveTopic() async {
        guard !savingTopic, ownsTopic, let id = topic?.id else { return }
        if let error = CommunityCopy.titleError(editTitle) ?? CommunityCopy.bodyError(editBody) {
            notice = error
            return
        }
        savingTopic = true
        notice = nil
        defer { savingTopic = false }
        do {
            let saved = try await community.updateTopic(
                id: id,
                body: ForumTopicPatch(
                    title: editTitle.trimmingCharacters(in: .whitespacesAndNewlines),
                    body: editBody.trimmingCharacters(in: .whitespacesAndNewlines)
                )
            )
            topic = saved
            editingTopic = false
            changedTopic = saved
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func deleteTopic() async {
        guard !deletingTopic, ownsTopic, let id = topic?.id else { return }
        deletingTopic = true
        notice = nil
        defer { deletingTopic = false }
        do {
            try await community.deleteTopic(id: id)
            removedTopicId = id
            confirmDeleteTopic = false
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func beginEditReply(_ id: String) {
        guard ownsReply(id), let reply = replies.first(where: { $0.id == id }) else { return }
        editingReplyId = id
        editReplyText = reply.body
        notice = nil
    }

    func cancelEditReply() {
        editingReplyId = nil
        editReplyText = ""
    }

    func saveReply() async {
        guard !savingReply, let id = editingReplyId, ownsReply(id) else { return }
        if let error = CommunityCopy.bodyError(editReplyText) {
            notice = error
            return
        }
        savingReply = true
        notice = nil
        defer { savingReply = false }
        do {
            let saved = try await community.updateReply(
                id: id,
                body: ForumReplyBody(body: editReplyText.trimmingCharacters(in: .whitespacesAndNewlines))
            )
            if let index = replies.firstIndex(where: { $0.id == id }) {
                replies[index] = saved
            }
            for key in threads.keys {
                if let index = threads[key]?.firstIndex(where: { $0.id == id }) {
                    threads[key]?[index] = saved
                }
            }
            editingReplyId = nil
            editReplyText = ""
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func askDeleteReply(_ id: String) {
        guard ownsReply(id) else { return }
        pendingReplyId = id
        confirmDeleteReply = true
    }

    func deleteReply() async {
        guard !deletingReply, ownsReply(pendingReplyId) else { return }
        let id = pendingReplyId
        deletingReply = true
        notice = nil
        defer { deletingReply = false }
        do {
            try await community.deleteReply(id: id)
            let removed = replies.contains { $0.id == id }
            replies.removeAll { $0.id == id }
            for key in threads.keys {
                let before = threads[key]?.count ?? 0
                threads[key]?.removeAll { $0.id == id }
                if (threads[key]?.count ?? 0) < before, let index = replies.firstIndex(where: { $0.id == key }) {
                    replies[index].replyCount = max(0, replies[index].replyCount - 1)
                }
            }
            if removed, let count = topic?.replyCount {
                topic?.replyCount = max(0, count - 1)
            }
            if let topic { changedTopic = topic }
            ownReplyIds.remove(id)
            confirmDeleteReply = false
            if editingReplyId == id { cancelEditReply() }
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func more() async {
        guard hasMore, !busy, let id = topic?.id else { return }
        busy = true
        defer { busy = false }
        do {
            let loaded = try await community.replies(topicId: id, page: page + 1)
            let known = Set(replies.map(\.id))
            replies.append(contentsOf: loaded.items.filter { !known.contains($0.id) })
            page = loaded.page
            hasMore = loaded.hasMore
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func sendReply() async {
        guard !replying, topic?.id != nil else { return }
        if let error = CommunityCopy.bodyError(replyText) {
            notice = error
            return
        }
        if ads.replyNeedsAd() {
            rewardPrompt = true
            return
        }
        ads.finishReply(rewarded: false)
        await submitReply()
    }

    func confirmReward() async {
        guard rewardPrompt else { return }
        rewardPrompt = false
        switch await ads.watchReward() {
        case .earned:
            ads.finishReply(rewarded: true)
        case .unavailable:
            ads.finishReply(rewarded: true)
            await submitReply()
            notice = L10n.topiccomposerviewmodelReklamSuAndaKullanilamiyorIslemSurduruldu
            return
        case .dismissed:
            return
        }
        await submitReply()
    }

    func cancelReward() {
        rewardPrompt = false
    }

    private func submitReply() async {
        guard let id = topic?.id else { return }
        replying = true
        notice = nil
        defer { replying = false }
        do {
            let parent = replyToId
            let reply = try await community.createReply(
                topicId: id,
                body: ForumReplyBody(
                    body: replyText.trimmingCharacters(in: .whitespacesAndNewlines),
                    parentReplyId: parent
                )
            )
            let threadId = reply.parentReplyId ?? parent
            if let threadId {
                var items = threads[threadId] ?? []
                if !items.contains(where: { $0.id == reply.id }) {
                    items.append(reply)
                    threads[threadId] = items
                    threadOpen.insert(threadId)
                    if let index = replies.firstIndex(where: { $0.id == threadId }) {
                        replies[index].replyCount += 1
                    }
                }
            } else if !replies.contains(where: { $0.id == reply.id }) {
                replies.append(reply)
            }
            topic?.replyCount += 1
            ownReplyIds.insert(reply.id)
            if let topic { changedTopic = topic }
            replyText = ""
            replyToId = nil
            replyToName = nil
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func toggleLike(type: String, id: String) async {
        guard !liking else { return }
        liking = true
        notice = nil
        defer { liking = false }
        let body = ForumTargetBody(targetType: type, targetId: id)
        let already = liked(type: type, id: id)
        do {
            let result = try await (already ? community.unlike(body) : community.like(body))
            apply(result, type: type, id: id)
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func beginReport(type: String, id: String) {
        reportTarget = type
        reportId = id
        reason = "spam"
        note = ""
        reported = false
        reportOpen = true
    }

    func sendReport() async {
        guard !reporting, !reportId.isEmpty else { return }
        if let error = CommunityCopy.noteError(note) {
            notice = error
            return
        }
        guard CommunityCopy.reasons.contains(reason) else { return }
        reporting = true
        notice = nil
        defer { reporting = false }
        let trimmed = note.trimmingCharacters(in: .whitespacesAndNewlines)
        do {
            let result = try await community.report(ForumReportBody(
                targetType: reportTarget,
                targetId: reportId,
                reason: reason,
                note: trimmed.isEmpty ? nil : trimmed
            ))
            reported = result.status == "open"
            if reported {
                notice = L10n.topicdetailviewmodelSikayetAlindi
                reportOpen = false
            }
        } catch {
            reported = false
            notice = CommunityCopy.message(error)
        }
    }

    func toggleFollow() async {
        guard !followingBusy, let id = topic?.id else { return }
        followingBusy = true
        notice = nil
        defer { followingBusy = false }
        do {
            let result = try await (topic?.followed == true ? community.unfollow(topicId: id) : community.follow(topicId: id))
            topic?.followed = result.following
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func close() {
        topic = nil
        replies = []
        noticeText = nil
        replyText = ""
        notice = nil
        reportOpen = false
        reported = false
        busy = false
    }

    func reset() {
        close()
        page = 1
        hasMore = false
        replying = false
        liking = false
        reporting = false
        followingBusy = false
        ownTopicIds = []
        ownReplyIds = []
        editingTopic = false
        editTitle = ""
        editBody = ""
        savingTopic = false
        confirmDeleteTopic = false
        deletingTopic = false
        removedTopicId = nil
        rewardPrompt = false
        editingReplyId = nil
        editReplyText = ""
        savingReply = false
        confirmDeleteReply = false
        pendingReplyId = ""
        deletingReply = false
        changedTopic = nil
        focusReplyId = nil
        focusToken = 0
        highlightReplyId = nil
        replyToId = nil
        replyToName = nil
        threads = [:]
        threadOpen = []
        threadMore = [:]
        threadPage = [:]
    }

    func reply(to reply: ForumReply) {
        replyToId = reply.id
        replyToName = reply.author.nickname
    }

    func clearReplyTarget() {
        replyToId = nil
        replyToName = nil
    }

    func toggleThread(_ id: String) async {
        if threadOpen.contains(id) {
            threadOpen.remove(id)
            return
        }
        threadOpen.insert(id)
        if threads[id] == nil { await loadThread(id, page: 1) }
    }

    func moreThread(_ id: String) async {
        await loadThread(id, page: (threadPage[id] ?? 1) + 1)
    }

    private func loadThread(_ id: String, page: Int, ensure: ForumReply? = nil) async {
        guard let topicId = topic?.id else { return }
        do {
            let loaded = try await community.childReplies(topicId: topicId, parentReplyId: id, page: page)
            var items = page == 1 ? loaded.items : (threads[id] ?? []) + loaded.items.filter { item in
                threads[id]?.contains(where: { $0.id == item.id }) != true
            }
            if let ensure, items.contains(where: { $0.id == ensure.id }) == false {
                items.append(ensure)
            }
            threads[id] = items
            threadMore[id] = loaded.hasMore
            threadPage[id] = loaded.page
            threadOpen.insert(id)
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    private func refreshOwnership(guest: Bool) async {
        if guest {
            ownTopicIds = []
            ownReplyIds = []
            return
        }
        do {
            let mine = try await community.ownPosts()
            ownTopicIds = Set(mine.topics.map(\.id))
            ownReplyIds = Set(mine.replies.map(\.id))
        } catch {
            ownTopicIds = []
            ownReplyIds = []
        }
    }

    private func liked(type: String, id: String) -> Bool {
        if type == "topic" { return topic?.id == id && topic?.liked == true }
        if replies.contains(where: { $0.id == id }) { return replies.first { $0.id == id }?.liked == true }
        return threads.values.flatMap { $0 }.first { $0.id == id }?.liked == true
    }

    private func apply(_ result: ForumLikeResult, type: String, id: String) {
        if type == "topic", topic?.id == id {
            topic?.liked = result.liked
            topic?.likeCount = result.likeCount
            return
        }
        if let index = replies.firstIndex(where: { $0.id == id }) {
            replies[index].liked = result.liked
            replies[index].likeCount = result.likeCount
            return
        }
        for key in threads.keys {
            guard let index = threads[key]?.firstIndex(where: { $0.id == id }) else { continue }
            threads[key]?[index].liked = result.liked
            threads[key]?[index].likeCount = result.likeCount
        }
    }
}
