package com.yonababy.app.feature.pregnancy.domain.repository

import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekPayload

interface PregnancyRepository {
    suspend fun pregnancy(): PregnancySnapshot?

    suspend fun savePregnancy(kind: String, date: String): PregnancySnapshot

    suspend fun preferences(): ContentPreferences

    suspend fun savePreferences(preferences: ContentPreferences): ContentPreferences

    suspend fun closePregnancy()

    suspend fun recordBirth(birthDate: String, babyName: String?): PregnancySnapshot

    suspend fun correctBirth(birthDate: String, babyName: String?): PregnancySnapshot

    suspend fun undoBirth(): PregnancySnapshot

    fun readStoryTitle(): String

    fun saveStoryTitle(title: String)

    suspend fun week(week: Int): WeekPayload

    fun saveOnboarding(pregnancy: PregnancySnapshot, preferences: ContentPreferences)

    fun readOnboarding(): Pair<PregnancySnapshot, ContentPreferences>?

    fun saveWeek(payload: WeekPayload)

    fun readWeek(week: Int): WeekContent?

    fun readCachedWeek(week: Int): WeekPayload?

    fun clearWeek(week: Int)
}
