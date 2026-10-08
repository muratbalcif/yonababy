package com.yonababy.app.feature.reminder.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.reminder.page.ReminderScreen
import com.yonababy.app.feature.reminder.viewmodel.ReminderViewModel
import com.yonababy.app.navigation.LaunchInbox

@Composable
fun ReminderRoute(
    guest: Boolean,
    dailyEnabled: Boolean,
    dailyTime: String,
    onProfile: () -> Unit,
    onBack: () -> Unit,
) {
    val model: ReminderViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val tick by LaunchInbox.ticks.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { model.load() }
    LaunchedEffect(tick) {
        val id = LaunchInbox.reminderId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        LaunchInbox.reminderId = null
        model.focus(id)
    }
    ReminderScreen(state, model, guest, dailyEnabled, dailyTime, onProfile, onBack)
}
