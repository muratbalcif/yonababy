package com.yonababy.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.session.SessionRepository
import com.yonababy.app.spirit.SpiritItem
import com.yonababy.app.spirit.spiritFavoriteMessage
import com.yonababy.app.spirit.spiritLoadMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SpiritUi(
    val items: List<SpiritItem> = emptyList(),
    val daily: SpiritItem? = null,
    val favorites: List<SpiritItem> = emptyList(),
    val history: List<SpiritItem> = emptyList(),
    val error: String? = null,
)

@HiltViewModel
class SpiritViewModel @Inject constructor(
    private val session: SessionRepository,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(SpiritUi())
    val state: StateFlow<SpiritUi> = stateFlow
    private var loadJob: Job? = null

    fun open(enabled: Boolean) {
        loadJob?.cancel()
        if (!enabled) {
            stateFlow.value = SpiritUi()
            return
        }
        loadJob = viewModelScope.launch {
            try {
                val catalog = session.spiritCatalog()
                val favorites = session.spiritFavorites()
                val history = session.spiritHistory()
                stateFlow.value = SpiritUi(
                    items = catalog.items,
                    daily = catalog.daily,
                    favorites = favorites,
                    history = history,
                )
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = spiritLoadMessage(error.status, error.message)) }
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
