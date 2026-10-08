package com.yonababy.app.feature.daily.domain.repository

import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.DailyPage

interface DailyRepository {
    suspend fun daily(): DailyPage

    suspend fun dailyNotice(): DailyPage

    suspend fun dailyById(id: String): DailyItem?

    suspend fun dailyCategories(): Map<String, Boolean>

    suspend fun saveDailyCategories(categories: Map<String, Boolean>): Map<String, Boolean>
}
