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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class SpiritRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
    private val cache: LocalCache,
    private val logger: AppLogger,
) : SpiritRepository {
    private val preloadMutex = Mutex()
    private var preloadOwner = ""
    private var preloadDate = ""
    private var catalogCache: SpiritCatalog? = null
    private var themesCache: List<SpiritTheme>? = null
    private var favoritesCache: List<SpiritItem>? = null
    private var historyCache: List<SpiritItem>? = null

    override suspend fun preloadSpirit() {
        val owner = session.userId()
        if (owner.isBlank()) return
        val date = LocalDate.now(ZoneId.of("Europe/Istanbul")).toString()
        preloadMutex.withLock {
            if (preloadOwner != owner) {
                preloadOwner = owner
                preloadDate = ""
                catalogCache = null
                themesCache = null
                favoritesCache = null
                historyCache = null
            }
            if (preloadDate == date && catalogCache != null && themesCache != null &&
                favoritesCache != null && historyCache != null) return@withLock
            coroutineScope {
                val journey = async { runCatching { spiritJourneyCached() } }
                val catalog = async { runCatching { session.requireSession { api.spiritCatalog() } } }
                val themes = async { runCatching { session.requireSession { api.spiritThemes() } } }
                val favorites = async { runCatching { session.requireSession { api.spiritFavorites() } } }
                val history = async { runCatching { session.requireSession { api.spiritHistory() } } }
                journey.await()
                if (session.userId() == owner) {
                    catalog.await().getOrNull()?.let { catalogCache = it }
                    themes.await().getOrNull()?.let { themesCache = it }
                    favorites.await().getOrNull()?.let { favoritesCache = it }
                    history.await().getOrNull()?.let { historyCache = it }
                    preloadDate = date
                }
            }
        }
    }

    override suspend fun spiritCatalog(): SpiritCatalog {
        val owner = session.userId()
        if (owner.isNotBlank() && owner == preloadOwner) catalogCache?.let { return it }
        return session.requireSession { api.spiritCatalog() }.also {
            if (session.userId() == owner && owner.isNotBlank()) { preloadOwner = owner; catalogCache = it }
        }
    }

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

    override suspend fun spiritThemes(): List<SpiritTheme> {
        val owner = session.userId()
        if (owner.isNotBlank() && owner == preloadOwner) themesCache?.let { return it }
        return session.requireSession { api.spiritThemes() }.also {
            if (session.userId() == owner && owner.isNotBlank()) { preloadOwner = owner; themesCache = it }
        }
    }

    override suspend fun spiritFavorites(): List<SpiritItem> {
        val owner = session.userId()
        if (owner.isNotBlank() && owner == preloadOwner) favoritesCache?.let { return it }
        return session.requireSession { api.spiritFavorites() }.also {
            if (session.userId() == owner && owner.isNotBlank()) { preloadOwner = owner; favoritesCache = it }
        }
    }

    override suspend fun spiritHistory(): List<SpiritItem> {
        val owner = session.userId()
        if (owner.isNotBlank() && owner == preloadOwner) historyCache?.let { return it }
        return session.requireSession { api.spiritHistory() }.also {
            if (session.userId() == owner && owner.isNotBlank()) { preloadOwner = owner; historyCache = it }
        }
    }

    override suspend fun addSpiritFavorite(id: String) {
        session.requireSession { api.addSpiritFavorite(id) }
        favoritesCache = null
    }

    override suspend fun removeSpiritFavorite(id: String) {
        session.requireSession { api.removeSpiritFavorite(id) }
        favoritesCache = null
    }
}
