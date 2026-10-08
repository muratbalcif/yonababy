package com.yonababy.app.feature.journal.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.journal.page.JournalScreen
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel

@Composable
fun JournalRoute(guest: Boolean, babyName: String?, onBack: () -> Unit) {
    val model: JournalViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { model.onEvent(JournalEvent.Load()) }
    JournalScreen(state, guest, babyName, onBack, model::onEvent)
}
