package com.yonababy.app.feature.guide.viewmodel

import com.yonababy.core.watchface.localization.localized

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.feature.guide.domain.repository.GuideRepository
import com.yonababy.app.feature.guide.state.GuideUi
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.guide.model.shouldLoadSuggested
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

interface GuideActions {
    fun setQuery(value: String)
    fun search()
    fun selectCategory(slug: String?)
    fun showSaved()
    fun loadMore()
    fun open(slug: String)
    fun closeArticle()
    fun toggleSave()
}

@HiltViewModel
class GuideViewModel @Inject constructor(
    private val guides: GuideRepository,
) : ViewModel(), GuideActions {
    private val stateFlow = MutableStateFlow(GuideUi())
    val state: StateFlow<GuideUi> = stateFlow
    private var pageJob: Job? = null
    private var suggestedJob: Job? = null

    fun ensureSuggested(userId: String) {
        val current = stateFlow.value
        if (!shouldLoadSuggested(userId, current.suggestedUserId, current.suggestedReady)) return
        val switched = current.suggestedUserId != null && current.suggestedUserId != userId
        if (switched) {
            suggestedJob?.cancel()
            stateFlow.update {
                it.copy(suggested = emptyList(), notice = "", suggestedReady = false, suggestedUserId = userId, article = null)
            }
        } else if (suggestedJob?.isActive == true) {
            return
        }
        stateFlow.update { it.copy(suggestedUserId = userId) }
        suggestedJob = viewModelScope.launch {
            val suggested = runCatching { guides.suggested() }.getOrNull() ?: return@launch
            if (stateFlow.value.suggestedUserId != userId) return@launch
            stateFlow.update {
                it.copy(
                    suggested = suggested.items,
                    notice = suggested.noticeTr,
                    suggestedReady = true,
                    suggestedUserId = userId,
                )
            }
        }
    }

    fun load(slug: String? = null) {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            val categories = runCatching { guides.categories() }.getOrDefault(emptyList())
            val suggested = runCatching { guides.suggested() }.getOrNull()
            stateFlow.update {
                it.copy(
                    categories = categories,
                    suggested = suggested?.items ?: it.suggested,
                    notice = suggested?.noticeTr ?: it.notice,
                    suggestedReady = suggested != null || it.suggestedReady,
                )
            }
            refresh(reset = true)
            if (!slug.isNullOrBlank()) {
                open(slug)
            }
        }
    }

    override fun setQuery(value: String) {
        stateFlow.update { it.copy(query = value.take(80)) }
    }

    override fun search() = refresh(reset = true)

    override fun selectCategory(slug: String?) {
        stateFlow.update { it.copy(category = if (it.category == slug) null else slug, savedOnly = false) }
        refresh(reset = true)
    }

    override fun showSaved() {
        stateFlow.update { it.copy(savedOnly = !it.savedOnly, category = null) }
        refresh(reset = true)
    }

    override fun loadMore() {
        val offset = stateFlow.value.nextOffset ?: return
        refresh(reset = false, offset = offset)
    }

    override fun open(slug: String) {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null, offline = false) }
            try {
                val article = guides.detail(slug)
                stateFlow.update { it.copy(loading = false, article = article, offline = false) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(loading = false, error = error.message ?: localized("loc_guideviewmodel_yazi_acilamadi")) }
            }
        }
    }

    override fun closeArticle() {
        stateFlow.update { it.copy(article = null, offline = false) }
    }

    override fun toggleSave() {
        val article = stateFlow.value.article ?: return
        viewModelScope.launch {
            try {
                val next = guides.setSaved(article.slug, !article.saved)
                stateFlow.update { current ->
                    current.copy(
                        article = next,
                        items = current.items.map { if (it.slug == next.slug) it.copy(saved = next.saved) else it },
                        suggested = current.suggested.map { if (it.slug == next.slug) it.copy(saved = next.saved) else it },
                    )
                }
            } catch (error: Exception) {
                stateFlow.update { it.copy(error = error.message ?: localized("loc_guideviewmodel_kayit_guncellenemedi")) }
            }
        }
    }

    fun toggleSuggested(slug: String) {
        val card = stateFlow.value.suggested.firstOrNull { it.slug == slug } ?: return
        viewModelScope.launch {
            try {
                val next = guides.setSaved(slug, !card.saved)
                stateFlow.update { current ->
                    fun mark(items: List<GuideCard>) = items.map { if (it.slug == slug) it.copy(saved = next.saved) else it }
                    current.copy(items = mark(current.items), suggested = mark(current.suggested))
                }
            } catch (error: Exception) {
                stateFlow.update { it.copy(error = error.message ?: localized("loc_guideviewmodel_kayit_guncellenemedi")) }
            }
        }
    }

    private fun refresh(reset: Boolean, offset: Int = 0) {
        val snapshot = stateFlow.value
        pageJob?.cancel()
        pageJob = viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val page = guides.page(
                    snapshot.category,
                    snapshot.query.trim().ifBlank { null },
                    snapshot.savedOnly,
                    offset,
                )
                stateFlow.update {
                    it.copy(
                        loading = false,
                        items = if (reset) page.items else it.items + page.items,
                        nextOffset = page.nextOffset,
                    )
                }
            } catch (error: Exception) {
                stateFlow.update { it.copy(loading = false, error = error.message ?: localized("loc_guideviewmodel_liste_acilamadi")) }
            }
        }
    }
}
