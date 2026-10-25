package com.yonababy.app.feature.prenatal.viewmodel

import com.yonababy.core.watchface.localization.localized

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.prenatal.domain.repository.PrenatalRepository
import com.yonababy.app.feature.prenatal.model.PrenatalItem
import com.yonababy.app.feature.prenatal.model.PrenatalWrite
import com.yonababy.app.feature.prenatal.model.key
import com.yonababy.app.feature.prenatal.presentation.PrenatalActions
import com.yonababy.app.feature.prenatal.state.PrenatalUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PrenatalViewModel @Inject constructor(
    private val tests: PrenatalRepository,
) : ViewModel(), PrenatalActions {
    private val stateFlow = MutableStateFlow(PrenatalUi())
    val state: StateFlow<PrenatalUi> = stateFlow

    override fun load() {
        if (stateFlow.value.loading) return
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                stateFlow.update { it.copy(loading = false, board = tests.load()) }
            } catch (error: Exception) {
                Log.e("PrenatalViewModel", "GET /api/v1/prenatal-tests failed", error)
                stateFlow.update { it.copy(loading = false, error = message(error)) }
            }
        }
    }

    override fun save(item: PrenatalItem, body: PrenatalWrite) {
        viewModelScope.launch {
            val previous = stateFlow.value.board
            stateFlow.update { it.copy(savingKey = item.key(), error = null) }
            try {
                val board = if (item.id == null) tests.add(body.copy(definitionId = item.definitionId)) else tests.update(item.id, body)
                stateFlow.update { it.copy(savingKey = null, board = board) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, board = previous, error = message(error)) }
            }
        }
    }

    override fun addCustom(title: String) {
        val name = title.trim()
        if (name.isEmpty()) {
            stateFlow.update { it.copy(error = localized("loc_prenatalviewmodel_kontrol_adi_gerekir")) }
            return
        }
        viewModelScope.launch {
            val previous = stateFlow.value.board
            stateFlow.update { it.copy(savingKey = "new", error = null) }
            try {
                stateFlow.update { it.copy(savingKey = null, board = tests.add(PrenatalWrite(customTitle = name, status = "DOCTOR_RECOMMENDED"))) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, board = previous, error = message(error)) }
            }
        }
    }

    override fun remove(item: PrenatalItem) {
        val id = item.id ?: return
        viewModelScope.launch {
            val previous = stateFlow.value.board
            stateFlow.update { it.copy(savingKey = item.key(), error = null) }
            try {
                stateFlow.update { it.copy(savingKey = null, board = tests.remove(id)) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, board = previous, error = message(error)) }
            }
        }
    }

    override fun attach(item: PrenatalItem, bytes: ByteArray, mimeType: String, fileName: String) {
        val id = item.id ?: return
        viewModelScope.launch {
            val previous = stateFlow.value.board
            stateFlow.update { it.copy(savingKey = item.key(), error = null) }
            try {
                stateFlow.update { it.copy(savingKey = null, board = tests.attach(id, bytes, mimeType, fileName)) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, board = previous, error = message(error)) }
            }
        }
    }

    private fun message(error: Exception): String =
        if (error is ApiException) error.message ?: localized("loc_networkcall_islem_tamamlanamadi") else localized("loc_networkcall_islem_tamamlanamadi")
}
