package com.yonababy.app.feature.forum.viewmodel

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.forum.state.ForumFields
import com.yonababy.app.feature.forum.state.ForumPlace
import com.yonababy.app.feature.forum.state.ForumTab
import com.yonababy.app.feature.forum.state.ForumTarget
import com.yonababy.app.feature.forum.presentation.ForumActions
import com.yonababy.app.feature.forum.presentation.ForumEvent
import com.yonababy.app.feature.forum.domain.ForumRepository
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.forum.domain.ForumRewardGate
import com.yonababy.app.feature.forum.state.ForumReward
import com.yonababy.app.feature.forum.state.ForumThread
import com.yonababy.app.feature.forum.state.ForumUi

import com.yonababy.app.ui.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.analytics.Analytics
import com.yonababy.app.analytics.AnalyticsEvent
import com.yonababy.app.analytics.NoOpAnalytics
import com.yonababy.app.analytics.analyticsReason
import com.yonababy.app.feature.forum.model.ForumCategory
import com.yonababy.app.feature.forum.model.ForumPrompt
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.forumBodyError
import com.yonababy.app.feature.forum.model.forumErrorField
import com.yonababy.app.feature.forum.model.forumPublicError
import com.yonababy.app.feature.forum.model.forumNicknameError
import com.yonababy.app.feature.forum.model.forumNoteError
import com.yonababy.app.feature.forum.model.forumShouldLoad
import com.yonababy.app.feature.forum.model.forumTitleError
import com.yonababy.app.feature.forum.model.appendForumPage
import com.yonababy.app.logging.AppError
import com.yonababy.app.logging.AppErrorType
import com.yonababy.app.logging.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class TopicSlice(
    val query: String = "",
    val items: List<ForumTopic> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val loaded: Boolean = false,
)

private sealed interface ForumIntent {
    data object Compose : ForumIntent
    data class Prompt(val prompt: ForumPrompt) : ForumIntent
    data class Reply(val body: String) : ForumIntent
    data class Like(val type: String, val id: String) : ForumIntent
    data class Report(val type: String, val id: String) : ForumIntent
}

