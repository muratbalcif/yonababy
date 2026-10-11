package com.yonababy.app.feature.spirit.data.repository

import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.spirit.domain.repository.SpiritRepository
import com.yonababy.app.feature.spirit.model.SpiritCatalog
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritTheme
import com.yonababy.app.logging.AppLogger
import com.yonababy.app.logging.LogTags
import com.yonababy.app.session.LocalCache
import com.yonababy.app.session.SessionManager
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class SpiritRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
    private val cache: LocalCache,
    private val logger: AppLogger,
) : SpiritRepository {
    override suspend fun spiritCatalog(): SpiritCatalog = session.requireSession { api.spiritCatalog() }

    override suspend fun spiritContent(id: String): SpiritItem? = session.requireSession { api.spiritContent(id) }

    override suspend fun spiritJourney(): SpiritJourney = session.requireSession { api.spiritJourney() }

    override suspend fun spiritJourneyCached(): SpiritJourney {
        val today = LocalDate.now(ZoneId.of("Europe/Istanbul")).toString()
        val id = session.userId()
        if (id.isNotBlank()) {
            val cached = withContext(Dispatchers.IO) {
                runCatching { cache.readSpiritJourney(id, today) }.getOrNull()
            }
            if (cached != null) {
                logger.debug(LogTags.SPIRIT, "SpiritJourney cache HIT: $today")
                return cached
            }
            logger.debug(LogTags.SPIRIT, "SpiritJourney cache MISS: $today")
        }
        val journey = spiritJourney()
        if (id.isNotBlank()) {
            val date = journey.date.ifBlank { today }
            val stored = if (journey.date.isBlank()) journey.copy(date = date) else journey
            withContext(Dispatchers.IO) {
                runCatching { cache.saveSpiritJourney(id, date, stored) }
            }
            logger.debug(LogTags.SPIRIT, "SpiritJourney API loaded: $date")
        }
        return if (id.isNotBlank() && journey.date.isBlank()) journey.copy(date = today) else journey
    }

    override suspend fun refreshSpiritJourney(role: String, exclude: String): SpiritItem? =
        session.requireSession { api.refreshSpiritJourney(role, exclude) }

    override suspend fun journeyDone(date: String): Set<String> {
        val id = session.userId()
        if (id.isBlank() || date.isBlank()) {
            return emptySet()
        }
        return withContext(Dispatchers.IO) { cache.readJourneyDone(id, date) }
    }

    override suspend fun storeJourneyDone(date: String, done: Set<String>) {
        val id = session.userId()
        if (id.isBlank() || date.isBlank()) {
            return
        }
        withContext(Dispatchers.IO) { cache.writeJourneyDone(id, date, done) }
    }

    override suspend fun storeSpiritJourney(journey: SpiritJourney) {
        val id = session.userId()
        val date = journey.date
        if (id.isBlank() || date.isBlank()) {
            return
        }
        withContext(Dispatchers.IO) {
            runCatching { cache.saveSpiritJourney(id, date, journey) }
        }
    }

    override suspend fun birthPreparation(): SpiritJourney = session.requireSession { api.birthPreparation() }

    override suspend fun spiritThemes(): List<SpiritTheme> = session.requireSession { api.spiritThemes() }

    override suspend fun spiritFavorites(): List<SpiritItem> = session.requireSession { api.spiritFavorites() }

    override suspend fun spiritHistory(): List<SpiritItem> = session.requireSession { api.spiritHistory() }

    override suspend fun addSpiritFavorite(id: String) {
        session.requireSession { api.addSpiritFavorite(id) }
    }

    override suspend fun removeSpiritFavorite(id: String) {
        session.requireSession { api.removeSpiritFavorite(id) }
    }
}
