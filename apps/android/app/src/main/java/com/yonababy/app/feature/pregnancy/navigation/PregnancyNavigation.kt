package com.yonababy.app.feature.pregnancy.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.yonababy.app.feature.pregnancy.page.PregnancyRoute
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState

@Composable
fun PregnancyDestination(
    state: PregnancyUiState,
    onBack: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onOpenCurrent: (Int) -> Unit,
) {
    val context = LocalContext.current
    PregnancyRoute(
        state = state,
        onBack = onBack,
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
                is PregnancyUiEffect.Share -> {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, effect.text)
                    }
                    context.startActivity(Intent.createChooser(send, "Haftalık gelişimi paylaş"))
                }
            }
        },
    )
}
