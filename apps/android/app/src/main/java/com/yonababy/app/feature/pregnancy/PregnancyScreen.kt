package com.yonababy.app.feature.pregnancy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yonababy.app.feature.pregnancy.components.BabyArticle
import com.yonababy.app.feature.pregnancy.components.BabySizeCard
import com.yonababy.app.feature.pregnancy.components.PregnancyProgress
import com.yonababy.app.feature.pregnancy.components.WeekHeader
import com.yonababy.app.feature.pregnancy.components.WeekSelector
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.model.PregnancyUiState

@Composable
fun PregnancyScreen(
    state: PregnancyUiState,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WeekHeader(state.title)
        if (state.loading) {
            PregnancyProgress(loading = true, failure = null, future = null, status = null)
        }
        state.size?.let { BabySizeCard(it) }
        if (!state.loading && (state.failure != null || state.future != null || state.status != null)) {
            PregnancyProgress(
                loading = false,
                failure = state.failure,
                future = state.future,
                status = state.status,
            )
        }
        state.article?.let { BabyArticle(it, onEffect) }
        WeekSelector(state, onAction)
    }
}
