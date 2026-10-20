package com.yonababy.app.feature.pregnancy.model

data class WeekFruit(val name: String, val assetName: String) {
    companion object {
        fun forWeek(week: Int): WeekFruit? = null
    }
}
