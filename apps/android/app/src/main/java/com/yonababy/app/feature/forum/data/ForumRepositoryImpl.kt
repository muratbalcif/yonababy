package com.yonababy.app.feature.forum.data

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.forum.domain.ForumRepository
import com.yonababy.app.feature.forum.model.ForumActivitySummary
import com.yonababy.app.feature.forum.model.ForumPromptBoard
import com.yonababy.app.feature.forum.model.forumPromptsNeedFetch
import com.yonababy.app.feature.forum.model.forumPromptsOffline
import com.yonababy.app.feature.forum.model.istanbulForumDay
import com.yonababy.app.feature.forum.model.ForumCatalog
import com.yonababy.app.feature.forum.model.ForumLikeResult
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumReplyPage
import com.yonababy.app.feature.forum.model.ForumSelf
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.ForumTopicDetail
import com.yonababy.app.feature.forum.model.ForumTopicPage
import com.yonababy.app.logging.AppError
import com.yonababy.app.logging.AppErrorType
import com.yonababy.app.logging.AppLogger
import com.yonababy.app.logging.AppResult
import com.yonababy.app.logging.LogTags
import com.yonababy.app.logging.toAppError
import com.yonababy.app.session.SessionManager
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ForumRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
    private val logger: AppLogger,
    private val promptStore: ForumPromptStore,
) : ForumRepository {
    override suspend fun categories(): AppResult<ForumCatalog> = call("categories") {
        session.requireSession { api.forumCategories() }
    }

    override suspend fun prompts(): AppResult<ForumPromptBoard> {
        val today = istanbulForumDay()
        val cached = promptStore.read()
        if (cached != null && !forumPromptsNeedFetch(cached.day, today)) {
            return AppResult.Success(cached)
        }
        return when (val remote = call("prompts") { session.requireSession { api.forumPrompts() } }) {
            is AppResult.Success -> {
                val board = remote.data.copy(day = remote.data.day.ifBlank { today })
                promptStore.save(board)
                AppResult.Success(board)
            }
            is AppResult.Error -> forumPromptsOffline(cached, today)?.let { AppResult.Success(it) } ?: remote
        }
    }

    override suspend fun topics(categoryId: String?, page: Int, sort: String?, query: String?): AppResult<ForumTopicPage> =
        call("topics") { session.requireSession { api.forumTopics(categoryId, page, sort, query) } }.also { result ->
            if (result is AppResult.Success) {
                logger.info(
                    LogTags.FORUM,
                    "event=topics_loaded count=${result.data.items.size} page=${result.data.page} hasMore=${result.data.hasMore}",
                )
            }
        }

    override suspend fun following(page: Int, query: String): AppResult<ForumTopicPage> = call("following") {
        session.requireSession { api.forumFollowing(page, query.takeIf { it.isNotBlank() }) }
    }

    override suspend fun topic(id: String, focusReplyId: String?): AppResult<ForumTopicDetail> = call("topic") {
        session.requireSession { api.forumTopic(id, focusReplyId) }
    }

    override suspend fun replies(topicId: String, page: Int, parentReplyId: String?, rootsOnly: Boolean): AppResult<ForumReplyPage> = call("replies") {
        session.requireSession { api.forumReplies(topicId, page, parentReplyId, rootsOnly) }
    }

    override suspend fun createTopic(categoryId: String, title: String, body: String): AppResult<ForumTopic> = call("create_topic") {
        session.requireSession { api.createForumTopic(categoryId, title, body) }
    }

    override suspend fun updateTopic(id: String, title: String, body: String): AppResult<ForumTopic> = call("update_topic") {
        session.requireSession { api.updateForumTopic(id, title, body) }
    }

    override suspend fun deleteTopic(id: String): AppResult<Unit> = empty("delete_topic") {
        session.requireSession { api.deleteForumTopic(id) }
    }

    override suspend fun createReply(topicId: String, body: String, parentReplyId: String?): AppResult<ForumReply> = call("create_reply") {
        session.requireSession { api.createForumReply(topicId, body, parentReplyId) }
    }

    override suspend fun updateReply(id: String, body: String): AppResult<ForumReply> = call("update_reply") {
        session.requireSession { api.updateForumReply(id, body) }
    }

    override suspend fun deleteReply(id: String): AppResult<Unit> = empty("delete_reply") {
        session.requireSession { api.deleteForumReply(id) }
    }

    override suspend fun like(targetType: String, targetId: String, liked: Boolean): AppResult<ForumLikeResult> = call("like") {
        session.requireSession {
            if (liked) api.unlikeForum(targetType, targetId) else api.likeForum(targetType, targetId)
        }
    }

    override suspend fun report(targetType: String, targetId: String, reason: String, note: String): AppResult<Unit> = call("report") {
        session.requireSession { api.reportForum(targetType, targetId, reason, note) }
    }

    override suspend fun follow(id: String): AppResult<Boolean> = call("follow") {
        session.requireSession { api.followForumTopic(id) }
    }

    override suspend fun unfollow(id: String): AppResult<Boolean> = call("unfollow") {
        session.requireSession { api.unfollowForumTopic(id) }
    }

    override suspend fun activitySummary(): AppResult<ForumActivitySummary> = call("activity_summary") {
        session.requireSession { api.forumActivitySummary() }
    }

    override suspend fun myTopics(page: Int): AppResult<ForumTopicPage> = call("my_topics") {
        session.requireSession { api.forumMyTopics(page) }
    }

    override suspend fun myComments(page: Int): AppResult<ForumReplyPage> = call("my_comments") {
        session.requireSession { api.forumMyComments(page) }
    }

    override suspend fun directReplies(page: Int): AppResult<ForumReplyPage> = call("direct_replies") {
        session.requireSession { api.forumDirectReplies(page) }
    }

    override suspend fun myFollowing(page: Int): AppResult<ForumTopicPage> = call("my_following") {
        session.requireSession { api.forumMyFollowing(page) }
    }

    override suspend fun me(): AppResult<ForumSelf> = call("me") {
        session.requireSession {
            val topics = linkedMapOf<String, ForumTopic>()
            val replies = linkedMapOf<String, ForumReply>()
            var nickname: String? = null
            var page = 1
            while (page <= 10) {
                val part = api.forumMe(page)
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
        session.requireSession { api.saveForumNickname(nickname) }
    }

    private suspend fun empty(event: String, block: suspend () -> Unit): AppResult<Unit> = try {
        call(event, block)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        logger.error(LogTags.FORUM, "event=${event}_failed errorType=unknown")
        AppResult.Error(AppError(AppErrorType.Server, localized("loc_networkcall_islem_tamamlanamadi"), error.javaClass.simpleName))
    }

    private suspend fun <T> call(event: String, block: suspend () -> T): AppResult<T> = try {
        AppResult.Success(block())
    } catch (error: ApiException) {
        val app = error.toAppError()
        logger.error(LogTags.FORUM, "event=${event}_failed errorType=${app.type} status=${app.status}")
        AppResult.Error(app)
    }
}
