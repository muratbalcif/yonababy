package com.yonababy.app.feature.pregnancy.state

data class PregnancyInput(
    val week: Int,
    val loading: Boolean,
    val title: String,
    val size: PregnancySizeUi?,
    val failure: String?,
    val future: String?,
    val status: String?,
    val article: PregnancyArticleUi?,
    val currentWeek: Int?,
    val showRetry: Boolean,
)
