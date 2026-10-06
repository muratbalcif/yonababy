package com.yonababy.app.feature.spirit.viewmodel

import com.yonababy.app.feature.spirit.state.SpiritUi

import com.yonababy.app.ui.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.session.SessionRepository
import com.yonababy.app.feature.journal.model.journalWrite
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.spiritFavoriteMessage
import com.yonababy.app.feature.spirit.model.birthPreparationError
import com.yonababy.app.feature.spirit.model.spiritLoadMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SpiritViewModel @Inject constructor(
    private val session: SessionRepository,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(SpiritUi())
    val state: StateFlow<SpiritUi> = stateFlow
    private var loadJob: Job? = null

    fun openAt(page: String) {
        stateFlow.update { it.copy(start = page) }
    }

    fun consumeStart() {
        stateFlow.update { it.copy(start = "") }
    }

    fun open(enabled: Boolean) {
        loadJob?.cancel()
        if (!enabled) {
            stateFlow.value = SpiritUi()
            return
        }
        val start = stateFlow.value.start
        stateFlow.update { it.copy(loading = true, error = null, start = start) }
        loadJob = viewModelScope.launch {
            try {
                val catalog = session.spiritCatalog()
                val favorites = session.spiritFavorites()
                val history = session.spiritHistory()
                val themes = session.spiritThemes()
                val journey = session.spiritJourneyCached()
                val theme = session.preferences().spiritTheme
                stateFlow.update {
                    it.copy(
                        items = catalog.items,
                        daily = catalog.daily,
                        journey = journey,
                        favorites = favorites,
                        history = history,
                        themes = themes,
                        themeSlug = theme,
                        loading = false,
                        error = null,
                    )
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = spiritLoadMessage(error.status, error.message)) }
            }
        }
    }

    fun selectTheme(slug: String?) {
        if (stateFlow.value.themeSaving) {
            return
        }
        val previous = stateFlow.value.themeSlug
        stateFlow.update { it.copy(themeSlug = slug, themeSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val current = session.preferences()
                val saved = session.savePreferences(current.copy(spiritTheme = slug))
                stateFlow.update { it.copy(themeSlug = saved.spiritTheme, themeSaving = false, error = null) }
            } catch (error: ApiException) {
                stateFlow.update {
                    it.copy(themeSlug = previous, themeSaving = false, error = spiritLoadMessage(error.status, error.message))
                }
            }
        }
    }

    fun saveBabyNote(body: String) {
        if (stateFlow.value.noteSaving) {
            return
        }
        val date = stateFlow.value.journey?.date?.takeIf { it.isNotBlank() } ?: return
        val text = body.trim()
        if (text.isEmpty()) {
            stateFlow.update { it.copy(error = "Bebeğine bir cümle yaz.") }
            return
        }
        stateFlow.update { it.copy(noteSaving = true, error = null) }
        viewModelScope.launch {
            try {
                session.createJournal(journalWrite("Bebeğime Not", text, date, null, "letter"))
                stateFlow.update { it.copy(journey = it.journey?.copy(babyNote = text), noteSaving = false, error = null) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(noteSaving = false, error = spiritLoadMessage(error.status, error.message)) }
            }
        }
    }

    fun loadBirth() {
        if (stateFlow.value.birthLoading) {
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(birthLoading = true, birthError = null) }
            try {
                val birth = session.birthPreparation()
                stateFlow.update { it.copy(birth = birth, birthLoading = false, birthError = null) }
            } catch (_: ApiException) {
                stateFlow.update { it.copy(birthLoading = false, birthError = birthPreparationError) }
            }
        }
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch {
            try {
                val saved = stateFlow.value.favorites.any { it.id == id }
                if (saved) session.removeSpiritFavorite(id) else session.addSpiritFavorite(id)
                stateFlow.update { it.copy(favorites = session.spiritFavorites(), error = null) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = spiritFavoriteMessage(error.status, error.message)) }
            }
        }
    }
}
