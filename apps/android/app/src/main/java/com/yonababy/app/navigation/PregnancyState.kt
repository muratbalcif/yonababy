package com.yonababy.app.navigation

import com.yonababy.app.ui.UiState
import com.yonababy.app.ui.Route
import com.yonababy.app.feature.pregnancy.model.failureNote
import com.yonababy.app.feature.pregnancy.model.futureNote
import com.yonababy.app.feature.pregnancy.model.noteCopy
import com.yonababy.app.feature.pregnancy.model.sizeCard
import com.yonababy.app.feature.pregnancy.PregnancyViewModel
import com.yonababy.app.feature.pregnancy.model.PregnancyArticleUi
import com.yonababy.app.feature.pregnancy.model.PregnancyInput
import com.yonababy.app.feature.pregnancy.model.PregnancySizeUi
import com.yonababy.app.feature.pregnancy.model.PregnancySourceUi
import com.yonababy.app.feature.pregnancy.model.PregnancyUiState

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
                it.comparisonName,
                it.lengthAmount,
                it.weightAmount,
                it.measurementShort,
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
