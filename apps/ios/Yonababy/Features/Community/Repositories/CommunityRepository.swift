import Foundation

protocol CommunityRepositoryProtocol: Sendable {
    func categories() async throws -> ForumCatalog
    func questionTemplates() async throws -> ForumPromptPayload
    func topics(page: Int, categoryId: String?, sort: String, query: String?) async throws -> ForumTopicPage
    func following(page: Int, query: String?) async throws -> ForumTopicPage
    func topic(id: String, page: Int) async throws -> ForumTopicDetail
    func replies(topicId: String, page: Int) async throws -> ForumReplyPage
    func childReplies(topicId: String, parentReplyId: String, page: Int) async throws -> ForumReplyPage
    func createTopic(_ body: ForumTopicBody) async throws -> ForumTopic
    func updateTopic(id: String, body: ForumTopicPatch) async throws -> ForumTopic
    func deleteTopic(id: String) async throws
    func createReply(topicId: String, body: ForumReplyBody) async throws -> ForumReply
    func updateReply(id: String, body: ForumReplyBody) async throws -> ForumReply
    func deleteReply(id: String) async throws
    func like(_ body: ForumTargetBody) async throws -> ForumLikeResult
    func unlike(_ body: ForumTargetBody) async throws -> ForumLikeResult
    func report(_ body: ForumReportBody) async throws -> ForumReportResult
    func follow(topicId: String) async throws -> ForumFollowResult
    func unfollow(topicId: String) async throws -> ForumFollowResult
    func profile() async throws -> ForumSelf
    func ownPosts() async throws -> ForumSelf
    func saveNickname(_ body: ForumNicknameBody) async throws -> ForumSelf
    func activitySummary() async throws -> ForumActivitySummary
    func myTopics(page: Int) async throws -> ForumTopicPage
    func myComments(page: Int) async throws -> ForumReplyPage
    func directReplies(page: Int) async throws -> ForumReplyPage
    func myFollowing(page: Int) async throws -> ForumTopicPage
    func focusedTopic(id: String, page: Int, replyId: String?) async throws -> ForumTopicDetail
}

extension CommunityRepositoryProtocol {
    func activitySummary() async throws -> ForumActivitySummary { throw CommunityActivityError.unavailable }
    func myTopics(page: Int) async throws -> ForumTopicPage { throw CommunityActivityError.unavailable }
    func myComments(page: Int) async throws -> ForumReplyPage { throw CommunityActivityError.unavailable }
    func directReplies(page: Int) async throws -> ForumReplyPage { throw CommunityActivityError.unavailable }
    func myFollowing(page: Int) async throws -> ForumTopicPage { throw CommunityActivityError.unavailable }
    func focusedTopic(id: String, page: Int, replyId: String?) async throws -> ForumTopicDetail {
        try await topic(id: id, page: page)
    }

    func childReplies(topicId: String, parentReplyId: String, page: Int) async throws -> ForumReplyPage {
        ForumReplyPage(items: [], page: page, hasMore: false)
    }

    func questionTemplates() async throws -> ForumPromptPayload {
        throw CommunityActivityError.unavailable
    }
}

enum CommunityActivityError: Error {
    case unavailable
}

private let forumPageLimit = 20

struct CommunityRepository: CommunityRepositoryProtocol {
    var api: APIClient

    func categories() async throws -> ForumCatalog {
        try await api.get(Endpoint.forumCategories)
    }

    func questionTemplates() async throws -> ForumPromptPayload {
        async let list: ForumQuestionList = api.get(Endpoint.forumQuestionTemplates)
        async let daily: ForumDailyQuestion = api.get(Endpoint.forumDailyQuestion)
        let (questions, day) = try await (list, daily)
        return ForumPromptPayload(date: day.date, item: day.item, items: questions.items)
    }

    func topics(page: Int, categoryId: String?, sort: String, query: String?) async throws -> ForumTopicPage {
        try await api.get(Endpoint.forumTopics(page: page, limit: forumPageLimit, categoryId: categoryId, sort: sort, query: query))
    }

    func following(page: Int, query: String?) async throws -> ForumTopicPage {
        try await api.get(Endpoint.forumFollowing(page: page, limit: forumPageLimit, query: query))
    }

    func topic(id: String, page: Int) async throws -> ForumTopicDetail {
        try await focusedTopic(id: id, page: page, replyId: nil)
    }

