package com.yonababy.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.daily.viewmodel.DailyViewModel
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.mainTab
import com.yonababy.app.viewmodel.AppViewModel

@Composable
fun LaunchCoordinator() {
    val shell: AppViewModel = hiltViewModel()
    hiltViewModel<PregnancyViewModel>()
    val daily: DailyViewModel = hiltViewModel()
    val state by shell.state.collectAsStateWithLifecycle()
    val tick by LaunchInbox.ticks.collectAsStateWithLifecycle()
    LaunchedEffect(tick, state.route) {
        if (state.route.mainTab() == null) return@LaunchedEffect
        val dailyId = LaunchInbox.dailyId
        if (!dailyId.isNullOrBlank()) {
            LaunchInbox.dailyId = null
            daily.requestDaily(dailyId)
        }
        if (!LaunchInbox.reminderId.isNullOrBlank() && state.route != Route.Reminders) {
            shell.openReminders()
        }
        if (!LaunchInbox.forumTopicId.isNullOrBlank() && state.route != Route.Forum) {
            shell.openForum()
        }
        if (!LaunchInbox.spiritStart.isNullOrBlank() && state.route != Route.Spirit && state.route != Route.Content) {
            shell.openSpirit()
        }
    }
}
