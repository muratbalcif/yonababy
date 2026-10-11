package com.yonababy.app.feature.forum

import com.yonababy.app.feature.forum.domain.ForumRepository
import com.yonababy.app.feature.forum.domain.ForumRewardGate
import com.yonababy.app.feature.forum.model.ForumCatalog
import com.yonababy.app.feature.forum.model.ForumLikeResult
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumReplyPage
import com.yonababy.app.feature.forum.model.ForumSelf
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.ForumTopicDetail
import com.yonababy.app.feature.forum.model.ForumTopicPage
import com.yonababy.app.feature.forum.presentation.ForumEvent
import com.yonababy.app.feature.forum.viewmodel.ForumViewModel
import com.yonababy.app.logging.AppError
import com.yonababy.app.logging.AppErrorType
import com.yonababy.app.logging.AppResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ForumViewModelTest {
    private val repliesGate = CompletableDeferred<ForumReplyPage>()
    private val forum = FakeForum(repliesGate)
    private val model = ForumViewModel(forum, NeverReward())

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadListsTopicsForAnAccount() {
        model.sync(isGuest = false, accountId = "user")
        assertEquals(1, forum.categoryCalls)
        assertEquals(1, forum.topicCalls)
        assertEquals(1, model.state.value.topics.size)
        assertFalse(model.state.value.loading)
    }

    @Test
    fun guestCannotCreateAndMissingTopicStaysHidden() {
        model.sync(isGuest = true, accountId = "guest")
        model.requestCompose(true)
        assertTrue(model.state.value.accountPrompt)
        assertEquals(0, forum.createCalls)
        forum.failure = AppError(AppErrorType.NotFound, "yok", "HTTP 404", 404)
        model.onEvent(ForumEvent.OpenTopic("gone"))
        assertTrue(model.state.value.topicMissing)
    }

    @Test
    fun serverErrorKeepsAUserMessage() {
        forum.failure = AppError(AppErrorType.Server, "Sunucuya şu anda ulaşılamıyor.", "HTTP 500", 500)
        model.sync(isGuest = false, accountId = "user")
        assertEquals("Sunucuya şu anda ulaşılamıyor.", model.state.value.error)
    }

    @Test
    fun replyPageDoesNotStartTwice() {
        forum.failure = null
        model.sync(isGuest = false, accountId = "user")
        forum.failure = null
        model.openTopic("topic-1")
        model.loadMoreReplies()
        model.loadMoreReplies()
        assertEquals(1, forum.replyCalls)
        repliesGate.complete(ForumReplyPage(emptyList(), 2, false))
    }

    @Test
    fun guestCannotReplyAndAFailedSendKeepsTheTarget() {
        model.sync(isGuest = true, accountId = "guest")
        model.openTopic("topic-1")
        model.replyTo("root-1", "Ada")
        model.sendReply(true, "merhaba")
        assertTrue(model.state.value.accountPrompt)
        assertEquals(0, forum.createCalls)
        assertEquals("root-1", model.state.value.replyToId)
    }

    @Test
    fun replyToACommentStaysInThatThread() {
        forum.selfNickname = "Ada"
        model.sync(isGuest = false, accountId = "user")
        model.openTopic("topic-1")
        model.replyTo("root-1", "Ada")
        model.sendReply(false, "yanıt")
        assertEquals("root-1", forum.createdParent)
        assertEquals(1, model.state.value.threads["root-1"]?.items?.size)
        assertEquals(null, model.state.value.replyToId)
        forum.failure = AppError(AppErrorType.Network, "Bağlantı yok.", "offline", null)
        model.replyTo("root-1", "Ada")
        model.sendReply(false, "yeniden")
        assertEquals("root-1", model.state.value.replyToId)
        assertFalse(model.state.value.busy)
    }
}

