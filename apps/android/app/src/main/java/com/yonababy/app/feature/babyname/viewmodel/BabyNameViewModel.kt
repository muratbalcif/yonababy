package com.yonababy.app.feature.babyname.viewmodel

import com.yonababy.core.watchface.localization.localized

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.babyname.model.toggleBabyTrait
import com.yonababy.app.feature.babyname.state.BabyNameUi
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.babyname.domain.repository.BabyNameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class BabyNameViewModel @Inject constructor(
    private val names: BabyNameRepository,
) : ViewModel(), com.yonababy.app.feature.babyname.presentation.BabyNameActions {
    private val stateFlow = MutableStateFlow(BabyNameUi())
    val state: StateFlow<BabyNameUi> = stateFlow
    private var saved: PregnancySnapshot? = null

    fun open(currentName: String?) {
        val name = currentName?.trim()?.takeIf { it.isNotEmpty() }
        stateFlow.update {
            it.copy(step = "intro", currentName = name, chosen = null, error = null, notice = null, loading = it.traits.isEmpty())
        }
        if (stateFlow.value.traits.isNotEmpty()) return
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val traits = names.babyNameTraits()
                stateFlow.update { it.copy(loading = false, traits = traits) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    override fun type(value: String) = stateFlow.update { it.copy(typed = value, error = null) }

    override fun gender(value: String) = stateFlow.update { it.copy(gender = value) }

    override fun toggle(key: String) {
        val next = toggleBabyTrait(stateFlow.value.selected, key) ?: return
        stateFlow.update { it.copy(selected = next, notice = if (next.size >= 3) null else it.notice) }
    }

    override fun discover() {
        if (stateFlow.value.selected.isEmpty()) {
            stateFlow.update { it.copy(notice = localized("loc_babynameviewmodel_en_az_bir_ozellik_sec")) }
            return
        }
        val seed = UUID.randomUUID().toString().replace("-", "").take(16)
        stateFlow.update { it.copy(step = "results", seed = seed, names = emptyList(), cursor = null, hasMore = false, error = null) }
        load(reset = true)
    }

    override fun more() {
        if (!stateFlow.value.hasMore || stateFlow.value.loadingMore) return
        load(reset = false)
    }

    override fun traitsStep() = stateFlow.update { it.copy(step = "traits", error = null, notice = null) }

    override fun backStep(): Boolean {
        val step = stateFlow.value.step
        val previous = when (step) {
            "chosen" -> "results"
            "results" -> "traits"
            "traits" -> "intro"
            else -> return false
        }
        stateFlow.update { it.copy(step = previous, error = null, notice = null) }
        return true
    }

    override fun favorite(id: String, favorite: Boolean) {
        viewModelScope.launch {
            try {
                names.favoriteBabyName(id, favorite)
                stateFlow.update { state ->
                    state.copy(names = state.names.map { if (it.id == id) it.copy(favorited = favorite) else it })
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    override fun choose(name: String) {
        viewModelScope.launch { save(name) }
    }

    override fun saveTyped() {
        viewModelScope.launch { save(stateFlow.value.typed) }
    }

    override fun finish(onDone: (PregnancySnapshot) -> Unit) {
        saved?.let(onDone)
    }

    private fun load(reset: Boolean) {
        val current = stateFlow.value
        viewModelScope.launch {
            stateFlow.update { if (reset) it.copy(loading = true, error = null) else it.copy(loadingMore = true, error = null) }
            try {
                val page = names.babyNames(
                    seed = current.seed,
                    gender = current.gender,
                    traits = current.selected,
                    cursor = if (reset) null else current.cursor,
                )
                stateFlow.update {
                    it.copy(
                        loading = false,
                        loadingMore = false,
                        names = if (reset) page.items else it.names + page.items,
                        cursor = page.nextCursor,
                        hasMore = page.hasMore,
                    )
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, loadingMore = false, error = error.message) }
            }
        }
    }

    private suspend fun save(raw: String) {
        stateFlow.update { it.copy(loading = true, error = null) }
        try {
            val profile = names.saveBabyName(raw)
            saved = profile
            stateFlow.update {
                it.copy(loading = false, step = "chosen", chosen = profile.babyName, currentName = profile.babyName)
            }
        } catch (error: ApiException) {
            stateFlow.update { it.copy(loading = false, error = error.message) }
        }
    }
}
