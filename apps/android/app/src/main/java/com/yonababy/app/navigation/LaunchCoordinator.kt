package com.yonababy.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.forum.viewmodel.ForumViewModel
import com.yonababy.app.feature.reminder.viewmodel.ReminderViewModel
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.mainTab
import com.yonababy.app.viewmodel.AppViewModel

@Composable
fun LaunchCoordinator() {
    val shell: AppViewModel = hiltViewModel()
    val forum: ForumViewModel = hiltViewModel()
    val reminders: ReminderViewModel = hiltViewModel()
    val state by shell.state.collectAsStateWithLifecycle()
    val tick by LaunchInbox.ticks.collectAsStateWithLifecycle()
    LaunchedEffect(tick) {
        val dailyId = LaunchInbox.dailyId
        if (!dailyId.isNullOrBlank()) {
            LaunchInbox.dailyId = null
            shell.requestDaily(dailyId)
        }
        val reminderId = LaunchInbox.reminderId
        if (!reminderId.isNullOrBlank()) {
            LaunchInbox.reminderId = null
            shell.openReminders()
            reminders.focus(reminderId)
        }
    }
    LaunchedEffect(tick, state.route) {
        if (state.route.mainTab() == null) return@LaunchedEffect
        val topicId = LaunchInbox.forumTopicId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        LaunchInbox.forumTopicId = null
        forum.requestTopic(topicId)
        if (state.route != Route.Forum) shell.openForum()
    }
}
