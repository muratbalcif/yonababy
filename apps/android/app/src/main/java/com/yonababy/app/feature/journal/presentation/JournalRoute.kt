package com.yonababy.app.feature.journal.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.journal.page.JournalScreen
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel
import com.yonababy.app.navigation.LaunchInbox

@Composable
fun JournalRoute(
    userId: String,
    guest: Boolean,
    babyName: String?,
    onBack: () -> Unit,
    playPhoto: (String, (Boolean) -> Unit) -> Unit = { _, done -> done(false) },
) {
    val model: JournalViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val tick by LaunchInbox.ticks.collectAsStateWithLifecycle()
    LaunchedEffect(userId) {
        model.bindOwner(userId)
        val pending = LaunchInbox.journalEntry
        LaunchInbox.journalEntry = null
        val week = LaunchInbox.journalWeek
        LaunchInbox.journalWeek = null
        model.load(reset = true, open = pending, week = week)
    }
    LaunchedEffect(tick) {
        if (LaunchInbox.journalCreate) {
            LaunchInbox.journalCreate = false
            model.startCreate()
        }
        LaunchInbox.journalEntry?.let { entry ->
            LaunchInbox.journalEntry = null
            model.open(entry)
        }
    }
    LaunchedEffect(state.photoChallenge) {
        val challenge = state.photoChallenge ?: return@LaunchedEffect
        playPhoto(challenge) { earned ->
            model.onEvent(JournalEvent.RewardClosed(earned))
        }
    }
    JournalScreen(state, guest, babyName, userId, onBack, model::onEvent)
}