@HiltViewModel
class ForumViewModel @Inject constructor(
    private val forum: ForumRepository,
    private val rewards: ForumRewardGate,
    private val analytics: Analytics = NoOpAnalytics,
    private val notices: NotificationRepository = SilentForumNotices,
) : ViewModel(), ForumActions {
    private val stateFlow = MutableStateFlow(ForumUi())
    val state: StateFlow<ForumUi> = stateFlow
    private val trail = ArrayDeque<ForumPlace>()
    private var guest = true
    private var started = false
    private var userId = ""
    private var adsOn = false
    private var pending: ForumIntent? = null
    private var heldPrompt: ForumPrompt? = null
    private var requestedTopicId: String? = null
    private var pendingFocusReplyId: String? = null
    private var topicsInFlight = false
    private var feedGeneration = 0
    private var repliesInFlight = false
    private var topicGeneration = 0
    private val slices = mutableMapOf<ForumTab, TopicSlice>()

    fun onEvent(event: ForumEvent) {
        when (event) {
            ForumEvent.Refresh -> if (stateFlow.value.place == ForumPlace.Home) loadHome() else stateFlow.value.topic?.id?.let { loadTopic(it) }
            is ForumEvent.OpenTopic -> openTopic(event.id)
            is ForumEvent.CreateTopic -> publish(event.categoryId, event.title, event.body)
            is ForumEvent.CreateReply -> sendReply(event.guest, event.body)
            is ForumEvent.DeleteReply -> {
                askDeleteReply(event.id)
                deleteReply()
            }
            ForumEvent.DeleteTopic -> deleteTopic()
            is ForumEvent.Like -> toggleLike(event.guest, event.type, event.id)
            is ForumEvent.Report -> {
                requestReport(event.guest, event.type, event.id)
                submitReport(event.reason, event.note)
            }
        }
    }

    override fun setAdsEnabled(enabled: Boolean) {
        adsOn = enabled
    }

    fun requestTopic(id: String, replyId: String? = null) {
        pendingFocusReplyId = replyId?.takeIf { it.isNotBlank() }
        if (!started) {
            requestedTopicId = id
            return
        }
        openTopic(id)
    }

    override fun sync(isGuest: Boolean, accountId: String) {
        val switched = started && accountId != userId
        val upgraded = started && guest && !isGuest && accountId == userId
        guest = isGuest
        userId = accountId
        if (!started || switched) {
            val kept = heldPrompt
            started = true
            trail.clear()
            slices.clear()
            pending = null
            stateFlow.value = ForumUi(promptDraft = kept)
            refreshUnread()
            if (!openRequestedTopic()) loadHome()
            if (!isGuest && kept != null) {
                viewModelScope.launch {
                    refreshSelf()
                    if (stateFlow.value.nickname.isNullOrBlank()) {
                        pending = ForumIntent.Prompt(kept)
                        openNickname()
                    } else {
                        openPrompt(kept)
                    }
                }
            }
            return
        }
        refreshUnread()
        if (upgraded) {
            stateFlow.update { it.copy(accountPrompt = false) }
            viewModelScope.launch {
                refreshSelf()
                if (stateFlow.value.place == ForumPlace.Home && stateFlow.value.tab == ForumTab.Following) {
                    fetchFeed(reset = true)
                }
                val intent = pending
                if (intent != null && stateFlow.value.nickname.isNullOrBlank()) {
                    openNickname()
                } else if (intent != null) {
                    pending = null
                    resume(intent)
                }
            }
            return
        }
        if (stateFlow.value.place == ForumPlace.Home) loadHome()
    }

    private fun refreshUnread() {
        viewModelScope.launch {
            val count = runCatching { notices.unreadNotificationCount() }.getOrDefault(0)
            stateFlow.update { it.copy(unreadNotices = count) }
        }
    }

    override fun back(): Boolean {
        val previous = trail.removeLastOrNull() ?: return false
        pending = null
        heldPrompt = null
        stateFlow.update {
            it.copy(
                place = previous,
                promptDraft = null,
                error = null,
                message = null,
                fields = ForumFields(),
                accountPrompt = false,
                report = null,
                editingTopic = false,
                editingReplyId = null,
                confirmDeleteTopic = false,
                confirmDeleteReplyId = null,
                topicMissing = false,
            )
        }
        when (previous) {
            ForumPlace.Home -> loadHome()
            ForumPlace.Category -> loadTopics(reset = true)
            ForumPlace.Topic -> stateFlow.value.topic?.id?.let { loadTopic(it) }
            else -> Unit
        }
        return true
    }

    override fun selectTab(tab: ForumTab) {
        if (stateFlow.value.tab == tab) return
        stateFlow.update { it.copy(tab = tab, error = null) }
        showTab(tab)
    }

    override fun setQuery(value: String) {
        val query = value.trim()
        val previous = stateFlow.value.query
        if (previous == query) return
        if (previous.isBlank() && query.length >= 2) {
            analytics.track(AnalyticsEvent.SearchPerformed("forum"))
        }
        stateFlow.update { it.copy(query = query, error = null) }
        if (stateFlow.value.place != ForumPlace.Home) return
        showTab(stateFlow.value.tab)
    }

    override fun loadMore() {
        if (stateFlow.value.place == ForumPlace.Category) loadTopics(reset = false) else loadFeed(reset = false)
    }

    override fun loadHome() {
        loadPrompts()
        viewModelScope.launch {
            val warm = stateFlow.value.categories.isNotEmpty()
            stateFlow.update { it.copy(loading = !warm, refreshing = warm, error = null, categoryId = null) }
            try {
                val catalog = take { forum.categories() }
                stateFlow.update { it.copy(notice = catalog.notice, categories = catalog.categories) }
                val tab = stateFlow.value.tab
                if (tab == ForumTab.Categories || (tab == ForumTab.Following && guest)) {
                    stateFlow.update { it.copy(loading = false, topics = if (tab == ForumTab.Following) emptyList() else it.topics, topicHasMore = false) }
                } else {
                    val generation = ++feedGeneration
                    topicsInFlight = true
                    try {
                        fetchFeed(reset = true, generation)
                    } finally {
                        if (generation == feedGeneration) topicsInFlight = false
                    }
                }
                refreshSelf()
            } catch (error: ForumFailure) {
                fail(error.error)
            } finally {
                stateFlow.update { it.copy(refreshing = false) }
            }
        }
    }

    private fun showTab(tab: ForumTab) {
        if (tab == ForumTab.Categories) {
            stateFlow.update { it.copy(loading = false) }
            return
        }
        if (tab == ForumTab.Following && guest) {
            stateFlow.update { it.copy(loading = false, topics = emptyList(), topicHasMore = false) }
            return
        }
        val query = stateFlow.value.query
        val slice = slices[tab]
        val loaded = slice != null && slice.loaded && slice.query == query
        if (!forumShouldLoad(tab, loaded, guest) && slice != null) {
            stateFlow.update {
                it.copy(loading = false, topics = slice.items, topicPage = slice.page, topicHasMore = slice.hasMore, error = null)
            }
            return
        }
        loadFeed(reset = true)
    }

    private fun loadFeed(reset: Boolean) {
        if (topicsInFlight && !reset) return
        val tab = stateFlow.value.tab
        if (!forumShouldLoad(tab, false, guest) && tab == ForumTab.Following) return
        if (tab == ForumTab.Categories) return
        if (!reset && !stateFlow.value.topicHasMore) return
        val generation = ++feedGeneration
        topicsInFlight = true
        viewModelScope.launch {
            try {
                fetchFeed(reset, generation)
            } catch (error: ForumFailure) {
                fail(error.error)
            } finally {
                if (generation == feedGeneration) topicsInFlight = false
            }
        }
    }

    private suspend fun fetchFeed(reset: Boolean, generation: Int = feedGeneration) {
        val tab = stateFlow.value.tab
        val query = stateFlow.value.query
        val page = if (reset) 1 else stateFlow.value.topicPage + 1
        stateFlow.update { it.copy(loading = reset && it.topics.isEmpty(), error = null) }
        val result = if (tab == ForumTab.Following) {
            take { forum.following(page, query) }
        } else {
            take { forum.topics(null, page, if (tab == ForumTab.Popular) "popular" else "latest", query) }
        }
        if (generation != feedGeneration) return
        val items = if (reset) result.items else appendForumPage(stateFlow.value.topics, result.items) { topic -> topic.id }
        slices[tab] = TopicSlice(query, items, result.page, result.hasMore, loaded = true)
        if (stateFlow.value.tab == tab && stateFlow.value.place != ForumPlace.Category) {
            stateFlow.update { it.copy(loading = false, topics = items, topicPage = result.page, topicHasMore = result.hasMore) }
        } else {
            stateFlow.update { it.copy(loading = false) }
        }
    }

    override fun openCategory(category: ForumCategory) {
        analytics.track(AnalyticsEvent.ForumCategorySelected)
        trail.addLast(stateFlow.value.place)
        stateFlow.update {
            it.copy(
                place = ForumPlace.Category,
                categoryId = category.id,
                categoryName = category.name,
                topics = emptyList(),
                topicPage = 1,
                topicHasMore = false,
                error = null,
                message = null,
            )
        }
        loadTopics(reset = true)
    }

    override fun loadTopics(reset: Boolean) {
        if (topicsInFlight) return
        if (!reset && !stateFlow.value.topicHasMore) return
        val page = if (reset) 1 else stateFlow.value.topicPage + 1
        val categoryId = stateFlow.value.categoryId
        topicsInFlight = true
        viewModelScope.launch {
            stateFlow.update {
                it.copy(loading = reset && it.topics.isEmpty(), error = null, topicHasMore = if (reset) false else it.topicHasMore)
            }
            try {
                val result = take { forum.topics(categoryId, page) }
                stateFlow.update {
                    it.copy(
                        loading = false,
                        topics = if (reset) result.items else appendForumPage(it.topics, result.items) { topic -> topic.id },
                        topicPage = result.page,
                        topicHasMore = result.hasMore,
                    )
                }
            } catch (error: ForumFailure) {
                fail(error.error)
            } finally {
                topicsInFlight = false
            }
        }
    }

    private fun openRequestedTopic(): Boolean {
        val id = requestedTopicId ?: return false
        requestedTopicId = null
        stateFlow.update {
            it.copy(place = ForumPlace.Topic, topic = null, replies = emptyList(), threads = emptyMap(), replyToId = null, replyToNickname = null, replyMissing = false, topicMissing = false, error = null)
        }
        loadTopic(id)
        return true
    }

    override fun openTopic(id: String) {
        if (stateFlow.value.place == ForumPlace.Topic && stateFlow.value.topic?.id == id) {
            loadTopic(id)
            return
        }
        trail.addLast(stateFlow.value.place)
        stateFlow.update {
            it.copy(place = ForumPlace.Topic, topic = null, replies = emptyList(), threads = emptyMap(), replyToId = null, replyToNickname = null, replyMissing = false, topicMissing = false, error = null, editingTopic = false, editingReplyId = null)
        }
        loadTopic(id)
    }

    fun loadTopic(id: String) {
        val generation = ++topicGeneration
        val focusId = pendingFocusReplyId
        pendingFocusReplyId = null
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = it.topic?.id != id, error = null, topicMissing = false, replyMissing = false) }
            try {
                val detail = take { forum.topic(id, focusId) }
                if (generation != topicGeneration) return@launch
                val focus = detail.focus
                val replies = if (focus != null && focus.parentReplyId == null && detail.replies.none { it.id == focus.id }) {
                    listOf(focus) + detail.replies
                } else {
                    detail.replies
                }
                stateFlow.update {
                    it.copy(
                        loading = false,
                        notice = detail.notice ?: it.notice,
                        topic = detail.topic,
                        replies = replies,
                        threads = emptyMap(),
                        replyPage = detail.page,
                        replyHasMore = detail.hasMore,
                        topicMissing = false,
                        replyMissing = focusId != null && focus == null,
                        highlightReplyId = focus?.id,
                    )
                }
                if (focus?.parentReplyId != null) {
                    loadThread(focus.parentReplyId, reset = true, ensure = focus)
                }
            } catch (error: ForumFailure) {
                if (generation != topicGeneration) return@launch
                fail(error.error, missingTopic = error.error.type == AppErrorType.NotFound)
            }
        }
    }

    override fun replyTo(id: String, nickname: String) {
        stateFlow.update { it.copy(replyToId = id, replyToNickname = nickname, error = null) }
    }

    override fun clearReplyTo() {
        stateFlow.update { it.copy(replyToId = null, replyToNickname = null) }
    }

    override fun toggleThread(rootId: String) {
        val thread = stateFlow.value.threads[rootId]
        if (thread?.open == true) {
            stateFlow.update { it.copy(threads = it.threads + (rootId to thread.copy(open = false))) }
            return
        }
        stateFlow.update {
            val next = thread ?: ForumThread()
            it.copy(threads = it.threads + (rootId to next.copy(open = true)))
        }
        if (thread == null || thread.items.isEmpty()) loadThread(rootId, reset = true)
    }

    override fun loadMoreThread(rootId: String) = loadThread(rootId, reset = false)

    private val threadLoads = mutableSetOf<String>()

    private fun loadThread(rootId: String, reset: Boolean, ensure: ForumReply? = null) {
        val topicId = stateFlow.value.topic?.id ?: return
        if (!threadLoads.add(rootId)) return
        val page = if (reset) 1 else (stateFlow.value.threads[rootId]?.page ?: 0) + 1
        stateFlow.update {
            val thread = it.threads[rootId] ?: ForumThread(open = true)
            it.copy(threads = it.threads + (rootId to thread.copy(open = true, loading = true)))
        }
        viewModelScope.launch {
            try {
                val result = take { forum.replies(topicId, page, parentReplyId = rootId) }
                stateFlow.update { current ->
                    val thread = current.threads[rootId] ?: ForumThread(open = true)
                    val base = if (reset) emptyList() else thread.items
                    val merged = (base + result.items).distinctBy { reply -> reply.id }
                    val items = if (ensure != null && merged.none { reply -> reply.id == ensure.id }) listOf(ensure) + merged else merged
                    current.copy(
                        threads = current.threads + (rootId to thread.copy(
                            items = items,
                            page = result.page,
                            hasMore = result.hasMore,
                            open = true,
                            loading = false,
                        )),
                    )
                }
            } catch (error: ForumFailure) {
                stateFlow.update { current ->
                    val thread = current.threads[rootId] ?: return@update current
                    current.copy(threads = current.threads + (rootId to thread.copy(loading = false)))
                }
                fail(error.error)
            } finally {
                threadLoads.remove(rootId)
            }
        }
    }

    override fun loadMoreReplies() {
        val topicId = stateFlow.value.topic?.id ?: return
        if (repliesInFlight || stateFlow.value.loading || !stateFlow.value.replyHasMore) return
        val page = stateFlow.value.replyPage + 1
        repliesInFlight = true
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val result = take { forum.replies(topicId, page, rootsOnly = true) }
                stateFlow.update {
                    it.copy(
                        loading = false,
                        replies = appendForumPage(it.replies, result.items) { reply -> reply.id },
                        replyPage = result.page,
                        replyHasMore = result.hasMore,
                    )
                }
            } catch (error: ForumFailure) {
                fail(error.error, missingTopic = error.error.type == AppErrorType.NotFound)
            } finally {
                repliesInFlight = false
            }
        }
    }

    override fun toggleFollow(isGuest: Boolean) {
        val id = stateFlow.value.topic?.id ?: return
        followTopic(isGuest, id)
    }

    override fun toggleListedFollow(isGuest: Boolean, id: String) = followTopic(isGuest, id)

    private fun followTopic(isGuest: Boolean, id: String) {
        val topic = stateFlow.value.topic?.takeIf { it.id == id }
            ?: stateFlow.value.topics.firstOrNull { it.id == id }
            ?: stateFlow.value.ownTopics.firstOrNull { it.id == id }
            ?: return
        if (topic.status != "visible" || stateFlow.value.followBusy) return
        if (isGuest) {
            stateFlow.update { it.copy(accountPrompt = true) }
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(followBusy = true, error = null) }
            try {
                val following = if (topic.followed) take { forum.unfollow(id) } else take { forum.follow(id) }
                val slice = slices[ForumTab.Following]
                if (slice != null) {
                    slices[ForumTab.Following] = if (following) {
                        slice.copy(loaded = false)
                    } else {
                        slice.copy(items = slice.items.filter { item -> item.id != id })
                    }
                }
                stateFlow.update { current ->
                    current.copy(
                        followBusy = false,
                        topic = current.topic?.let { item -> if (item.id == id) item.copy(followed = following) else item },
                        ownTopics = current.ownTopics.map { item -> if (item.id == id) item.copy(followed = following) else item },
                        topics = if (!following && current.tab == ForumTab.Following) {
                            current.topics.filter { item -> item.id != id }
                        } else {
                            current.topics.map { item -> if (item.id == id) item.copy(followed = following) else item }
                        },
                    )
                }
            } catch (error: ForumFailure) {
                stateFlow.update { it.copy(followBusy = false) }
                fail(error.error)
            }
        }
    }

    override fun requestCompose(isGuest: Boolean) {
        heldPrompt = null
        if (!allow(isGuest, ForumIntent.Compose)) return
        trail.addLast(stateFlow.value.place)
        stateFlow.update { it.copy(place = ForumPlace.Compose, editingTopic = false, promptDraft = null, fields = ForumFields(), error = null, message = null) }
    }

    override fun requestPrompt(isGuest: Boolean, prompt: ForumPrompt) {
        heldPrompt = prompt
        if (!allow(isGuest, ForumIntent.Prompt(prompt))) return
        openPrompt(prompt)
    }

    override fun requestNickname(isGuest: Boolean) {
        if (isGuest) {
            stateFlow.update { it.copy(accountPrompt = true) }
            return
        }
        openNickname()
    }

    override fun publish(categoryId: String?, title: String, body: String) {
        if (stateFlow.value.busy) return
        val fields = ForumFields(
            category = if (categoryId.isNullOrBlank()) localized("loc_forumviewmodel_kategori_sec") else null,
            title = forumTitleError(title),
            body = forumBodyError(body),
        )
        if (fields.category != null || fields.title != null || fields.body != null) {
            stateFlow.update { it.copy(fields = fields, error = null) }
            return
        }
        if (!stateFlow.value.editingTopic && rewards.topicNeedsReward(userId, adsOn)) {
            stateFlow.update { it.copy(reward = ForumReward.Topic(categoryId, title.trim(), body.trim()), error = null) }
            return
        }
        if (!stateFlow.value.editingTopic) {
            rewards.commitTopic(userId, adsOn, rewarded = false)
        }
        submitTopic(categoryId, title, body)
    }

    override fun cancelReward() = stateFlow.update { it.copy(reward = null) }

    fun completeReward() {
        val reward = stateFlow.value.reward ?: return
        stateFlow.update { it.copy(reward = null) }
        when (reward) {
            is ForumReward.Topic -> {
                rewards.commitTopic(userId, adsOn, rewarded = true)
                submitTopic(reward.categoryId, reward.title, reward.body)
            }
            is ForumReward.Reply -> {
                rewards.commitReply(userId, adsOn, rewarded = true)
                postReply(reward.body)
            }
        }
    }

    fun rewardFailed() {
        stateFlow.update { it.copy(message = localized("loc_forumviewmodel_reklam_su_anda_kullanilamiyor_islem_surduruldu")) }
        completeReward()
    }

    private fun submitTopic(categoryId: String?, title: String, body: String) {
        viewModelScope.launch {
            stateFlow.update { it.copy(busy = true, fields = ForumFields(), error = null) }
            try {
                val editing = stateFlow.value.editingTopic
                val current = stateFlow.value.topic
                val saved = if (editing && current != null) {
                    take { forum.updateTopic(current.id, title.trim(), body.trim()) }
                } else {
                    take { forum.createTopic(categoryId.orEmpty(), title.trim(), body.trim()) }
                }
                if (editing && trail.lastOrNull() == ForumPlace.Topic) trail.removeLast()
                if (!editing) heldPrompt = null
                stateFlow.update {
                    it.copy(
                        busy = false,
                        place = ForumPlace.Topic,
                        editingTopic = false,
                        promptDraft = if (editing) it.promptDraft else null,
                        topic = saved,
                        ownTopicIds = it.ownTopicIds + saved.id,
                    )
                }
                if (!editing) {
                    analytics.track(AnalyticsEvent.ForumTopicCreated)
                }
                loadTopic(saved.id)
            } catch (error: ForumFailure) {
                analytics.track(AnalyticsEvent.FlowFailed("forum_topic", analyticsReason(error.error.status)))
                fail(error.error)
            }
        }
    }

    override fun startEditTopic(isGuest: Boolean) {
        if (isGuest || stateFlow.value.topic == null) return
        trail.addLast(ForumPlace.Topic)
        stateFlow.update { it.copy(place = ForumPlace.Compose, editingTopic = true, fields = ForumFields(), error = null) }
    }

    override fun askDeleteTopic() {
        val id = stateFlow.value.topic?.id ?: return
        stateFlow.update { it.copy(confirmDeleteTopic = true, deleteTopicId = id) }
    }

    override fun askDeleteListed(id: String) {
        stateFlow.update { it.copy(confirmDeleteTopic = true, deleteTopicId = id) }
    }

    override fun startEditListed(topic: com.yonababy.app.feature.forum.model.ForumTopic) {
        if (topic.body.isNullOrBlank()) return
        stateFlow.update { it.copy(topic = topic) }
        startEditTopic(false)
    }

    override fun cancelDelete() = stateFlow.update { it.copy(confirmDeleteTopic = false, confirmDeleteReplyId = null, deleteTopicId = null) }

    override fun deleteTopic() {
        val id = stateFlow.value.deleteTopicId ?: stateFlow.value.topic?.id ?: return
        if (stateFlow.value.busy) return
        val onDetail = stateFlow.value.place == com.yonababy.app.feature.forum.state.ForumPlace.Topic && stateFlow.value.topic?.id == id
        viewModelScope.launch {
            stateFlow.update { it.copy(busy = true, confirmDeleteTopic = false, deleteTopicId = null) }
            try {
                take { forum.deleteTopic(id) }
                dropTopic(id)
                if (onDetail && !back()) loadHome()
                stateFlow.update { it.copy(busy = false, topic = if (onDetail) null else it.topic, message = localized("loc_forumviewmodel_konu_silindi")) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: ForumFailure) {
                fail(error.error, missingTopic = error.error.type == AppErrorType.NotFound)
            } catch (_: Exception) {
                fail(AppError(AppErrorType.Server, localized("loc_networkcall_islem_tamamlanamadi"), "delete_topic"))
            }
        }
    }

    override fun sendReply(isGuest: Boolean, body: String) {
        if (stateFlow.value.busy) return
        val error = forumBodyError(body)
        if (error != null) {
            stateFlow.update { it.copy(fields = it.fields.copy(body = error)) }
            return
        }
        if (!allow(isGuest, ForumIntent.Reply(body.trim()))) return
        val text = body.trim()
        if (rewards.replyNeedsReward(userId, adsOn)) {
            stateFlow.update { it.copy(reward = ForumReward.Reply(text), error = null) }
            return
        }
        rewards.commitReply(userId, adsOn, rewarded = false)
        postReply(text)
    }

    override fun startEditReply(id: String) = stateFlow.update { it.copy(editingReplyId = id, fields = ForumFields(), error = null) }

    override fun cancelEditReply() = stateFlow.update { it.copy(editingReplyId = null, fields = ForumFields()) }

    override fun saveReply(id: String, body: String) {
        if (stateFlow.value.busy) return
        val error = forumBodyError(body)
        if (error != null) {
            stateFlow.update { it.copy(fields = it.fields.copy(body = error)) }
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(busy = true, error = null) }
            try {
                val saved = take { forum.updateReply(id, body.trim()) }
                stateFlow.update {
                    it.copy(
                        busy = false,
                        editingReplyId = null,
                        replies = it.replies.map { reply -> if (reply.id == id) saved else reply },
                        threads = it.threads.mapValues { (_, thread) -> thread.copy(items = thread.items.map { reply -> if (reply.id == id) saved else reply }) },
                    )
                }
            } catch (error: ForumFailure) {
                fail(error.error)
            }
        }
    }

    override fun askDeleteReply(id: String) = stateFlow.update { it.copy(confirmDeleteReplyId = id) }

    override fun deleteReply() {
        val id = stateFlow.value.confirmDeleteReplyId ?: return
        if (stateFlow.value.busy) return
        viewModelScope.launch {
            stateFlow.update { it.copy(busy = true, confirmDeleteReplyId = null) }
            try {
                take { forum.deleteReply(id) }
                stateFlow.update { current ->
                    val topic = current.topic?.copy(replyCount = (current.topic.replyCount - 1).coerceAtLeast(0))
                    val root = current.replies.find { reply -> reply.id == id }
                    val replies = when {
                        root != null && root.replyCount > 0 -> current.replies.map { reply ->
                            if (reply.id == id) reply.copy(body = "", status = "deleted", nickname = localized("loc_apimodels_uye"), targetNickname = null) else reply
                        }
                        root != null -> current.replies.filter { reply -> reply.id != id }
                        else -> current.replies.map { reply ->
                            val had = current.threads[reply.id]?.items?.any { child -> child.id == id } == true
                            if (had) reply.copy(replyCount = (reply.replyCount - 1).coerceAtLeast(0)) else reply
                        }
                    }
                    val threads = current.threads
                        .mapValues { (_, thread) -> thread.copy(items = thread.items.filter { reply -> reply.id != id }) }
                        .filterKeys { key -> replies.any { reply -> reply.id == key } }
                    current.copy(busy = false, topic = topic, replies = replies, threads = threads, message = localized("loc_forumviewmodel_yanit_silindi"))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: ForumFailure) {
                fail(error.error)
            } catch (_: Exception) {
                fail(AppError(AppErrorType.Server, localized("loc_networkcall_islem_tamamlanamadi"), "delete_reply"))
            }
        }
    }

    private fun dropTopic(id: String) {
        slices.replaceAll { _, slice -> slice.copy(items = slice.items.filter { topic -> topic.id != id }) }
        stateFlow.update {
            it.copy(
                topics = it.topics.filter { topic -> topic.id != id },
                ownTopics = it.ownTopics.filter { topic -> topic.id != id },
                ownTopicIds = it.ownTopicIds - id,
            )
        }
    }

    override fun toggleLike(isGuest: Boolean, type: String, id: String) {
        if (stateFlow.value.liking.contains("$type:$id")) return
        if (!allow(isGuest, ForumIntent.Like(type, id))) return
        like(type, id)
    }

    override fun requestReport(isGuest: Boolean, type: String, id: String) {
        if (!allow(isGuest, ForumIntent.Report(type, id))) return
        stateFlow.update { it.copy(report = ForumTarget(type, id), fields = ForumFields(), message = null) }
    }

    override fun dismissReport() = stateFlow.update { it.copy(report = null, fields = ForumFields()) }

    override fun submitReport(reason: String, note: String) {
        val target = stateFlow.value.report ?: return
        if (stateFlow.value.busy) return
        val noteError = forumNoteError(note)
        if (noteError != null) {
            stateFlow.update { it.copy(fields = it.fields.copy(note = noteError)) }
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(busy = true, error = null) }
            try {
                take { forum.report(target.type, target.id, reason, note.trim()) }
                stateFlow.update { it.copy(busy = false, report = null, message = localized("loc_forumviewmodel_sikayetin_alindi")) }
            } catch (error: ForumFailure) {
                fail(error.error)
            }
        }
    }

    override fun saveNickname(value: String) {
        if (stateFlow.value.busy) return
        val error = forumNicknameError(value)
        if (error != null) {
            stateFlow.update { it.copy(fields = ForumFields(nickname = error)) }
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(busy = true, fields = ForumFields(), error = null) }
            try {
                val saved = take { forum.saveNickname(value.trim()) }
                val intent = pending
                pending = null
                val previous = trail.removeLastOrNull() ?: ForumPlace.Home
                stateFlow.update { it.copy(busy = false, nickname = saved, place = previous, message = localized("loc_forumviewmodel_rumuzun_kaydedildi")) }
                if (intent != null) resume(intent)
            } catch (error: ForumFailure) {
                fail(error.error)
            }
        }
    }

    override fun dismissAccount() {
        pending = null
        heldPrompt = null
        stateFlow.update { it.copy(accountPrompt = false, promptDraft = null) }
    }

    fun clearMessage() = stateFlow.update { it.copy(message = null) }

    private fun openNickname() {
        if (stateFlow.value.place != ForumPlace.Nickname) {
            trail.addLast(stateFlow.value.place)
        }
        stateFlow.update { it.copy(place = ForumPlace.Nickname, fields = ForumFields(), error = null) }
    }

    private fun allow(isGuest: Boolean, intent: ForumIntent): Boolean {
        guest = isGuest
        if (isGuest) {
            pending = intent
            stateFlow.update { it.copy(accountPrompt = true) }
            return false
        }
        if (stateFlow.value.nickname.isNullOrBlank()) {
            pending = intent
            openNickname()
            return false
        }
        return true
    }

    private fun resume(intent: ForumIntent) {
        when (intent) {
            ForumIntent.Compose -> requestCompose(false)
            is ForumIntent.Prompt -> openPrompt(intent.prompt)
            is ForumIntent.Reply -> postReply(intent.body)
            is ForumIntent.Like -> like(intent.type, intent.id)
            is ForumIntent.Report -> stateFlow.update { it.copy(report = ForumTarget(intent.type, intent.id)) }
        }
    }

    private fun postReply(body: String) {
        val topic = stateFlow.value.topic ?: return
        if (topic.status == "hidden") {
            stateFlow.update { it.copy(error = localized("loc_forumviewmodel_bu_konu_yayindan_alindigi_icin_yanit_yazilamaz")) }
            return
        }
        if (stateFlow.value.busy) return
        viewModelScope.launch {
            stateFlow.update { it.copy(busy = true, fields = ForumFields(), error = null) }
            try {
                val parentId = stateFlow.value.replyToId
                val saved = take { forum.createReply(topic.id, body, parentId) }
                stateFlow.update { current ->
                    val updated = current.topic?.copy(replyCount = current.topic.replyCount + 1)
                    val rootId = saved.parentReplyId
                    val replies = if (rootId == null) {
                        if (current.replies.any { reply -> reply.id == saved.id }) current.replies else current.replies + saved
                    } else {
                        current.replies.map { reply ->
                            if (reply.id == rootId) reply.copy(replyCount = reply.replyCount + 1) else reply
                        }
                    }
                    val threads = if (rootId == null) {
                        current.threads
                    } else {
                        val thread = current.threads[rootId] ?: ForumThread(open = true)
                        val items = if (thread.items.any { reply -> reply.id == saved.id }) thread.items else thread.items + saved
                        current.threads + (rootId to thread.copy(items = items, open = true))
                    }
                    current.copy(
                        busy = false,
                        topic = updated,
                        replies = replies,
                        threads = threads,
                        ownReplyIds = current.ownReplyIds + saved.id,
                        fields = ForumFields(),
                        replyToId = null,
                        replyToNickname = null,
                        replyStamp = current.replyStamp + 1,
                    )
                }
                analytics.track(AnalyticsEvent.ForumReplyCreated)
            } catch (error: ForumFailure) {
                analytics.track(AnalyticsEvent.FlowFailed("forum_reply", analyticsReason(error.error.status)))
                fail(error.error)
            }
        }
    }

    private fun like(type: String, id: String) {
        val key = "$type:$id"
        if (stateFlow.value.liking.contains(key)) return
        val liked = when (type) {
            "topic" -> stateFlow.value.topic?.takeIf { it.id == id }?.liked
                ?: stateFlow.value.topics.firstOrNull { it.id == id }?.liked
                ?: stateFlow.value.ownTopics.firstOrNull { it.id == id }?.liked
            else -> stateFlow.value.replies.firstOrNull { it.id == id }?.liked
                ?: stateFlow.value.threads.values.firstNotNullOfOrNull { thread -> thread.items.firstOrNull { reply -> reply.id == id }?.liked }
        } ?: return
        viewModelScope.launch {
            stateFlow.update { it.copy(liking = it.liking + key) }
            try {
                val result = take { forum.like(type, id, liked) }
                stateFlow.update {
                    it.copy(
                        liking = it.liking - key,
                        topics = it.topics.map { topic -> if (type == "topic" && topic.id == id) topic.copy(liked = result.liked, likeCount = result.likeCount) else topic },
                        ownTopics = it.ownTopics.map { topic -> if (type == "topic" && topic.id == id) topic.copy(liked = result.liked, likeCount = result.likeCount) else topic },
                        topic = it.topic?.let { topic -> if (type == "topic" && topic.id == id) topic.copy(liked = result.liked, likeCount = result.likeCount) else topic },
                        replies = it.replies.map { reply -> if (type == "reply" && reply.id == id) reply.copy(liked = result.liked, likeCount = result.likeCount) else reply },
                        threads = it.threads.mapValues { (_, thread) ->
                            thread.copy(items = thread.items.map { reply -> if (type == "reply" && reply.id == id) reply.copy(liked = result.liked, likeCount = result.likeCount) else reply })
                        },
                    )
                }
            } catch (error: ForumFailure) {
                stateFlow.update { it.copy(liking = it.liking - key) }
                fail(error.error)
            }
        }
    }

    private fun loadPrompts() {
        viewModelScope.launch {
            when (val result = forum.prompts()) {
                is AppResult.Success -> stateFlow.update {
                    it.copy(prompts = result.data.items, dailyPrompt = result.data.daily, promptsError = null)
                }
                is AppResult.Error -> stateFlow.update {
                    if (it.prompts.isNotEmpty() || it.dailyPrompt != null) it else it.copy(promptsError = result.error.userMessage)
                }
            }
        }
    }

    private fun openPrompt(prompt: ForumPrompt) {
        heldPrompt = prompt
        if (stateFlow.value.place != ForumPlace.Compose) {
            trail.addLast(stateFlow.value.place)
        }
        stateFlow.update {
            it.copy(
                place = ForumPlace.Compose,
                editingTopic = false,
                promptDraft = prompt,
                fields = ForumFields(),
                error = null,
                message = null,
                accountPrompt = false,
            )
        }
    }

    private suspend fun refreshSelf() {
        if (guest) {
            stateFlow.update {
                it.copy(nickname = null, ownTopicIds = emptySet(), ownReplyIds = emptySet(), ownTopics = emptyList())
            }
            return
        }
        try {
            val self = take { forum.me() }
            stateFlow.update {
                it.copy(
                    nickname = self.nickname,
                    ownTopicIds = self.topicIds,
                    ownReplyIds = self.replyIds,
                    ownTopics = self.topics,
                )
            }
        } catch (error: ForumFailure) {
            if (error.error.type == AppErrorType.Network) {
                stateFlow.update { it.copy(error = error.error.userMessage) }
            }
        }
    }

    private suspend fun <T> take(block: suspend () -> AppResult<T>): T = when (val result = block()) {
        is AppResult.Success -> result.data
        is AppResult.Error -> throw ForumFailure(result.error)
    }

    private fun fail(error: AppError, missingTopic: Boolean = false) {
        val message = if (error.type == AppErrorType.Server || error.type == AppErrorType.Network) {
            error.userMessage
        } else {
            forumPublicError(error.status, error.userMessage)
        }
        if (error.status == 403 && message.contains("hesap", ignoreCase = true)) {
            stateFlow.update { it.copy(loading = false, busy = false, accountPrompt = true) }
            return
        }
        if (error.status == 403 && message.contains("rumuz", ignoreCase = true)) {
            stateFlow.update { it.copy(loading = false, busy = false, error = message) }
            openNickname()
            return
        }
        if (missingTopic) {
            stateFlow.update { it.copy(loading = false, busy = false, topicMissing = true, topic = null, replies = emptyList(), error = localized("topic_no_longer_here")) }
            return
        }
        val field = forumErrorField(message)
        stateFlow.update {
            it.copy(
                loading = false,
                busy = false,
                error = if (field == "form") message else null,
                fields = when (field) {
                    "title" -> it.fields.copy(title = message)
                    "body" -> it.fields.copy(body = message)
                    "category" -> it.fields.copy(category = message)
                    "nickname" -> it.fields.copy(nickname = message)
                    "note" -> it.fields.copy(note = message)
                    else -> it.fields
                },
            )
        }
    }
}

private class ForumFailure(val error: AppError) : RuntimeException()

private object SilentForumNotices : NotificationRepository {
    override suspend fun dailyNotification() = com.yonababy.app.feature.daily.model.DailyNotificationPref(false, null)
    override suspend fun saveDailyNotification(enabled: Boolean, time: String?) = dailyNotification()
    override suspend fun notificationTypes(): Map<String, Boolean> = emptyMap()
    override suspend fun saveNotificationTypes(pushEnabled: Boolean?, types: Map<String, Boolean>?) = emptyMap<String, Boolean>()
    override fun hiddenNoticeIds(): Set<String> = emptySet()
    override fun hideNotices(ids: Collection<String>) = Unit
    override suspend fun notifications(unread: Boolean) = emptyList<com.yonababy.app.feature.notification.model.InboxNote>()
    override suspend fun unreadNotificationCount() = 0
    override suspend fun readNotification(id: String) = Unit
    override suspend fun readAllNotifications() = Unit
    override fun noticeChoice(): String? = null
    override fun saveNoticeChoice(choice: String) = Unit
    override suspend fun registerStoredPushToken(fresh: String?) = false
}
