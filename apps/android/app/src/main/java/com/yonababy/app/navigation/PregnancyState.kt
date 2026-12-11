package com.yonababy.app.navigation

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.state.UiState
import com.yonababy.app.ui.Route
import com.yonababy.app.feature.pregnancy.model.failureNote
import com.yonababy.app.feature.pregnancy.model.futureNote
import com.yonababy.app.feature.pregnancy.model.noteCopy
import com.yonababy.app.feature.pregnancy.model.sizeCard
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyPresenter
import com.yonababy.app.feature.pregnancy.state.PregnancyArticleUi
import com.yonababy.app.feature.pregnancy.state.PregnancyInput
import com.yonababy.app.feature.pregnancy.state.PregnancySizeUi
import com.yonababy.app.feature.pregnancy.state.PregnancySourceUi
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState

fun pregnancyState(state: UiState): PregnancyUiState? {
    val route = state.route as? Route.Week ?: return null
    val page = state.week?.takeIf { it.week == route.week }
    val payload = page?.payload
    val content = payload?.content
    val loading = page?.loading == true
    val failure = page?.failure
    val card = payload?.let { sizeCard(it) }
    val input = PregnancyInput(
        week = route.week,
        loading = loading,
        title = content?.title ?: localized("loc_pregnancystate_gelisim_notu"),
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
        currentWeek = payload?.currentWeek ?: state.pregnancy?.week,
        showRetry = failure != null,
    )
    return PregnancyPresenter.present(input)
}
