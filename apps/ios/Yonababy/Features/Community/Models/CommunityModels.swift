import Foundation

enum CommunityTab: String, CaseIterable, Identifiable {
    case latest
    case categories
    case popular
    case following

    var id: String { rawValue }

    var title: String {
        switch self {
        case .latest: L10n.communitymodelsSon
        case .categories: L10n.communitymodelsKategori
        case .popular: L10n.communitymodelsPopuler
        case .following: L10n.profileactivitymodelTakip
        }
    }
}

struct ForumCategory: Decodable, Identifiable, Equatable {
    var id: String
    var slug: String
    var name: String
    var description: String?
    var topicCount: Int

    init(id: String, slug: String, name: String, description: String? = nil, topicCount: Int = 0) {
        self.id = id
        self.slug = slug
        self.name = name
        self.description = description
        self.topicCount = topicCount
    }

    private enum CodingKeys: String, CodingKey {
        case id, slug, name, description, topicCount
    }

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        id = try box.decode(String.self, forKey: .id)
        slug = try box.decodeIfPresent(String.self, forKey: .slug) ?? ""
        name = try box.decode(String.self, forKey: .name)
        description = try box.decodeIfPresent(String.self, forKey: .description)
        topicCount = try box.decodeIfPresent(Int.self, forKey: .topicCount) ?? 0
    }
}

struct ForumCatalog: Decodable, Equatable {
    var notice: String?
    var categories: [ForumCategory]
}

struct ForumAuthor: Decodable, Equatable {
    var nickname: String
    var editorial: Bool

    init(nickname: String, editorial: Bool = false) {
        self.nickname = nickname
        self.editorial = editorial
    }

    private enum CodingKeys: String, CodingKey {
        case nickname, editorial
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        nickname = try container.decode(String.self, forKey: .nickname)
        editorial = try container.decodeIfPresent(Bool.self, forKey: .editorial) ?? false
    }
}

struct ForumCategoryRef: Decodable, Equatable {
    var id: String
    var name: String
    var slug: String
}

struct ForumTopic: Decodable, Identifiable, Equatable {
    var id: String
    var title: String
    var preview: String?
    var body: String?
    var category: ForumCategoryRef?
    var author: ForumAuthor
    var replyCount: Int
    var likeCount: Int
    var liked: Bool
    var pinned: Bool
    var resolved: Bool
    var followed: Bool

    init(
        id: String,
        title: String,
        preview: String? = nil,
        body: String? = nil,
        category: ForumCategoryRef? = nil,
        author: ForumAuthor = ForumAuthor(nickname: L10n.communitymodelsUye),
        replyCount: Int = 0,
        likeCount: Int = 0,
        liked: Bool = false,
        pinned: Bool = false,
        resolved: Bool = false,
        followed: Bool = false,
        status: String = "visible",
        unread: Bool = false,
        lastActivityAt: String? = nil,
        createdAt: String? = nil
    ) {
        self.id = id
        self.title = title
        self.preview = preview
        self.body = body
        self.category = category
        self.author = author
        self.replyCount = replyCount
        self.likeCount = likeCount
        self.liked = liked
        self.pinned = pinned
        self.resolved = resolved
        self.followed = followed
        self.status = status
        self.unread = unread
        self.lastActivityAt = lastActivityAt
        self.createdAt = createdAt
    }

    var status: String
    var unread: Bool
    var lastActivityAt: String?
    var createdAt: String?

    private enum CodingKeys: String, CodingKey {
        case id, title, preview, body, category, author, replyCount, likeCount, liked, pinned, resolved, followed, status, unread, lastActivityAt, createdAt
    }

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        id = try box.decode(String.self, forKey: .id)
        title = try box.decode(String.self, forKey: .title)
        preview = try box.decodeIfPresent(String.self, forKey: .preview)
        body = try box.decodeIfPresent(String.self, forKey: .body)
        category = try box.decodeIfPresent(ForumCategoryRef.self, forKey: .category)
        author = try box.decodeIfPresent(ForumAuthor.self, forKey: .author) ?? ForumAuthor(nickname: L10n.communitymodelsUye)
        replyCount = try box.decodeIfPresent(Int.self, forKey: .replyCount) ?? 0
        likeCount = try box.decodeIfPresent(Int.self, forKey: .likeCount) ?? 0
        liked = try box.decodeIfPresent(Bool.self, forKey: .liked) ?? false
        pinned = try box.decodeIfPresent(Bool.self, forKey: .pinned) ?? false
        resolved = try box.decodeIfPresent(Bool.self, forKey: .resolved) ?? false
        followed = try box.decodeIfPresent(Bool.self, forKey: .followed) ?? false
        status = try box.decodeIfPresent(String.self, forKey: .status) ?? "visible"
        unread = try box.decodeIfPresent(Bool.self, forKey: .unread) ?? false
        lastActivityAt = try box.decodeIfPresent(String.self, forKey: .lastActivityAt)
        createdAt = try box.decodeIfPresent(String.self, forKey: .createdAt)
    }
}

struct ForumTopicPage: Decodable, Equatable {
    var items: [ForumTopic]
    var page: Int
    var hasMore: Bool
}

struct ForumReply: Decodable, Identifiable, Equatable {
    var id: String
    var topicId: String?
    var body: String
    var author: ForumAuthor
    var likeCount: Int
    var liked: Bool
    var status: String
    var topicTitle: String?
    var read: Bool
    var replyCount: Int
    var createdAt: String?
    var parentReplyId: String?
    var targetNickname: String?

