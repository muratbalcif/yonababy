package com.yonababy.app.feature.daily.data.repository

import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.daily.domain.repository.DailyRepository
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.DailyPage
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
) : DailyRepository {
    override suspend fun daily(): DailyPage = session.requireSession { api.daily() }

    override suspend fun dailyNotice(): DailyPage = session.requireSession { api.dailyNotice() }

    override suspend fun dailyById(id: String): DailyItem? = session.requireSession { api.dailyById(id) }

    override suspend fun dailyCategories(): Map<String, Boolean> = session.requireSession { api.dailyCategories() }

    override suspend fun saveDailyCategories(categories: Map<String, Boolean>): Map<String, Boolean> =
        session.requireSession { api.saveDailyCategories(categories) }
}
