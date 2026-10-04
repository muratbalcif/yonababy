package com.yonababy.app.feature.spirit.model

data class SpiritUi(
    val items: List<SpiritItem> = emptyList(),
    val daily: SpiritItem? = null,
    val favorites: List<SpiritItem> = emptyList(),
    val history: List<SpiritItem> = emptyList(),
    val themes: List<SpiritTheme> = emptyList(),
    val loading: Boolean = false,
    val start: String = "",
    val error: String? = null,
)
