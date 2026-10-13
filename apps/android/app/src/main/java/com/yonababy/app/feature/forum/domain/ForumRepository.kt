package com.yonababy.app.feature.forum.domain

import com.yonababy.app.feature.forum.model.ForumActivitySummary
import com.yonababy.app.feature.forum.model.ForumPromptBoard
import com.yonababy.app.feature.forum.model.ForumCatalog
import com.yonababy.app.feature.forum.model.ForumLikeResult
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumReplyPage
import com.yonababy.app.feature.forum.model.ForumSelf
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.ForumTopicDetail
import com.yonababy.app.feature.forum.model.ForumTopicPage
import com.yonababy.app.logging.AppResult

interface ForumRepository {
    suspend fun categories(): AppResult<ForumCatalog>
    suspend fun prompts(): AppResult<ForumPromptBoard>
    suspend fun topics(categoryId: String?, page: Int, sort: String? = null, query: String? = null): AppResult<ForumTopicPage>
    suspend fun following(page: Int, query: String): AppResult<ForumTopicPage>
    suspend fun topic(id: String, focusReplyId: String? = null): AppResult<ForumTopicDetail>
    suspend fun replies(topicId: String, page: Int, parentReplyId: String? = null, rootsOnly: Boolean = false): AppResult<ForumReplyPage>
    suspend fun createTopic(categoryId: String, title: String, body: String): AppResult<ForumTopic>
    suspend fun updateTopic(id: String, title: String, body: String): AppResult<ForumTopic>
    suspend fun deleteTopic(id: String): AppResult<Unit>
    suspend fun createReply(topicId: String, body: String, parentReplyId: String? = null): AppResult<ForumReply>
    suspend fun updateReply(id: String, body: String): AppResult<ForumReply>
    suspend fun deleteReply(id: String): AppResult<Unit>
    suspend fun like(targetType: String, targetId: String, liked: Boolean): AppResult<ForumLikeResult>
    suspend fun report(targetType: String, targetId: String, reason: String, note: String): AppResult<Unit>
    suspend fun follow(id: String): AppResult<Boolean>
    suspend fun unfollow(id: String): AppResult<Boolean>
    suspend fun me(): AppResult<ForumSelf>
    suspend fun activitySummary(): AppResult<ForumActivitySummary>
    suspend fun myTopics(page: Int): AppResult<ForumTopicPage>
    suspend fun myComments(page: Int): AppResult<ForumReplyPage>
    suspend fun directReplies(page: Int): AppResult<ForumReplyPage>
    suspend fun myFollowing(page: Int): AppResult<ForumTopicPage>
    suspend fun saveNickname(nickname: String): AppResult<String>
}
