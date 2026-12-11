package com.yonababy.app.feature.pregnancy.viewmodel

import com.yonababy.app.feature.pregnancy.state.PregnancyInput
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState

object PregnancyPresenter {
    fun present(input: PregnancyInput): PregnancyUiState {
        val loading = input.loading
        return PregnancyUiState(
            week = input.week,
            title = input.title,
            loading = loading,
            size = input.size,
            failure = if (loading) null else input.failure,
            future = if (loading || input.failure != null) null else input.future,
            status = if (loading) null else input.status,
            article = input.article,
            currentWeek = input.currentWeek,
            returnWeek = input.currentWeek?.takeIf { it != input.week },
            showRetry = input.showRetry && !loading,
            canPrevious = input.week > 0,
            canNext = input.week < 41,
            chips = weekChips(input.week),
        )
    }
}

fun weekChips(week: Int): List<Int> {
    val start = (week - 2).coerceIn(0, 35)
    return (start..(start + 6).coerceAtMost(41)).toList()
}
