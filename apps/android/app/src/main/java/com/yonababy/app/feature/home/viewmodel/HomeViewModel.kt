package com.yonababy.app.feature.home.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.home.model.homeBoard
import com.yonababy.app.feature.home.state.HomeDash
import com.yonababy.app.feature.journal.domain.repository.JournalRepository
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.reminder.domain.repository.ReminderRepository
import com.yonababy.app.feature.spirit.domain.repository.SpiritRepository
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.viewmodel.watchSpiritGlance
import com.yonababy.core.watchface.NoOpWatchFaceRelay
import com.yonababy.core.watchface.WatchFaceBook
import com.yonababy.core.watchface.watchSyncedLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val journal: JournalRepository,
    private val spirit: SpiritRepository,
    private val notices: NotificationRepository,
    private val reminders: ReminderRepository,
    private val watch: WatchFaceBook = WatchFaceBook(NoOpWatchFaceRelay()),
) : ViewModel() {
    private val stateFlow = MutableStateFlow(HomeDash())
    val state: StateFlow<HomeDash> = stateFlow

    fun loadJournal() {
        viewModelScope.launch {
            stateFlow.update { it.copy(journalLoading = true, journalError = false) }
            try {
                val latest = journal.journal(1).items.firstOrNull()
                stateFlow.update {
                    it.copy(
                        journalLoading = false,
                        journalError = false,
                        latestJournal = latest,
                    )
                }
            } catch (_: ApiException) {
                stateFlow.update { it.copy(journalLoading = false, journalError = true) }
            }
        }
    }

    internal var today: () -> String = { LocalDate.now(ZoneId.of("Europe/Istanbul")).toString() }

    fun loadSpirit(enabled: Boolean, userId: String = "") {
        if (!enabled) {
            stateFlow.update { it.copy(spirit = null, spiritLoading = false, spiritError = false) }
            return
        }
        viewModelScope.launch {
            launch { runCatching { spirit.preloadSpirit() } }
            val today = today()
            val showing = stateFlow.value.spirit
            if (showing != null && showing.date == today && !stateFlow.value.spiritError) {
                val cached = runCatching { spirit.spiritJourneyCached() }.getOrNull()
                val next = if (cached != null && cached.date == today) cached else showing
                if (next != showing) {
                    stateFlow.update { it.copy(spirit = next, spiritError = false) }
                }
                publishJourney(userId, next)
                return@launch
            }
            stateFlow.update { it.copy(spiritLoading = true, spiritError = false) }
            try {
                val journey = spirit.spiritJourneyCached()
                if (journey.date != today) {
                    stateFlow.update { it.copy(spirit = null, spiritLoading = false, spiritError = true) }
                    return@launch
                }
                stateFlow.update { it.copy(spiritLoading = false, spiritError = false, spirit = journey) }
                publishJourney(userId, journey)
            } catch (_: ApiException) {
                stateFlow.update { it.copy(spirit = null, spiritLoading = false, spiritError = true) }
            }
        }
    }

    private fun publishJourney(userId: String, journey: SpiritJourney) {
        if (userId.isBlank() || journey.date != today()) return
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

    fun loadBirth(enabled: Boolean) {
        if (!enabled) {
            stateFlow.update { it.copy(birth = null, birthLoading = false, birthError = false) }
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(birthLoading = true, birthError = false) }
            try {
                val journey = spirit.birthPreparation()
                stateFlow.update { it.copy(birthLoading = false, birthError = false, birth = journey) }
            } catch (_: ApiException) {
                stateFlow.update { it.copy(birthLoading = false, birthError = true) }
            }
        }
    }

    fun loadUnread() {
        viewModelScope.launch {
            try {
                val count = notices.unreadNotificationCount()
                stateFlow.update { it.copy(unread = count) }
            } catch (_: ApiException) {
                stateFlow.update { it.copy(unread = 0) }
            }
        }
    }

    fun loadVisit() {
        viewModelScope.launch {
            try {
                val next = homeBoard(reminders.reminders()).visit
                stateFlow.update { it.copy(visit = next) }
            } catch (_: ApiException) {
                stateFlow.update { it.copy(visit = null) }
            }
        }
    }

}
