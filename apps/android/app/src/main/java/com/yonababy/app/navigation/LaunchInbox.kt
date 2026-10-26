package com.yonababy.app.navigation

import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.profile.state.ProfileCommunityTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object LaunchInbox {
    private val ticksFlow = MutableStateFlow(0)
    val ticks: StateFlow<Int> = ticksFlow

    @Volatile var dailyId: String? = null
    @Volatile var reminderId: String? = null
    @Volatile var forumTopicId: String? = null
    @Volatile var forumReplyId: String? = null
    @Volatile var spiritStart: String? = null
    @Volatile var journalCreate: Boolean = false
    @Volatile var journalEntry: JournalEntry? = null
    @Volatile var journalWeek: Int? = null
    @Volatile var communityTab: ProfileCommunityTab? = null

    fun showJournalList() {
        journalCreate = false
        journalEntry = null
        journalWeek = null
        publish()
    }

    fun publish() {
        ticksFlow.value = ticksFlow.value + 1
    }
}
