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
fun JournalRoute(guest: Boolean, babyName: String?, onBack: () -> Unit) {
    val model: JournalViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val tick by LaunchInbox.ticks.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { model.onEvent(JournalEvent.Load()) }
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
    JournalScreen(state, guest, babyName, onBack, model::onEvent)
}
