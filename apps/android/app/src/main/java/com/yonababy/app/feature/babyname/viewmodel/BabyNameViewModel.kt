package com.yonababy.app.feature.babyname.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.babyname.domain.repository.BabyNameRepository
import com.yonababy.app.feature.babyname.model.BabyNameQuery
import com.yonababy.app.feature.babyname.model.toggleBabyTrait
import com.yonababy.app.feature.babyname.presentation.BabyNameActions
import com.yonababy.app.feature.babyname.state.BabyNameUi
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

private const val SEARCH_PAUSE_MS = 350L

@HiltViewModel
class BabyNameViewModel @Inject constructor(
    private val names: BabyNameRepository,
) : ViewModel(), BabyNameActions {
    private val stateFlow = MutableStateFlow(BabyNameUi())
    val state: StateFlow<BabyNameUi> = stateFlow
    private var seed = ""
    private var generation = 0
    private var listJob: Job? = null

    fun open(currentName: String?) {
        seed = UUID.randomUUID().toString().replace("-", "").take(16)
        stateFlow.update { BabyNameUi(currentName = currentName?.trim()?.ifEmpty { null }, traits = it.traits) }
        loadTraits()
        load(reset = true)
    }

    override fun showFavorites(value: Boolean) {
        if (stateFlow.value.favorites == value) return
        stateFlow.update { it.copy(favorites = value) }
        load(reset = true)
    }

    override fun search(value: String) {
        stateFlow.update { it.copy(search = value.take(40)) }
        load(reset = true, pause = SEARCH_PAUSE_MS)
    }

    override fun gender(value: String) {
        if (stateFlow.value.gender == value) return
        stateFlow.update { it.copy(gender = value) }
        load(reset = true)
    }

    override fun toggle(key: String) {
        val next = toggleBabyTrait(stateFlow.value.selected, key) ?: return
        stateFlow.update { it.copy(selected = next) }
        load(reset = true)
    }

    override fun more() {
        val current = stateFlow.value
        if (!current.hasMore || current.loading || current.loadingMore) return
        load(reset = false)
    }

    override fun retry() {
        loadTraits()
        load(reset = stateFlow.value.names.isEmpty())
    }

    override fun openDetail(id: String) = stateFlow.update { it.copy(detailId = id, error = null) }

    override fun closeDetail() = stateFlow.update { it.copy(detailId = null, error = null) }

    override fun favorite(id: String, favorite: Boolean) {
        viewModelScope.launch {
            try {
                names.favoriteBabyName(id, favorite)
                stateFlow.update { state ->
                    state.copy(error = null, names = state.names.map { if (it.id == id) it.copy(favorited = favorite) else it })
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    override fun choose(name: String, onSaved: (PregnancySnapshot) -> Unit) {
        if (stateFlow.value.saving) return
        stateFlow.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                val profile = names.saveBabyName(name)
                stateFlow.update { it.copy(saving = false, currentName = profile.babyName, detailId = null) }
                onSaved(profile)
            } catch (error: ApiException) {
                stateFlow.update { it.copy(saving = false, error = error.message) }
            }
        }
    }

    private fun loadTraits() {
        if (stateFlow.value.traits.isNotEmpty()) return
        viewModelScope.launch {
            try {
                val traits = names.babyNameTraits()
                stateFlow.update { it.copy(traits = traits) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    /** Filtre değişince eski istek düşer; geç gelen yanıt yeni listeyi ezmez. */
    private fun load(reset: Boolean, pause: Long = 0) {
        val ticket = ++generation
        listJob?.cancel()
        stateFlow.update {
            if (reset) {
                it.copy(loading = true, loadingMore = false, error = null, names = emptyList(), cursor = null, hasMore = false, detailId = null)
            } else {
                it.copy(loadingMore = true, error = null)
            }
        }
        listJob = viewModelScope.launch {
            if (pause > 0) delay(pause)
            val current = stateFlow.value
            val query = if (current.favorites) {
                BabyNameQuery(seed, favorites = true)
            } else {
                BabyNameQuery(seed, current.gender, current.selected, current.search)
            }
            try {
                val page = names.babyNames(query, current.cursor)
                if (ticket != generation) return@launch
                stateFlow.update {
                    it.copy(
                        loading = false,
                        loadingMore = false,
                        names = (it.names + page.items).distinctBy { card -> card.id },
                        cursor = page.nextCursor,
                        hasMore = page.hasMore,
                    )
                }
            } catch (error: ApiException) {
                if (ticket == generation) stateFlow.update { it.copy(loading = false, loadingMore = false, error = error.message) }
            }
        }
    }
}
