package com.yonababy.app.feature.pregnancy.data.repository

import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.pregnancy.domain.repository.PregnancyRepository
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.session.LocalCache
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PregnancyRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
    private val cache: LocalCache,
) : PregnancyRepository {
    override suspend fun pregnancy(): PregnancySnapshot? = session.requireSession { api.pregnancy() }

    override suspend fun savePregnancy(kind: String, date: String): PregnancySnapshot =
        session.requireSession { api.savePregnancy(kind, date) }

    override suspend fun preferences(): ContentPreferences = session.requireSession { api.preferences() }

    override suspend fun savePreferences(preferences: ContentPreferences): ContentPreferences =
        session.requireSession { api.savePreferences(preferences) }

    override suspend fun closePregnancy() {
        session.requireSession { api.closePregnancy() }
        cache.clearOnboarding(session.userId())
    }

    override suspend fun recordBirth(birthDate: String, babyName: String?): PregnancySnapshot =
        session.requireSession { api.recordBirth(birthDate, babyName) }

    override suspend fun correctBirth(birthDate: String, babyName: String?): PregnancySnapshot =
        session.requireSession { api.correctBirth(birthDate, babyName) }

    override suspend fun undoBirth(): PregnancySnapshot = session.requireSession { api.undoBirth() }

    override fun readStoryTitle(): String = cache.readStoryTitle(session.userId())

    override fun saveStoryTitle(title: String) {
        cache.saveStoryTitle(session.userId(), title)
    }

    override suspend fun week(week: Int): WeekPayload = session.requireSession { api.week(week) }

    override fun saveOnboarding(pregnancy: PregnancySnapshot, preferences: ContentPreferences) {
        val id = session.userId()
        if (id.isNotBlank()) {
            cache.saveOnboarding(id, pregnancy, preferences)
        }
    }

    override fun readOnboarding(): Pair<PregnancySnapshot, ContentPreferences>? {
        val id = session.userId()
        return if (id.isBlank()) null else cache.readOnboarding(id)
    }

    override fun saveWeek(payload: WeekPayload) {
        val id = session.userId()
        if (id.isNotBlank()) {
            cache.saveWeek(id, payload.week, payload)
        }
    }

    override fun readWeek(week: Int): WeekContent? {
        val id = session.userId()
        return if (id.isBlank()) null else cache.readWeek(id, week)
    }

    override fun readCachedWeek(week: Int): WeekPayload? {
        val id = session.userId()
        return if (id.isBlank()) null else cache.readCachedWeek(id, week)
    }

    override fun clearWeek(week: Int) {
        val id = session.userId()
        if (id.isNotBlank()) {
            cache.clearWeek(id, week)
        }
    }
}