private class NeverReward : ForumRewardGate {
    override fun topicNeedsReward(userId: String, adsEnabled: Boolean) = false
    override fun replyNeedsReward(userId: String, adsEnabled: Boolean) = false
    override fun commitTopic(userId: String, adsEnabled: Boolean, rewarded: Boolean) = Unit
    override fun commitReply(userId: String, adsEnabled: Boolean, rewarded: Boolean) = Unit
}

private class FakeForum(private val repliesGate: CompletableDeferred<ForumReplyPage>) : ForumRepository {
    var failure: AppError? = null
    var categoryCalls = 0
    var topicCalls = 0
    var createCalls = 0
    var replyCalls = 0

    override suspend fun categories(): AppResult<ForumCatalog> {
        categoryCalls += 1
        return ok(ForumCatalog("notice", emptyList()))
    }

    override suspend fun topics(categoryId: String?, page: Int, sort: String?, query: String?): AppResult<ForumTopicPage> {
        topicCalls += 1
        return ok(ForumTopicPage(listOf(sampleTopic()), page, false))
    }

    override suspend fun following(page: Int, query: String) = ok(ForumTopicPage(emptyList(), page, false))
    var createdParent: String? = null
    var selfNickname: String? = null

    override suspend fun topic(id: String, focusReplyId: String?): AppResult<ForumTopicDetail> = ok(ForumTopicDetail(null, sampleTopic(), emptyList(), 1, true))
    override suspend fun replies(topicId: String, page: Int, parentReplyId: String?, rootsOnly: Boolean): AppResult<ForumReplyPage> {
        replyCalls += 1
        return ok(repliesGate.await())
    }

    override suspend fun createTopic(categoryId: String, title: String, body: String): AppResult<ForumTopic> {
        createCalls += 1
        return ok(sampleTopic())
    }

    override suspend fun updateTopic(id: String, title: String, body: String) = ok(sampleTopic())
    override suspend fun deleteTopic(id: String) = ok(Unit)
    override suspend fun createReply(topicId: String, body: String, parentReplyId: String?): AppResult<ForumReply> {
        createdParent = parentReplyId
        return ok(sampleReply().copy(parentReplyId = parentReplyId, id = "child-1"))
    }
    override suspend fun updateReply(id: String, body: String) = ok(sampleReply())
    override suspend fun deleteReply(id: String) = ok(Unit)
    override suspend fun like(targetType: String, targetId: String, liked: Boolean) = ok(ForumLikeResult(true, 1))
    override suspend fun report(targetType: String, targetId: String, reason: String, note: String) = ok(Unit)
    override suspend fun follow(id: String) = ok(true)
    override suspend fun unfollow(id: String) = ok(false)
    override suspend fun me() = ok(ForumSelf(selfNickname, emptyList(), emptyList()))
    override suspend fun activitySummary() = ok(com.yonababy.app.feature.forum.model.ForumActivitySummary(selfNickname, 0, 0, 0))
    override suspend fun myTopics(page: Int) = ok(ForumTopicPage(emptyList(), page, false))
    override suspend fun myComments(page: Int) = ok(ForumReplyPage(emptyList(), page, false))
    override suspend fun directReplies(page: Int) = ok(ForumReplyPage(emptyList(), page, false))
    override suspend fun myFollowing(page: Int) = ok(ForumTopicPage(emptyList(), page, false))
    override suspend fun saveNickname(nickname: String) = ok(nickname)

    private fun <T> ok(value: T): AppResult<T> {
        val error = failure
        return if (error == null) AppResult.Success(value) else AppResult.Error(error)
    }

    private fun sampleTopic() = ForumTopic(
        id = "topic-1",
        title = "Konu",
        body = "Metin",
        status = "visible",
        categoryId = "cat",
        categoryName = "Genel",
        nickname = "Defne",
        replyCount = 0,
        likeCount = 0,
        liked = false,
        lastActivityAt = "2026-10-08T12:00:00Z",
        createdAt = "2026-10-08T12:00:00Z",
    )

    private fun sampleReply() = ForumReply("reply-1", "topic-1", "Yanıt", "visible", "Ali", 0, false, "2026-10-08T12:00:00Z")
}
