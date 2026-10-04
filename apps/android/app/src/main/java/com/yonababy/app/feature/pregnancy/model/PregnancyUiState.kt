package com.yonababy.app.feature.pregnancy.model

data class PregnancySizeUi(
    val comparisonLine: String,
    val fallbackLine: String,
    val lengthLine: String,
    val measurementLine: String,
    val weightLine: String?,
    val disclaimer: String,
    val sourceLine: String,
    val accessibilityLabel: String,
    val comparisonName: String,
    val lengthAmount: String,
    val weightAmount: String?,
    val measurementShort: String,
)

data class PregnancySourceUi(
    val label: String,
    val url: String?,
)

data class PregnancyArticleUi(
    val babyDevelopment: String,
    val motherChanges: String,
    val notes: String,
    val sources: List<PregnancySourceUi>,
)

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

data class PregnancyUiState(
    val week: Int,
    val title: String,
    val loading: Boolean,
    val size: PregnancySizeUi?,
    val failure: String?,
    val future: String?,
    val status: String?,
    val article: PregnancyArticleUi?,
    val returnWeek: Int?,
    val showRetry: Boolean,
    val canPrevious: Boolean,
    val canNext: Boolean,
    val chips: List<Int>,
)
