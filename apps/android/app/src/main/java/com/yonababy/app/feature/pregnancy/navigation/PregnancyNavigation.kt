package com.yonababy.app.feature.pregnancy.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.yonababy.app.feature.pregnancy.PregnancyRoute
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.model.PregnancyUiState

@Composable
fun PregnancyDestination(
    state: PregnancyUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onOpenCurrent: (Int) -> Unit,
) {
    val context = LocalContext.current
    PregnancyRoute(
        state = state,
        onAction = { action ->
            when (action) {
                PregnancyUiAction.Previous -> onPrevious()
                PregnancyUiAction.Next -> onNext()
                PregnancyUiAction.Retry -> onRetry()
                is PregnancyUiAction.OpenCurrent -> onOpenCurrent(action.week)
            }
        },
        onEffect = { effect ->
            when (effect) {
                is PregnancyUiEffect.OpenSource -> {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(effect.url)))
                }
            }
        },
    )
}
