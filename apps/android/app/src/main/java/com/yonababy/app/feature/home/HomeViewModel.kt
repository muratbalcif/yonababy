package com.yonababy.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.home.model.HomeBoard
import com.yonababy.app.feature.home.model.homeBoard
import com.yonababy.app.feature.journal.model.istanbulTodayIso
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.model.journalWrite
import com.yonababy.app.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

data class HomeDash(
    val loading: Boolean = false,
    val error: String? = null,
    val saved: String? = null,
    val saving: Boolean = false,
    val board: HomeBoard = HomeBoard(emptyList(), null, emptyList()),
    val mood: String? = null,
    val note: String = "",
    val journalId: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val session: SessionRepository,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(HomeDash())
    val state: StateFlow<HomeDash> = stateFlow

    fun load() {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val plans = session.reminders()
                val page = session.journal(1)
                val today = istanbulTodayIso()
                val entry = page.items.firstOrNull { it.entryDate == today && it.entryType == "note" }
                val now = ZonedDateTime.now(ZoneId.of("Europe/Istanbul"))
                stateFlow.update {
                    it.copy(
                        loading = false,
                        board = homeBoard(plans, now),
                        mood = entry?.mood,
                        note = entry?.body.orEmpty(),
                        journalId = entry?.id,
                    )
                }
            } catch (error: ApiException) {
                stateFlow.update {
                    it.copy(loading = false, error = if (error.status == null) "Bağlantı yok." else error.message)
                }
            }
        }
    }

    fun selectMood(value: String) {
        stateFlow.update { it.copy(mood = if (it.mood == value) null else value, saved = null) }
    }

    fun editNote(value: String) {
        stateFlow.update { it.copy(note = value, saved = null) }
    }

    fun saveFeeling() {
        val current = stateFlow.value
        val body = current.note.trim().ifBlank { journalMoodLabel(current.mood) }
        if (body.isNullOrBlank()) {
            stateFlow.update { it.copy(error = "Bir duygu seç veya kısa bir not yaz.") }
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(saving = true, error = null, saved = null) }
            try {
                val write = journalWrite("", body, istanbulTodayIso(), current.mood, "note")
                val saved = if (current.journalId == null) {
                    session.createJournal(write)
                } else {
                    session.updateJournal(current.journalId, write)
                }
                stateFlow.update {
                    it.copy(saving = false, journalId = saved.id, mood = saved.mood, note = saved.body, saved = "Kaydedildi.")
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(saving = false, error = error.message ?: "Kaydedilemedi.") }
            }
        }
    }
}
