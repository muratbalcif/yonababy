package com.yonababy.app.feature.pregnancy.state

data class PregnancyUiState(
    val week: Int,
    val title: String,
    val loading: Boolean,
    val size: PregnancySizeUi?,
    val failure: String?,
    val future: String?,
    val status: String?,
    val article: PregnancyArticleUi?,
    val currentWeek: Int?,
    val returnWeek: Int?,
    val showRetry: Boolean,
    val canPrevious: Boolean,
    val canNext: Boolean,
    val chips: List<Int>,
)
