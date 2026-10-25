package com.yonababy.app.feature.spirit.state

import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritTheme

data class SpiritUi(
    val items: List<SpiritItem> = emptyList(),
    val daily: SpiritItem? = null,
    val journey: SpiritJourney? = null,
    val birth: SpiritJourney? = null,
    val birthLoading: Boolean = false,
    val birthError: String? = null,
    val favorites: List<SpiritItem> = emptyList(),
    val history: List<SpiritItem> = emptyList(),
    val themes: List<SpiritTheme> = emptyList(),
    val themeSlug: String? = null,
    val themeSaving: Boolean = false,
    val noteSaving: Boolean = false,
    val loading: Boolean = false,
    val refreshing: Set<String> = emptySet(),
    val refreshNotice: String? = null,
    val done: Set<String> = emptySet(),
    val start: String = "",
    val error: String? = null,
    val opened: SpiritItem? = null,
)
