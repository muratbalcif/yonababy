package com.yonababy.app.feature.pregnancy.model

sealed interface PregnancyUiAction {
    data object Previous : PregnancyUiAction
    data object Next : PregnancyUiAction
    data object Retry : PregnancyUiAction
    data class OpenCurrent(val week: Int) : PregnancyUiAction
}
