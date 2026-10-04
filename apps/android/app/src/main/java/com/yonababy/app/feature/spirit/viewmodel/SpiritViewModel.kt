package com.yonababy.app.feature.spirit.viewmodel

import com.yonababy.app.feature.spirit.state.SpiritUi

import com.yonababy.app.ui.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.session.SessionRepository
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.spiritFavoriteMessage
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
                stateFlow.update {
                    it.copy(
                        items = catalog.items,
                        daily = catalog.daily,
                        favorites = favorites,
                        history = history,
                        themes = themes,
                        loading = false,
                        error = null,
                    )
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = spiritLoadMessage(error.status, error.message)) }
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
