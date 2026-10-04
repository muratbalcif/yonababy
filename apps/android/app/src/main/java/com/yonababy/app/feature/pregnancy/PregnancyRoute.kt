package com.yonababy.app.feature.pregnancy

import androidx.compose.runtime.Composable
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.model.PregnancyUiState

@Composable
fun PregnancyRoute(
    state: PregnancyUiState,
    onBack: () -> Unit,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
) {
    PregnancyScreen(state, onBack, onAction, onEffect)
}
