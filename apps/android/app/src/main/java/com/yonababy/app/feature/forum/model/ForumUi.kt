package com.yonababy.app.feature.forum.model

enum class ForumPlace { Home, Category, Topic, Compose, Nickname }

enum class ForumTab { Latest, Categories, Popular, Following }

data class ForumTarget(val type: String, val id: String)

data class ForumFields(
    val category: String? = null,
    val title: String? = null,
    val body: String? = null,
    val nickname: String? = null,
    val note: String? = null,
)

data class ForumUi(
    val place: ForumPlace = ForumPlace.Home,
    val tab: ForumTab = ForumTab.Latest,
    val query: String = "",
    val followBusy: Boolean = false,
    val loading: Boolean = true,
    val busy: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val notice: String? = null,
    val categories: List<ForumCategory> = emptyList(),
    val topics: List<ForumTopic> = emptyList(),
    val topicPage: Int = 1,
    val topicHasMore: Boolean = false,
    val categoryId: String? = null,
    val categoryName: String = "",
    val topic: ForumTopic? = null,
    val topicMissing: Boolean = false,
    val replies: List<ForumReply> = emptyList(),
    val replyPage: Int = 1,
    val replyHasMore: Boolean = false,
    val nickname: String? = null,
    val accountPrompt: Boolean = false,
    val report: ForumTarget? = null,
    val confirmDeleteTopic: Boolean = false,
    val confirmDeleteReplyId: String? = null,
    val editingTopic: Boolean = false,
    val editingReplyId: String? = null,
    val fields: ForumFields = ForumFields(),
    val liking: Set<String> = emptySet(),
    val replyStamp: Int = 0,
    val ownTopicIds: Set<String> = emptySet(),
    val ownReplyIds: Set<String> = emptySet(),
    val ownTopics: List<ForumTopic> = emptyList(),
)
