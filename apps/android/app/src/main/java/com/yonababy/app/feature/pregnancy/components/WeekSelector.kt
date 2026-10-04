package com.yonababy.app.feature.pregnancy.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yonababy.core.designsystem.component.PrimaryButton
import com.yonababy.core.designsystem.component.SecondaryButton
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiState

@Composable
fun WeekSelector(state: PregnancyUiState, onAction: (PregnancyUiAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.returnWeek?.let { week ->
            PrimaryButton("Güncel haftaya dön") { onAction(PregnancyUiAction.OpenCurrent(week)) }
        }
        if (state.showRetry) {
            PrimaryButton("Tekrar dene") { onAction(PregnancyUiAction.Retry) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                SecondaryButton("Önceki hafta", enabled = state.canPrevious) { onAction(PregnancyUiAction.Previous) }
            }
            Column(Modifier.weight(1f)) {
                SecondaryButton("Sonraki hafta", enabled = state.canNext) { onAction(PregnancyUiAction.Next) }
            }
        }
    }
}
