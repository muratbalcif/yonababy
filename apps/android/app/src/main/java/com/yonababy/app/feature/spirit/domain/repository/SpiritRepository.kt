package com.yonababy.app.feature.spirit.domain.repository

import com.yonababy.app.feature.spirit.model.SpiritCatalog
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritTheme

interface SpiritRepository {
    suspend fun preloadSpirit()

    suspend fun spiritCatalog(): SpiritCatalog

    suspend fun spiritContent(id: String): SpiritItem?

    suspend fun spiritJourney(): SpiritJourney

    suspend fun spiritJourneyCached(): SpiritJourney

    suspend fun refreshSpiritJourney(role: String, exclude: String): SpiritItem?

    suspend fun journeyDone(date: String): Set<String>

    suspend fun storeJourneyDone(date: String, done: Set<String>)

    suspend fun storeSpiritJourney(journey: SpiritJourney)

    suspend fun birthPreparation(): SpiritJourney

    suspend fun spiritThemes(): List<SpiritTheme>

    suspend fun spiritFavorites(): List<SpiritItem>

    suspend fun spiritHistory(): List<SpiritItem>

    suspend fun addSpiritFavorite(id: String)

    suspend fun removeSpiritFavorite(id: String)
}
