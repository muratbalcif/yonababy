package com.yonababy.app.feature.pregnancy.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.pregnancy.components.WeekDetail
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState
import com.yonababy.app.ui.Page

@Composable
fun PregnancyScreen(
    state: PregnancyUiState,
    babyName: String?,
    trimester: Int?,
    memories: com.yonababy.app.feature.journal.state.WeekMemoryUi,
    onBack: () -> Unit,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
    onChooseName: () -> Unit,
    onAddMemory: () -> Unit,
    onOpenMemory: (com.yonababy.app.feature.journal.model.JournalEntry) -> Unit,
    onOpenMemories: () -> Unit,
    onRetryMemories: () -> Unit,
    onPrenatal: () -> Unit = {},
    onGuide: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState())) {
        WeekDetail(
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
        BannerAd()
    }
}
