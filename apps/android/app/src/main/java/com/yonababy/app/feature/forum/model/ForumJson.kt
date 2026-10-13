package com.yonababy.app.feature.forum.model

data class ForumCategory(
    val id: String,
    val name: String,
    val description: String?,
    val topicCount: Int = 0,
)

data class ForumTopic(
    val id: String,
    val title: String,
    val body: String?,
    val preview: String? = null,
    val status: String,
    val categoryId: String,
    val categoryName: String,
    val nickname: String,
    val replyCount: Int,
    val likeCount: Int,
    val liked: Boolean,
    val lastActivityAt: String,
    val createdAt: String,
    val pinned: Boolean = false,
    val resolved: Boolean = false,
    val followed: Boolean = false,
    val unread: Boolean = false,
    val editorial: Boolean = false,
)

data class ForumReply(
    val id: String,
    val topicId: String,
    val body: String,
    val status: String,
    val nickname: String,
    val likeCount: Int,
    val liked: Boolean,
    val createdAt: String,
    val parentReplyId: String? = null,
    val targetNickname: String? = null,
    val replyCount: Int = 0,
    val topicTitle: String? = null,
    val read: Boolean = true,
    val editorial: Boolean = false,
)

data class ForumCatalog(
    val notice: String?,
    val categories: List<ForumCategory>,
)

data class ForumTopicPage(
    val items: List<ForumTopic>,
    val page: Int,
    val hasMore: Boolean,
)

data class ForumTopicDetail(
    val notice: String?,
    val topic: ForumTopic,
    val replies: List<ForumReply>,
    val page: Int,
    val hasMore: Boolean,
    val focus: ForumReply? = null,
)

data class ForumReplyPage(
    val items: List<ForumReply>,
    val page: Int,
    val hasMore: Boolean,
)

data class ForumLikeResult(val liked: Boolean, val likeCount: Int)

data class ForumActivitySummary(
    val nickname: String?,
    val topicCount: Int,
    val replyCount: Int,
    val unreadReplyCount: Int,
)

data class ForumSelf(
    val nickname: String?,
    val topics: List<ForumTopic>,
    val replies: List<ForumReply>,
) {
    val topicIds: Set<String> = topics.map { it.id }.toSet()
    val replyIds: Set<String> = replies.map { it.id }.toSet()
}

