package com.yonababy.app.feature.pregnancy.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.app.feature.pregnancy.page.BabyDevelopmentScreen
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState

@Composable
fun PregnancyDestination(
    state: PregnancyUiState,
    babyName: String?,
    memories: com.yonababy.app.feature.journal.state.WeekMemoryUi,
    articles: List<com.yonababy.app.feature.guide.model.GuideCard>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onOpenCurrent: (Int) -> Unit,
    onChooseName: () -> Unit,
    onAddMemory: () -> Unit,
    onOpenMemory: (com.yonababy.app.feature.journal.model.JournalEntry) -> Unit,
    onOpenMemories: () -> Unit,
    onRetryMemories: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenGuide: (String?) -> Unit,
    onSaveGuide: (String) -> Unit,
) {
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.week_share_chooser)
    BabyDevelopmentScreen(
        state = state,
        babyName = babyName,
        memories = memories,
        articles = articles,
        onOpenJournal = onOpenJournal,
        onOpenGuide = onOpenGuide,
        onSaveGuide = onSaveGuide,
        onChooseName = onChooseName,
        onAddMemory = onAddMemory,
        onOpenMemory = onOpenMemory,
        onOpenMemories = onOpenMemories,
        onRetryMemories = onRetryMemories,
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
                    context.startActivity(Intent.createChooser(send, shareTitle))
                }
            }
        },
    )
}
