package com.yonababy.app.feature.profile.state

import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumTopic

enum class ProfileCommunityTab {
    Replies,
    Topics,
    Comments,
    Following,
}

data class ProfileCommunityUi(
    val guest: Boolean = true,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val nickname: String? = null,
    val topicCount: Int = 0,
    val replyCount: Int = 0,
    val unreadReplyCount: Int = 0,
    val tab: ProfileCommunityTab = ProfileCommunityTab.Replies,
    val topics: List<ForumTopic> = emptyList(),
    val comments: List<ForumReply> = emptyList(),
    val replies: List<ForumReply> = emptyList(),
    val following: List<ForumTopic> = emptyList(),
    val hasMore: Boolean = false,
    val ready: Boolean = false,
)
