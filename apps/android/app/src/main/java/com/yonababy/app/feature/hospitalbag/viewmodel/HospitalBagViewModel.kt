package com.yonababy.app.feature.hospitalbag.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.hospitalbag.domain.repository.HospitalBagRepository
import com.yonababy.app.feature.hospitalbag.model.HospitalBagItem
import com.yonababy.app.feature.hospitalbag.model.HospitalBagWrite
import com.yonababy.app.feature.hospitalbag.model.key
import com.yonababy.app.feature.hospitalbag.presentation.HospitalBagActions
import com.yonababy.app.feature.hospitalbag.state.HospitalBagUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HospitalBagViewModel @Inject constructor(
    private val bags: HospitalBagRepository,
) : ViewModel(), HospitalBagActions {
    private val stateFlow = MutableStateFlow(HospitalBagUi())
    val state: StateFlow<HospitalBagUi> = stateFlow

    override fun load() {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                stateFlow.update { it.copy(loading = false, bag = bags.load()) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(loading = false, error = message(error)) }
            }
        }
    }

    override fun togglePacked(item: HospitalBagItem) {
        val next = if (item.status == "PACKED") "NOT_STARTED" else "PACKED"
        setStatus(item, next)
    }

    override fun setStatus(item: HospitalBagItem, status: String) {
        write(item, HospitalBagWrite(templateItemId = item.templateItemId, status = status, quantity = item.quantity, note = item.note))
    }

    override fun saveDetails(item: HospitalBagItem, quantity: Int, note: String) {
        if (quantity < 0) {
            stateFlow.update { it.copy(error = "Miktar negatif olamaz.") }
            return
        }
        write(item, HospitalBagWrite(templateItemId = item.templateItemId, status = item.status, quantity = quantity, note = note))
    }

    override fun addCustom(categoryId: String, name: String, quantity: Int) {
        viewModelScope.launch {
            val previous = stateFlow.value.bag
            stateFlow.update { it.copy(savingKey = "new", error = null) }
            try {
                val bag = bags.add(HospitalBagWrite(categoryId = categoryId, customName = name.trim(), quantity = quantity, status = "NOT_STARTED"))
                stateFlow.update { it.copy(savingKey = null, bag = bag) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, bag = previous, error = message(error)) }
            }
        }
    }

    override fun remove(item: HospitalBagItem) {
        val id = item.id
        if (id == null) {
            write(item, HospitalBagWrite(templateItemId = item.templateItemId, removed = true, status = item.status))
            return
        }
        viewModelScope.launch {
            val previous = stateFlow.value.bag
            stateFlow.update { it.copy(savingKey = item.key(), error = null) }
            try {
                stateFlow.update { it.copy(savingKey = null, bag = bags.remove(id)) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, bag = previous, error = message(error)) }
            }
        }
    }

    override fun askReset(open: Boolean) {
        stateFlow.update { it.copy(confirmReset = open) }
    }

    override fun reset() {
        viewModelScope.launch {
            val previous = stateFlow.value.bag
            stateFlow.update { it.copy(savingKey = "reset", confirmReset = false, error = null) }
            try {
                stateFlow.update { it.copy(savingKey = null, bag = bags.reset()) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, bag = previous, error = message(error)) }
            }
        }
    }

    private fun write(item: HospitalBagItem, body: HospitalBagWrite) {
        viewModelScope.launch {
            val previous = stateFlow.value.bag
            stateFlow.update { it.copy(savingKey = item.key(), error = null) }
            try {
                val bag = if (item.id == null) bags.add(body) else bags.update(item.id, body)
                stateFlow.update { it.copy(savingKey = null, bag = bag) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, bag = previous, error = message(error)) }
            }
        }
    }

    private fun message(error: Exception): String =
        if (error is ApiException) error.message ?: "İşlem tamamlanamadı." else "İşlem tamamlanamadı."
}
