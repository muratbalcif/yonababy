package com.yonababy.app.feature.spirit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.spirit.page.SpiritScreen
import com.yonababy.app.feature.spirit.viewmodel.SpiritViewModel
import com.yonababy.app.navigation.LaunchInbox

@Composable
fun SpiritRoute(
    enabled: Boolean,
    userId: String,
    week: Int?,
    day: Int?,
    journalOpen: Boolean,
    onBack: () -> Unit,
    onJournal: () -> Unit,
    onCounter: () -> Unit,
) {
    val model: SpiritViewModel = hiltViewModel()
    val catalog by model.state.collectAsStateWithLifecycle()
    val tick by LaunchInbox.ticks.collectAsStateWithLifecycle()
    LaunchedEffect(enabled, userId) { model.open(enabled, userId) }
    LaunchedEffect(tick) {
        val start = LaunchInbox.spiritStart?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        LaunchInbox.spiritStart = null
        model.openAt(start)
    }
    SpiritScreen(
        catalog = catalog,
        actions = model,
        enabled = enabled,
        week = week,
        day = day,
        journalOpen = journalOpen,
        onBack = onBack,
        onJournal = onJournal,
        onCounter = onCounter,
    )
}
