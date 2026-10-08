package com.yonababy.app.feature.forum.data

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.forum.domain.ForumRepository
import com.yonababy.app.feature.forum.model.ForumCatalog
import com.yonababy.app.feature.forum.model.ForumLikeResult
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumReplyPage
import com.yonababy.app.feature.forum.model.ForumSelf
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.ForumTopicDetail
import com.yonababy.app.feature.forum.model.ForumTopicPage
import com.yonababy.app.logging.AppLogger
import com.yonababy.app.logging.AppResult
import com.yonababy.app.logging.LogTags
import com.yonababy.app.logging.toAppError
import com.yonababy.app.session.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ForumRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionRepository,
    private val logger: AppLogger,
) : ForumRepository {
    override suspend fun categories(): AppResult<ForumCatalog> = call("categories") {
        session.withAccess { api.forumCategories(it) }
    }

    override suspend fun topics(categoryId: String?, page: Int, sort: String?, query: String?): AppResult<ForumTopicPage> =
        call("topics") { session.withAccess { api.forumTopics(it, categoryId, page, sort, query) } }.also { result ->
            if (result is AppResult.Success) {
                logger.info(
                    LogTags.FORUM,
                    "event=topics_loaded count=${result.data.items.size} page=${result.data.page} hasMore=${result.data.hasMore}",
                )
            }
        }

    override suspend fun following(page: Int, query: String): AppResult<ForumTopicPage> = call("following") {
        session.withAccess { api.forumFollowing(it, page, query.takeIf { it.isNotBlank() }) }
    }

    override suspend fun topic(id: String): AppResult<ForumTopicDetail> = call("topic") {
        session.withAccess { api.forumTopic(it, id) }
    }

    override suspend fun replies(topicId: String, page: Int): AppResult<ForumReplyPage> = call("replies") {
        session.withAccess { api.forumReplies(it, topicId, page) }
    }

    override suspend fun createTopic(categoryId: String, title: String, body: String): AppResult<ForumTopic> = call("create_topic") {
        session.withAccess { api.createForumTopic(it, categoryId, title, body) }
    }

    override suspend fun updateTopic(id: String, title: String, body: String): AppResult<ForumTopic> = call("update_topic") {
        session.withAccess { api.updateForumTopic(it, id, title, body) }
    }

    override suspend fun deleteTopic(id: String): AppResult<Unit> = call("delete_topic") {
        session.withAccess { api.deleteForumTopic(it, id) }
    }

    override suspend fun createReply(topicId: String, body: String): AppResult<ForumReply> = call("create_reply") {
        session.withAccess { api.createForumReply(it, topicId, body) }
    }

    override suspend fun updateReply(id: String, body: String): AppResult<ForumReply> = call("update_reply") {
        session.withAccess { api.updateForumReply(it, id, body) }
    }

    override suspend fun deleteReply(id: String): AppResult<Unit> = call("delete_reply") {
        session.withAccess { api.deleteForumReply(it, id) }
    }

    override suspend fun like(targetType: String, targetId: String, liked: Boolean): AppResult<ForumLikeResult> = call("like") {
        session.withAccess { token ->
            if (liked) api.unlikeForum(token, targetType, targetId) else api.likeForum(token, targetType, targetId)
        }
    }

    override suspend fun report(targetType: String, targetId: String, reason: String, note: String): AppResult<Unit> = call("report") {
        session.withAccess { api.reportForum(it, targetType, targetId, reason, note) }
    }

    override suspend fun follow(id: String): AppResult<Boolean> = call("follow") {
        session.withAccess { api.followForumTopic(it, id) }
    }

    override suspend fun unfollow(id: String): AppResult<Boolean> = call("unfollow") {
        session.withAccess { api.unfollowForumTopic(it, id) }
    }

    override suspend fun me(): AppResult<ForumSelf> = call("me") {
        session.withAccess { token ->
            val topics = linkedMapOf<String, ForumTopic>()
            val replies = linkedMapOf<String, ForumReply>()
            var nickname: String? = null
            var page = 1
            while (page <= 10) {
                val part = api.forumMe(token, page)
                nickname = part.nickname
                val topicCount = topics.size
                val replyCount = replies.size
                part.topics.forEach { topics[it.id] = it }
                part.replies.forEach { replies[it.id] = it }
                val topicsDone = part.topics.size < 20
                val repliesDone = part.replies.size < 20
                if ((topicsDone && repliesDone) || (topics.size == topicCount && replies.size == replyCount)) break
                page += 1
            }
            ForumSelf(nickname, topics.values.toList(), replies.values.toList())
        }
    }

    override suspend fun saveNickname(nickname: String): AppResult<String> = call("nickname") {
        session.withAccess { api.saveForumNickname(it, nickname) }
    }

    private suspend fun <T> call(event: String, block: suspend () -> T): AppResult<T> = try {
        AppResult.Success(block())
    } catch (error: ApiException) {
        val app = error.toAppError()
        logger.error(LogTags.FORUM, "event=${event}_failed errorType=${app.type} status=${app.status}")
        AppResult.Error(app)
    }
}