    init(
        id: String,
        topicId: String? = nil,
        body: String,
        author: ForumAuthor = ForumAuthor(nickname: L10n.communitymodelsUye),
        likeCount: Int = 0,
        liked: Bool = false,
        status: String = "visible",
        topicTitle: String? = nil,
        read: Bool = true,
        replyCount: Int = 0,
        createdAt: String? = nil,
        parentReplyId: String? = nil,
        targetNickname: String? = nil
    ) {
        self.id = id
        self.topicId = topicId
        self.body = body
        self.author = author
        self.likeCount = likeCount
        self.liked = liked
        self.status = status
        self.topicTitle = topicTitle
        self.read = read
        self.replyCount = replyCount
        self.createdAt = createdAt
        self.parentReplyId = parentReplyId
        self.targetNickname = targetNickname
    }

    private enum CodingKeys: String, CodingKey {
        case id, topicId, body, author, likeCount, liked, status, topicTitle, read, replyCount, createdAt, parentReplyId, targetNickname
    }

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        id = try box.decode(String.self, forKey: .id)
        topicId = try box.decodeIfPresent(String.self, forKey: .topicId)
        body = try box.decodeIfPresent(String.self, forKey: .body) ?? ""
        author = try box.decodeIfPresent(ForumAuthor.self, forKey: .author) ?? ForumAuthor(nickname: L10n.communitymodelsUye)
        likeCount = try box.decodeIfPresent(Int.self, forKey: .likeCount) ?? 0
        liked = try box.decodeIfPresent(Bool.self, forKey: .liked) ?? false
        status = try box.decodeIfPresent(String.self, forKey: .status) ?? "visible"
        topicTitle = try box.decodeIfPresent(String.self, forKey: .topicTitle)
        read = try box.decodeIfPresent(Bool.self, forKey: .read) ?? true
        replyCount = try box.decodeIfPresent(Int.self, forKey: .replyCount) ?? 0
        createdAt = try box.decodeIfPresent(String.self, forKey: .createdAt)
        parentReplyId = try box.decodeIfPresent(String.self, forKey: .parentReplyId)
        targetNickname = try box.decodeIfPresent(String.self, forKey: .targetNickname)
    }
}

struct ForumActivitySummary: Decodable, Equatable {
    var nickname: String?
    var topicCount: Int
    var replyCount: Int
    var unreadReplyCount: Int

    init(nickname: String? = nil, topicCount: Int = 0, replyCount: Int = 0, unreadReplyCount: Int = 0) {
        self.nickname = nickname
        self.topicCount = topicCount
        self.replyCount = replyCount
        self.unreadReplyCount = unreadReplyCount
    }
}

struct ForumTopicDetail: Decodable, Equatable {
    var notice: String?
    var topic: ForumTopic
    var replies: [ForumReply]
    var page: Int
    var hasMore: Bool
    var focus: ForumReply? = nil
}

struct ForumReplyPage: Decodable, Equatable {
    var items: [ForumReply]
    var page: Int
    var hasMore: Bool
}

struct ForumLikeResult: Decodable, Equatable {
    var liked: Bool
    var likeCount: Int
}

struct ForumFollowResult: Decodable, Equatable {
    var following: Bool
}

struct ForumReportResult: Decodable, Equatable {
    var status: String
}

struct ForumSelf: Decodable, Equatable {
    var nickname: String?
    var topics: [ForumTopic]
    var replies: [ForumReply]

    init(nickname: String?, topics: [ForumTopic] = [], replies: [ForumReply] = []) {
        self.nickname = nickname
        self.topics = topics
        self.replies = replies
    }

    private enum CodingKeys: String, CodingKey {
        case nickname, topics, replies
    }

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        nickname = try box.decodeIfPresent(String.self, forKey: .nickname)
        topics = try box.decodeIfPresent([ForumTopic].self, forKey: .topics) ?? []
        replies = try box.decodeIfPresent([ForumReply].self, forKey: .replies) ?? []
    }
}

struct ForumTopicPatch: Encodable, Equatable {
    var title: String
    var body: String
}

struct ForumTopicBody: Encodable, Equatable {
    var categoryId: String
    var title: String
    var body: String
}

struct ForumReplyBody: Encodable, Equatable {
    var body: String
    var parentReplyId: String? = nil

    private enum CodingKeys: String, CodingKey {
        case body, parentReplyId
    }

    func encode(to encoder: Encoder) throws {
        var box = encoder.container(keyedBy: CodingKeys.self)
        try box.encode(body, forKey: .body)
        try box.encodeIfPresent(parentReplyId, forKey: .parentReplyId)
    }
}

struct ForumTargetBody: Encodable, Equatable {
    var targetType: String
    var targetId: String
}

struct ForumReportBody: Encodable, Equatable {
    var targetType: String
    var targetId: String
    var reason: String
    var note: String?

    private enum CodingKeys: String, CodingKey {
        case targetType, targetId, reason, note
    }

    func encode(to encoder: Encoder) throws {
        var box = encoder.container(keyedBy: CodingKeys.self)
        try box.encode(targetType, forKey: .targetType)
        try box.encode(targetId, forKey: .targetId)
        try box.encode(reason, forKey: .reason)
        if let note, !note.isEmpty {
            try box.encode(note, forKey: .note)
        }
    }
}

struct ForumNicknameBody: Encodable, Equatable {
    var nickname: String
}
