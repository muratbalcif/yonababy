package com.yonababy.app.feature.forum.state

import com.yonababy.app.feature.forum.model.ForumCategory
import com.yonababy.app.feature.forum.model.ForumPrompt
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumTopic

sealed interface ForumReward {
    data class Topic(val categoryId: String?, val title: String, val body: String) : ForumReward
    data class Reply(val body: String) : ForumReward
}

data class ForumThread(
    val items: List<ForumReply> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val open: Boolean = false,
    val loading: Boolean = false,
)

data class ForumUi(
    val place: ForumPlace = ForumPlace.Home,
    val tab: ForumTab = ForumTab.Latest,
    val query: String = "",
    val followBusy: Boolean = false,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val deleteTopicId: String? = null,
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
    val reward: ForumReward? = null,
    val editingTopic: Boolean = false,
    val editingReplyId: String? = null,
    val fields: ForumFields = ForumFields(),
    val liking: Set<String> = emptySet(),
    val replyStamp: Int = 0,
    val ownTopicIds: Set<String> = emptySet(),
    val ownReplyIds: Set<String> = emptySet(),
    val ownTopics: List<ForumTopic> = emptyList(),
    val threads: Map<String, ForumThread> = emptyMap(),
    val replyToId: String? = null,
    val replyToNickname: String? = null,
    val replyMissing: Boolean = false,
    val highlightReplyId: String? = null,
    val unreadNotices: Int = 0,
    val prompts: List<ForumPrompt> = emptyList(),
    val dailyPrompt: ForumPrompt? = null,
    val promptDraft: ForumPrompt? = null,
    val promptsError: String? = null,
)
