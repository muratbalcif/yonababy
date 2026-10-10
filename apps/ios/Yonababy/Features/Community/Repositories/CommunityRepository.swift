import Foundation

protocol CommunityRepositoryProtocol: Sendable {
    func categories() async throws -> ForumCatalog
    func topics(page: Int, categoryId: String?, sort: String, query: String?) async throws -> ForumTopicPage
    func following(page: Int, query: String?) async throws -> ForumTopicPage
    func topic(id: String, page: Int) async throws -> ForumTopicDetail
    func replies(topicId: String, page: Int) async throws -> ForumReplyPage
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
}

private let forumPageLimit = 20

struct CommunityRepository: CommunityRepositoryProtocol {
    var api: APIClient

    func categories() async throws -> ForumCatalog {
        try await api.get(Endpoint.forumCategories)
    }

    func topics(page: Int, categoryId: String?, sort: String, query: String?) async throws -> ForumTopicPage {
        try await api.get(Endpoint.forumTopics(page: page, limit: forumPageLimit, categoryId: categoryId, sort: sort, query: query))
    }

    func following(page: Int, query: String?) async throws -> ForumTopicPage {
        try await api.get(Endpoint.forumFollowing(page: page, limit: forumPageLimit, query: query))
    }

    func topic(id: String, page: Int) async throws -> ForumTopicDetail {
        try await api.get(Endpoint.forumTopic(id, page: page, limit: forumPageLimit))
    }

    func replies(topicId: String, page: Int) async throws -> ForumReplyPage {
        try await api.get(Endpoint.forumReplies(topicId, page: page, limit: forumPageLimit))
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
