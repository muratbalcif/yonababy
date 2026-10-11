package com.yonababy.app.feature.profile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.feature.forum.domain.ForumRepository
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.profile.state.ProfileCommunityTab
import com.yonababy.app.feature.profile.state.ProfileCommunityUi
import com.yonababy.app.logging.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileCommunityViewModel @Inject constructor(
    private val forum: ForumRepository,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(ProfileCommunityUi())
    val state: StateFlow<ProfileCommunityUi> = stateFlow
    private val pages = mutableMapOf<ProfileCommunityTab, Int>()
    private val loaded = mutableSetOf<ProfileCommunityTab>()
    private var job: Job? = null
    private var owner = ""

    fun open(guest: Boolean, userId: String, tab: ProfileCommunityTab? = null) {
        if (guest) {
            owner = ""
            loaded.clear()
            pages.clear()
            stateFlow.value = ProfileCommunityUi(guest = true)
            return
        }
        if (owner == userId && stateFlow.value.ready && stateFlow.value.error == null) {
            if (tab != null) select(tab)
            return
        }
        owner = userId
        loaded.clear()
        pages.clear()
        stateFlow.value = ProfileCommunityUi(guest = false, loading = true, tab = tab ?: ProfileCommunityTab.Replies)
        job?.cancel()
        job = viewModelScope.launch {
            when (val summary = forum.activitySummary()) {
                is AppResult.Success -> stateFlow.update {
                    it.copy(
                        nickname = summary.data.nickname,
                        topicCount = summary.data.topicCount,
                        replyCount = summary.data.replyCount,
                        unreadReplyCount = summary.data.unreadReplyCount,
                    )
                }
                is AppResult.Error -> {
                    stateFlow.update { it.copy(loading = false, error = summary.error.userMessage, ready = false) }
                    return@launch
                }
            }
            loadTab(stateFlow.value.tab, reset = true)
        }
    }

    fun select(tab: ProfileCommunityTab) {
        if (stateFlow.value.guest) return
        stateFlow.update { it.copy(tab = tab, error = null) }
        if (tab !in loaded) {
            viewModelScope.launch { loadTab(tab, reset = true) }
        } else {
            stateFlow.update { it.copy(hasMore = more[tab] == true) }
        }
    }

    fun retry() {
        val guest = stateFlow.value.guest
        if (guest) return
        val user = owner
        owner = ""
        open(false, user)
    }

    fun loadMore() {
        val tab = stateFlow.value.tab
        if (stateFlow.value.guest || stateFlow.value.loading || stateFlow.value.loadingMore || !stateFlow.value.hasMore) return
        viewModelScope.launch { loadTab(tab, reset = false) }
    }

    fun unfollow(id: String) {
        viewModelScope.launch {
            when (val result = forum.unfollow(id)) {
                is AppResult.Success -> stateFlow.update { it.copy(following = it.following.filterNot { topic -> topic.id == id }) }
                is AppResult.Error -> stateFlow.update { it.copy(error = result.error.userMessage) }
            }
        }
    }

    private suspend fun loadTab(tab: ProfileCommunityTab, reset: Boolean) {
        val page = if (reset) 1 else (pages[tab] ?: 1) + 1
        stateFlow.update { it.copy(loading = reset && !it.ready, loadingMore = !reset, error = null) }
        when (tab) {
            ProfileCommunityTab.Replies -> applyReplies(tab, reset, forum.directReplies(page)) { current, items -> current.copy(replies = mergeReplies(current.replies, items, reset)) }
            ProfileCommunityTab.Topics -> applyTopics(tab, reset, forum.myTopics(page)) { current, items -> current.copy(topics = mergeTopics(current.topics, items, reset)) }
            ProfileCommunityTab.Comments -> applyReplies(tab, reset, forum.myComments(page)) { current, items -> current.copy(comments = mergeReplies(current.comments, items, reset)) }
            ProfileCommunityTab.Following -> applyTopics(tab, reset, forum.myFollowing(page)) { current, items -> current.copy(following = mergeTopics(current.following, items, reset)) }
        }
    }

    private val more = mutableMapOf<ProfileCommunityTab, Boolean>()

    private fun applyTopics(
        tab: ProfileCommunityTab,
        reset: Boolean,
        result: AppResult<com.yonababy.app.feature.forum.model.ForumTopicPage>,
        merge: (ProfileCommunityUi, List<ForumTopic>) -> ProfileCommunityUi,
    ) = store(tab, reset, result, { it.items }, { it.page }, { it.hasMore }, merge)

    private fun applyReplies(
        tab: ProfileCommunityTab,
        reset: Boolean,
        result: AppResult<com.yonababy.app.feature.forum.model.ForumReplyPage>,
        merge: (ProfileCommunityUi, List<ForumReply>) -> ProfileCommunityUi,
    ) = store(tab, reset, result, { it.items }, { it.page }, { it.hasMore }, merge)

    private fun <T, Item> store(
        tab: ProfileCommunityTab,
        reset: Boolean,
        result: AppResult<T>,
        items: (T) -> List<Item>,
        page: (T) -> Int,
        hasMore: (T) -> Boolean,
        merge: (ProfileCommunityUi, List<Item>) -> ProfileCommunityUi,
    ) {
        if (stateFlow.value.tab != tab && !reset) return
        when (result) {
            is AppResult.Success -> {
                pages[tab] = page(result.data)
                loaded += tab
                more[tab] = hasMore(result.data)
                stateFlow.update { current ->
                    merge(current, items(result.data)).copy(
                        loading = false,
                        loadingMore = false,
                        ready = true,
                        error = null,
                        hasMore = current.tab == tab && hasMore(result.data),
                    )
                }
            }
            is AppResult.Error -> stateFlow.update { it.copy(loading = false, loadingMore = false, error = result.error.userMessage) }
        }
    }

    private fun mergeTopics(current: List<ForumTopic>, next: List<ForumTopic>, reset: Boolean): List<ForumTopic> {
        if (reset) return next
        val known = current.map { it.id }.toSet()
        return current + next.filter { it.id !in known }
    }

    private fun mergeReplies(current: List<ForumReply>, next: List<ForumReply>, reset: Boolean): List<ForumReply> {
        if (reset) return next
        val known = current.map { it.id }.toSet()
        return current + next.filter { it.id !in known }
    }
}
