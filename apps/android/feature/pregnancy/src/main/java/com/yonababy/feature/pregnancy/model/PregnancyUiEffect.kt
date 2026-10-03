package com.yonababy.feature.pregnancy.model

sealed interface PregnancyUiEffect {
    data class OpenSource(val url: String) : PregnancyUiEffect
}
