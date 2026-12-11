package com.yonababy.app.feature.forum.presentation

import com.yonababy.app.feature.forum.model.ForumCategory
import com.yonababy.app.feature.forum.model.ForumPrompt
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.state.ForumTab

interface ForumActions {
    fun setAdsEnabled(enabled: Boolean)
    fun sync(isGuest: Boolean, accountId: String)
    fun back(): Boolean
    fun cancelReward()
    fun dismissAccount()
    fun cancelDelete()
    fun deleteTopic()
    fun deleteReply()
    fun setQuery(value: String)
    fun requestNickname(isGuest: Boolean)
    fun requestCompose(isGuest: Boolean)
    fun requestPrompt(isGuest: Boolean, prompt: ForumPrompt)
    fun selectTab(tab: ForumTab)
    fun loadHome()
    fun openTopic(id: String)
    fun loadMore()
    fun openCategory(category: ForumCategory)
    fun loadTopics(reset: Boolean)
    fun toggleFollow(isGuest: Boolean)
    fun toggleListedFollow(isGuest: Boolean, id: String)
    fun askDeleteListed(id: String)
    fun startEditListed(topic: ForumTopic)
    fun toggleLike(isGuest: Boolean, type: String, id: String)
    fun requestReport(isGuest: Boolean, type: String, id: String)
    fun startEditTopic(isGuest: Boolean)
    fun askDeleteTopic()
    fun saveReply(id: String, body: String)
    fun cancelEditReply()
    fun startEditReply(id: String)
    fun askDeleteReply(id: String)
    fun loadMoreReplies()
    fun sendReply(isGuest: Boolean, body: String)
    fun replyTo(id: String, nickname: String)
    fun clearReplyTo()
    fun toggleThread(rootId: String)
    fun loadMoreThread(rootId: String)
    fun dismissReport()
    fun submitReport(reason: String, note: String)
    fun publish(categoryId: String?, title: String, body: String)
    fun saveNickname(value: String)
}
