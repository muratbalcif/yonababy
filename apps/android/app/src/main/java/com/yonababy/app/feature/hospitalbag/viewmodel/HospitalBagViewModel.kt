package com.yonababy.app.feature.hospitalbag.viewmodel

import com.yonababy.core.watchface.localization.localized

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.hospitalbag.domain.repository.HospitalBagRepository
import com.yonababy.app.feature.hospitalbag.model.HospitalBagItem
import com.yonababy.app.feature.hospitalbag.model.HospitalBagWrite
import com.yonababy.app.feature.hospitalbag.model.key
import com.yonababy.app.feature.hospitalbag.presentation.HospitalBagActions
import com.yonababy.app.feature.hospitalbag.state.HospitalBagPage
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
            val bagResult = runCatching { bags.load() }
            val listsResult = runCatching { bags.lists() }
            val guidesResult = runCatching { bags.guides() }
            stateFlow.update {
                it.copy(
                    loading = false,
                    bag = bagResult.getOrNull() ?: it.bag,
                    error = bagResult.exceptionOrNull()?.let { error -> message(error as? Exception ?: Exception(error.message)) },
                    lists = listsResult.getOrDefault(it.lists),
                    listsError = listsResult.exceptionOrNull()?.let { error -> message(error as? Exception ?: Exception(error.message)) },
                    guides = guidesResult.getOrDefault(it.guides),
                    guidesError = guidesResult.exceptionOrNull()?.let { error -> message(error as? Exception ?: Exception(error.message)) },
                )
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
            stateFlow.update { it.copy(error = localized("loc_hospitalbagviewmodel_miktar_negatif_olamaz")) }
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

    override fun selectPage(page: HospitalBagPage) {
        stateFlow.update { it.copy(page = page, notice = null) }
    }

    override fun openList(code: String) {
        viewModelScope.launch {
            stateFlow.update { it.copy(savingKey = code, listsError = null) }
            try {
                stateFlow.update { it.copy(savingKey = null, openList = bags.list(code)) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, listsError = message(error)) }
            }
        }
    }

    override fun closeList() {
        stateFlow.update { it.copy(openList = null) }
    }

    override fun applyList(code: String, itemIds: List<String>?) {
        viewModelScope.launch {
            val previous = stateFlow.value.bag
            stateFlow.update { it.copy(savingKey = code, listsError = null, notice = null) }
            try {
                val result = bags.applyList(code, itemIds)
                stateFlow.update {
                    it.copy(
                        savingKey = null,
                        bag = result.bag,
                        openList = null,
                        notice = localized("loc_hospitalbagviewmodel_urun_eklendi_urun_zaten_cantandaydi", result.added, result.alreadyPresent),
                    )
                }
            } catch (error: Exception) {
                stateFlow.update { it.copy(savingKey = null, bag = previous, listsError = message(error)) }
            }
        }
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
        if (error is ApiException) error.message ?: localized("loc_networkcall_islem_tamamlanamadi") else localized("loc_networkcall_islem_tamamlanamadi")
}
