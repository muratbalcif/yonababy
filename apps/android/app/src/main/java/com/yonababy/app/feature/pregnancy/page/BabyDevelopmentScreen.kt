package com.yonababy.app.feature.pregnancy.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.state.WeekMemoryUi
import com.yonababy.app.feature.pregnancy.components.BabyDevelopmentContent
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState
import com.yonababy.core.designsystem.color.HomeBackground
import com.yonababy.core.designsystem.color.HomeSurfacePink

@Composable
fun BabyDevelopmentScreen(
    state: PregnancyUiState,
    babyName: String?,
    memories: WeekMemoryUi,
    articles: List<GuideCard>,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
    onChooseName: () -> Unit,
    onAddMemory: () -> Unit,
    onOpenMemory: (JournalEntry) -> Unit,
    onOpenMemories: () -> Unit,
    onRetryMemories: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenGuide: (String?) -> Unit,
    onSaveGuide: (String) -> Unit,
) {
    val scroll = rememberScrollState()
    var shown by rememberSaveable { mutableIntStateOf(state.week) }
    LaunchedEffect(state.week) {
        if (shown != state.week) {
            shown = state.week
            scroll.animateScrollTo(0)
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(HomeSurfacePink, HomeBackground, HomeBackground)))
            .verticalScroll(scroll),
    ) {
        BabyDevelopmentContent(
            state, babyName, memories, articles, onAction, onEffect, onChooseName, onOpenJournal,
            onAddMemory, onOpenMemory, onOpenMemories, onRetryMemories, onOpenGuide, onSaveGuide,
        )
    }
}
