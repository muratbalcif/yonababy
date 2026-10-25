package com.yonababy.app.feature.pregnancy.state

data class PregnancyArticleUi(
    val babyDevelopment: String,
    val motherChanges: String,
    val notes: String,
    val sources: List<PregnancySourceUi>,
)
