package com.yonababy.app.feature.pregnancy.page

import androidx.compose.runtime.Composable
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.state.WeekMemoryUi
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState

@Composable
fun PregnancyRoute(
    state: PregnancyUiState,
    babyName: String?,
    trimester: Int?,
    memories: WeekMemoryUi,
    onBack: () -> Unit,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
    onChooseName: () -> Unit,
    onAddMemory: () -> Unit,
    onOpenMemory: (JournalEntry) -> Unit,
    onOpenMemories: () -> Unit,
    onRetryMemories: () -> Unit,
    onPrenatal: () -> Unit = {},
    onGuide: () -> Unit = {},
) {
    PregnancyScreen(
        state,
        babyName,
        trimester,
        memories,
        onBack,
        onAction,
        onEffect,
        onChooseName,
        onAddMemory,
        onOpenMemory,
        onOpenMemories,
        onRetryMemories,
        onPrenatal,
        onGuide,
    )
}
