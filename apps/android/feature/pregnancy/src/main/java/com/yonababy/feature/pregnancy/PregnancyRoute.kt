package com.yonababy.feature.pregnancy

import androidx.compose.runtime.Composable
import com.yonababy.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.feature.pregnancy.model.PregnancyUiState

@Composable
fun PregnancyRoute(
    state: PregnancyUiState,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
) {
    PregnancyScreen(state, onAction, onEffect)
}
