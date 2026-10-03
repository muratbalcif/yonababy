package com.yonababy.app.navigation

import com.yonababy.app.ui.UiState
import com.yonababy.app.ui.Route
import com.yonababy.app.week.failureNote
import com.yonababy.app.week.futureNote
import com.yonababy.app.week.noteCopy
import com.yonababy.app.week.sizeCard
import com.yonababy.feature.pregnancy.PregnancyViewModel
import com.yonababy.feature.pregnancy.model.PregnancyArticleUi
import com.yonababy.feature.pregnancy.model.PregnancyInput
import com.yonababy.feature.pregnancy.model.PregnancySizeUi
import com.yonababy.feature.pregnancy.model.PregnancySourceUi
import com.yonababy.feature.pregnancy.model.PregnancyUiState

fun pregnancyState(state: UiState): PregnancyUiState? {
    val route = state.route as? Route.Week ?: return null
    val page = state.week
    val payload = page?.payload
    val content = payload?.content
    val loading = page?.loading == true
    val failure = page?.failure
    val card = payload?.let { sizeCard(it) }
    val input = PregnancyInput(
        week = route.week,
        loading = loading,
        title = content?.title ?: "Gelişim notu",
        size = card?.let {
            PregnancySizeUi(
                it.comparisonLine,
                it.fallbackLine,
                it.lengthLine,
                it.measurementLine,
                it.weightLine,
                it.disclaimer,
                it.sourceLine,
                it.accessibilityLabel,
            )
        },
        failure = if (!loading && failure != null) failureNote(failure, page.cached) else null,
        future = if (!loading && failure == null) futureNote(payload?.timing) else null,
        status = when {
            loading -> null
            failure != null -> content?.summary
            else -> noteCopy(content, null)
        },
        article = content?.let { note ->
            PregnancyArticleUi(
                babyDevelopment = note.babyDevelopment,
                motherChanges = note.motherChanges,
                notes = note.notes,
                sources = note.sources.map { source ->
                    val label = if (source.organization.isNullOrBlank()) {
                        source.title
                    } else {
                        "${source.title} · ${source.organization}"
                    }
                    PregnancySourceUi(label, source.url)
                },
            )
        },
        currentWeek = payload?.currentWeek,
        showRetry = failure != null,
    )
    return PregnancyViewModel.present(input)
}
