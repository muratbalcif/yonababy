package com.yonababy.app.feature.spirit.viewmodel

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.spirit.state.SpiritUi

import com.yonababy.app.ui.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.analytics.Analytics
import com.yonababy.app.analytics.AnalyticsEvent
import com.yonababy.app.analytics.NoOpAnalytics
import com.yonababy.app.analytics.analyticsReason
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.journal.domain.repository.JournalRepository
import com.yonababy.app.feature.pregnancy.domain.repository.PregnancyRepository
import com.yonababy.app.feature.spirit.domain.repository.SpiritRepository
import com.yonababy.app.feature.journal.model.journalWrite
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SPIRIT_REFRESH_NOTICE
import com.yonababy.app.feature.spirit.model.spiritFavoriteMessage
import com.yonababy.app.feature.spirit.model.birthPreparationError
import com.yonababy.app.feature.spirit.model.replaceSpiritMoment
import com.yonababy.app.feature.spirit.model.spiritLoadMessage
import com.yonababy.app.feature.spirit.model.spiritMomentItem
import com.yonababy.app.feature.spirit.model.spiritRefreshExclude
import com.yonababy.app.feature.spirit.model.spiritRefreshRole
import com.yonababy.app.feature.spirit.model.spiritShown
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.core.watchface.NoOpWatchFaceRelay
import com.yonababy.core.watchface.WatchFaceBook
import com.yonababy.core.watchface.WatchFaceRules
import com.yonababy.core.watchface.watchSyncedLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class SpiritViewModel @Inject constructor(
    private val spirit: SpiritRepository,
    private val pregnancy: PregnancyRepository,
    private val journal: JournalRepository,
    private val analytics: Analytics = NoOpAnalytics,
    private val watch: WatchFaceBook = WatchFaceBook(NoOpWatchFaceRelay()),
) : ViewModel(), com.yonababy.app.feature.spirit.presentation.SpiritActions {
    private val stateFlow = MutableStateFlow(SpiritUi())
    val state: StateFlow<SpiritUi> = stateFlow
    private var loadJob: Job? = null
    private var openedId = ""
    private var readyFor = ""
    private val refreshLock = Mutex()
    private data class LoadedSpirit(val catalog: com.yonababy.app.feature.spirit.model.SpiritCatalog, val favorites: List<SpiritItem>, val history: List<SpiritItem>, val themes: List<com.yonababy.app.feature.spirit.model.SpiritTheme>, val theme: String?)
    internal var today: () -> String = { LocalDate.now(ZoneId.of("Europe/Istanbul")).toString() }

    fun openAt(page: String) {
        stateFlow.update { it.copy(start = page) }
    }

    override fun openItem(id: String) {
        openedId = id
        viewModelScope.launch {
            val item = try {
                spirit.spiritContent(id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: ApiException) {
                null
            }
            if (openedId == id) {
                stateFlow.update { it.copy(opened = item) }
            }
        }
    }

    override fun consumeStart() {
        stateFlow.update { it.copy(start = "") }
    }

    private var openedFor = ""

    override fun reload() {
        readyFor = ""
        open(true, openedFor)
    }

    override fun open(enabled: Boolean, userId: String) {
        openedFor = userId
        if (!enabled) {
            loadJob?.cancel()
            readyFor = ""
            stateFlow.value = SpiritUi()
            return
        }
        val current = stateFlow.value
        val today = today()
        if (userId.isNotBlank() && readyFor == userId && current.journey?.date == today && current.error == null) {
            publishJourney(userId, current.journey)
            return
        }
        if (loadJob?.isActive == true) {
            return
        }
        if (current.journey != null && current.journey.date != today) {
            reloadJourney(userId, today)
            return
        }
        loadJob?.cancel()
        readyFor = ""
        val start = current.start
        stateFlow.update { it.copy(loading = it.journey == null, start = start, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val journey = spirit.spiritJourneyCached()
                if (journey.date == today) {
                    val done = spirit.journeyDone(journey.date)
                    stateFlow.update { it.copy(journey = journey, done = done, loading = false, error = null) }
                    publishJourney(userId, journey)
                }
                val (catalog, favorites, history, themes, theme) = coroutineScope {
                    val catalog = async { spirit.spiritCatalog() }
                    val favorites = async { spirit.spiritFavorites() }
                    val history = async { spirit.spiritHistory() }
                    val themes = async { spirit.spiritThemes() }
                    val theme = async { pregnancy.preferences().spiritTheme }
                    LoadedSpirit(catalog.await(), favorites.await(), history.await(), themes.await(), theme.await())
                }
                if (journey.date != today) {
                    stateFlow.update { it.copy(loading = false, journey = null, error = spiritLoadMessage(409, null)) }
                    return@launch
                }
                val done = spirit.journeyDone(journey.date)
                stateFlow.update {
                    it.copy(
                        items = catalog.items,
                        daily = catalog.daily,
                        journey = journey,
                        favorites = favorites,
                        history = history,
                        themes = themes,
                        themeSlug = theme,
                        done = done,
                        loading = false,
                        error = null,
                    )
                }
                readyFor = userId
                publishJourney(userId, journey)
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = spiritLoadMessage(error.status, error.message)) }
            }
        }
    }

    private fun reloadJourney(userId: String, today: String) {
        loadJob?.cancel()
        readyFor = ""
        stateFlow.update { it.copy(loading = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val journey = spirit.spiritJourneyCached()
                if (journey.date != today) {
                    stateFlow.update { it.copy(loading = false, journey = null, error = spiritLoadMessage(409, null)) }
                    return@launch
                }
                val done = spirit.journeyDone(journey.date)
                stateFlow.update { it.copy(journey = journey, done = done, loading = false, error = null) }
                readyFor = userId
                publishJourney(userId, journey)
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, journey = null, error = spiritLoadMessage(error.status, error.message)) }
            }
        }
    }

    override fun selectTheme(slug: String?) {
        if (stateFlow.value.themeSaving) {
            return
        }
        val previous = stateFlow.value.themeSlug
        stateFlow.update { it.copy(themeSlug = slug, themeSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val current = pregnancy.preferences()
                val saved = pregnancy.savePreferences(current.copy(spiritTheme = slug))
                stateFlow.update { it.copy(themeSlug = saved.spiritTheme, themeSaving = false, error = null) }
            } catch (error: ApiException) {
                stateFlow.update {
                    it.copy(themeSlug = previous, themeSaving = false, error = spiritLoadMessage(error.status, error.message))
                }
            }
        }
    }

    override fun saveBabyNote(body: String) {
        if (stateFlow.value.noteSaving) {
            return
        }
        val date = stateFlow.value.journey?.date?.takeIf { it.isNotBlank() } ?: return
        val text = body.trim()
        if (text.isEmpty()) {
            stateFlow.update { it.copy(error = localized("loc_spiritviewmodel_bebegine_bir_cumle_yaz")) }
            return
        }
        stateFlow.update { it.copy(noteSaving = true, error = null) }
        viewModelScope.launch {
            try {
                journal.createJournal(journalWrite(localized("note_my_baby"), text, date, null, "letter"))
                stateFlow.update { it.copy(journey = it.journey?.copy(babyNote = text), noteSaving = false, error = null) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(noteSaving = false, error = spiritLoadMessage(error.status, error.message)) }
            }
        }
    }

    override fun refreshMoment(kind: String) {
        val role = spiritRefreshRole(kind) ?: return
        val journey = stateFlow.value.journey ?: return
        if (role in stateFlow.value.refreshing) {
            return
        }
        val current = spiritMomentItem(journey, role)
        val exclude = spiritRefreshExclude(current?.id.orEmpty(), spiritShown(journey, role))
        stateFlow.update { it.copy(refreshing = it.refreshing + role, refreshNotice = null) }
        viewModelScope.launch {
            try {
                val item = spirit.refreshSpiritJourney(role, exclude.joinToString(","))
                if (item == null || item.id == current?.id) {
                    stateFlow.update { it.copy(refreshing = it.refreshing - role, refreshNotice = SPIRIT_REFRESH_NOTICE) }
                    return@launch
                }
                refreshLock.withLock {
                    val saved = stateFlow.updateAndGet { state ->
                        val base = state.journey
                        if (base == null || spiritMomentItem(base, role)?.id != current?.id) {
                            return@updateAndGet state.copy(refreshing = state.refreshing - role)
                        }
                        state.copy(
                            journey = replaceSpiritMoment(base, kind, item),
                            refreshing = state.refreshing - role,
                            refreshNotice = null,
                        )
                    }.journey
                    if (saved != null) {
                        spirit.storeSpiritJourney(saved)
                    }
                }
            } catch (_: ApiException) {
                stateFlow.update {
                    it.copy(refreshing = it.refreshing - role, refreshNotice = SPIRIT_REFRESH_NOTICE)
                }
            }
        }
    }

    override fun markStep(kind: String) {
        val date = stateFlow.value.journey?.date?.takeIf { it.isNotBlank() } ?: return
        if (kind in stateFlow.value.done) {
            return
        }
        val next = stateFlow.value.done + kind
        stateFlow.update { it.copy(done = next) }
        viewModelScope.launch { spirit.storeJourneyDone(date, next) }
    }

    override fun loadBirth() {
        if (stateFlow.value.birthLoading) {
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(birthLoading = true, birthError = null) }
            try {
                val birth = spirit.birthPreparation()
                stateFlow.update { it.copy(birth = birth, birthLoading = false, birthError = null) }
            } catch (_: ApiException) {
                stateFlow.update { it.copy(birthLoading = false, birthError = birthPreparationError) }
            }
        }
    }

    override fun toggleFavorite(id: String) {
        viewModelScope.launch {
            try {
                val saved = stateFlow.value.favorites.any { it.id == id }
                if (saved) spirit.removeSpiritFavorite(id) else spirit.addSpiritFavorite(id)
                if (!saved) {
                    analytics.track(AnalyticsEvent.ContentFavorited)
                }
                stateFlow.update { it.copy(favorites = spirit.spiritFavorites(), error = null) }
            } catch (error: ApiException) {
                analytics.track(AnalyticsEvent.FlowFailed("spirit_favorite", analyticsReason(error.status)))
                stateFlow.update { it.copy(error = spiritFavoriteMessage(error.status, error.message)) }
            }
        }
    }

    private fun publishJourney(userId: String, journey: SpiritJourney?) {
        if (userId.isBlank() || journey == null || journey.date != today()) return
        watch.publishSpirit(
            userId = userId,
            intention = watchSpiritGlance(journey.intention),
            prayer = watchSpiritGlance(journey.prayer),
            verse = watchSpiritGlance(journey.reading),
            thought = watchSpiritGlance(journey.reflection),
            spiritDay = journey.date,
            syncedAt = Instant.now().toString(),
            syncedLabel = watchSyncedLabel(),
        )
    }

}

internal fun watchSpiritGlance(item: SpiritItem?): String {
    if (item == null) return ""
    val translation = item.quranVerse?.translationText?.trim().orEmpty()
    val body = if (item.type == "ayet" && translation.isNotEmpty()) translation else item.summary.ifBlank { item.body }
    val titled = if (item.title.isBlank()) body else "${item.title}. $body"
    return WatchFaceRules.clip(titled, 220)
}
