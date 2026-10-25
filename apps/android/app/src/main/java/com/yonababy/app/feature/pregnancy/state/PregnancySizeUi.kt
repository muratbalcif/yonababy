package com.yonababy.app.feature.pregnancy.state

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
