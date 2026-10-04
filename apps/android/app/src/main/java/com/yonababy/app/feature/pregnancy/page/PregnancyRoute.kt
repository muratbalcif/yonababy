package com.yonababy.app.feature.pregnancy.page

import androidx.compose.runtime.Composable
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState

@Composable
fun PregnancyRoute(
    state: PregnancyUiState,
    onBack: () -> Unit,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
) {
    PregnancyScreen(state, onBack, onAction, onEffect)
}
