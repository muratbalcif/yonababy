package com.yonababy.app.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object LaunchInbox {
    private val ticksFlow = MutableStateFlow(0)
    val ticks: StateFlow<Int> = ticksFlow

    @Volatile var dailyId: String? = null
    @Volatile var reminderId: String? = null
    @Volatile var forumTopicId: String? = null

    fun publish() {
        ticksFlow.value = ticksFlow.value + 1
    }
}