    func activitySummary() async throws -> ForumActivitySummary {
        try await api.get(Endpoint.forumActivitySummary)
    }

    func myTopics(page: Int) async throws -> ForumTopicPage {
        try await api.get(Endpoint.forumMine("topics", page: page, limit: forumPageLimit))
    }

    func myComments(page: Int) async throws -> ForumReplyPage {
        try await api.get(Endpoint.forumMine("comments", page: page, limit: forumPageLimit))
    }

    func directReplies(page: Int) async throws -> ForumReplyPage {
        try await api.get(Endpoint.forumMine("replies", page: page, limit: forumPageLimit))
    }

    func myFollowing(page: Int) async throws -> ForumTopicPage {
        try await api.get(Endpoint.forumMine("following", page: page, limit: forumPageLimit))
    }

    func focusedTopic(id: String, page: Int, replyId: String?) async throws -> ForumTopicDetail {
        try await api.get(Endpoint.forumTopic(id, page: page, limit: forumPageLimit, replyId: replyId, roots: true))
    }

    func replies(topicId: String, page: Int) async throws -> ForumReplyPage {
        try await api.get(Endpoint.forumReplies(topicId, page: page, limit: forumPageLimit, roots: true))
    }

    func childReplies(topicId: String, parentReplyId: String, page: Int) async throws -> ForumReplyPage {
        try await api.get(Endpoint.forumReplies(topicId, page: page, limit: forumPageLimit, parentReplyId: parentReplyId))
    }

    func createTopic(_ body: ForumTopicBody) async throws -> ForumTopic {
        try await api.post(Endpoint.forumTopics, body: body)
    }

    func updateTopic(id: String, body: ForumTopicPatch) async throws -> ForumTopic {
        try await api.patch(Endpoint.forumTopicUpdate(id), body: body)
    }

    func deleteTopic(id: String) async throws {
        try await api.delete(Endpoint.forumTopicUpdate(id))
    }

    func createReply(topicId: String, body: ForumReplyBody) async throws -> ForumReply {
        try await api.post(Endpoint.forumReplyCreate(topicId), body: body)
    }

    func updateReply(id: String, body: ForumReplyBody) async throws -> ForumReply {
        try await api.patch(Endpoint.forumReply(id), body: body)
    }

    func deleteReply(id: String) async throws {
        try await api.delete(Endpoint.forumReply(id))
    }

    func like(_ body: ForumTargetBody) async throws -> ForumLikeResult {
        try await api.post(Endpoint.forumLikes, body: body)
    }

    func unlike(_ body: ForumTargetBody) async throws -> ForumLikeResult {
        try await api.delete(Endpoint.forumLikes, body: body)
    }

    func report(_ body: ForumReportBody) async throws -> ForumReportResult {
        try await api.post(Endpoint.forumReports, body: body)
    }

    func follow(topicId: String) async throws -> ForumFollowResult {
        try await api.post(Endpoint.forumFollow(topicId), body: EmptyJSON())
    }

    func unfollow(topicId: String) async throws -> ForumFollowResult {
        try await api.delete(Endpoint.forumFollow(topicId), body: EmptyJSON())
    }

    func profile() async throws -> ForumSelf {
        try await api.get(Endpoint.forumMe(page: 1, limit: 1))
    }

    func ownPosts() async throws -> ForumSelf {
        var nickname: String?
        var topics: [String: ForumTopic] = [:]
        var replies: [String: ForumReply] = [:]
        var page = 1
        while page <= 10 {
            let part: ForumSelf = try await api.get(Endpoint.forumMe(page: page, limit: forumPageLimit))
            nickname = part.nickname
            let topicCount = topics.count
            let replyCount = replies.count
            for topic in part.topics { topics[topic.id] = topic }
            for reply in part.replies { replies[reply.id] = reply }
            let topicsDone = part.topics.count < forumPageLimit
            let repliesDone = part.replies.count < forumPageLimit
            if (topicsDone && repliesDone) || (topics.count == topicCount && replies.count == replyCount) {
                break
            }
            page += 1
        }
        return ForumSelf(nickname: nickname, topics: Array(topics.values), replies: Array(replies.values))
    }

    func saveNickname(_ body: ForumNicknameBody) async throws -> ForumSelf {
        try await api.put(Endpoint.forumNickname, body: body)
    }
}
