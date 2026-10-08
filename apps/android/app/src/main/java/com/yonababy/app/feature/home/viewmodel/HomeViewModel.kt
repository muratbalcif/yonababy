package com.yonababy.app.feature.home.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.home.state.HomeDash
import com.yonababy.app.feature.journal.domain.repository.JournalRepository
import com.yonababy.app.feature.spirit.domain.repository.SpiritRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val journal: JournalRepository,
    private val spirit: SpiritRepository,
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

    fun loadSpirit(enabled: Boolean) {
        if (!enabled) {
            stateFlow.update { it.copy(spirit = null, spiritLoading = false, spiritError = false) }
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(spiritLoading = true, spiritError = false) }
            try {
                val journey = spirit.spiritJourney()
                stateFlow.update { it.copy(spiritLoading = false, spiritError = false, spirit = journey) }
            } catch (_: ApiException) {
                stateFlow.update { it.copy(spiritLoading = false, spiritError = true) }
            }
        }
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

}
