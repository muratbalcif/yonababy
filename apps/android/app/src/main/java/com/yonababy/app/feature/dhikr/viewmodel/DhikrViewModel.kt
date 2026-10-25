package com.yonababy.app.feature.dhikr.viewmodel

import androidx.lifecycle.ViewModel
import com.yonababy.app.feature.dhikr.model.DhikrSaved
import com.yonababy.app.feature.dhikr.model.againDhikr
import com.yonababy.app.feature.dhikr.model.chooseDhikr
import com.yonababy.app.feature.dhikr.model.createCustomDhikr
import com.yonababy.app.feature.dhikr.model.decodeDhikr
import com.yonababy.app.feature.dhikr.model.deleteCustomDhikr
import com.yonababy.app.feature.dhikr.model.encodeDhikr
import com.yonababy.app.feature.dhikr.model.exportDhikrClock
import com.yonababy.app.feature.dhikr.model.freshDhikr
import com.yonababy.app.feature.dhikr.model.hapticDhikr
import com.yonababy.app.feature.dhikr.model.resetDhikr
import com.yonababy.app.feature.dhikr.model.retargetDhikr
import com.yonababy.app.feature.dhikr.model.tickDhikr
import com.yonababy.app.feature.dhikr.model.updateCustomDhikr
import com.yonababy.app.feature.dhikr.model.useCustomDhikr
import com.yonababy.app.feature.watch.DhikrInbox
import com.yonababy.app.feature.watch.DhikrSync
import com.yonababy.app.feature.watch.NoDhikrSync
import com.yonababy.core.watchface.DhikrClockCodec
import java.util.UUID
import com.yonababy.app.analytics.Analytics
import com.yonababy.app.analytics.AnalyticsEvent
import com.yonababy.app.analytics.NoOpAnalytics
import com.yonababy.app.feature.dhikr.domain.repository.DhikrRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class DhikrViewModel @Inject constructor(
    private val store: DhikrRepository,
    private val analytics: Analytics = NoOpAnalytics,
    private val sync: DhikrSync = NoDhikrSync,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(freshDhikr(System.currentTimeMillis()))
    val state: StateFlow<DhikrSaved> = stateFlow
    private var userId = ""

    init {
        viewModelScope.launch {
            DhikrInbox.updates.collect { (id, raw) ->
                if (id != userId || id.isBlank()) return@collect
                val next = decodeDhikr(raw, System.currentTimeMillis())
                if (next != stateFlow.value) stateFlow.value = next
            }
        }
    }

    fun bind(userId: String) {
        if (userId.isBlank() || userId == this.userId) {
            return
        }
        this.userId = userId
        stateFlow.value = decodeDhikr(store.read(userId), System.currentTimeMillis())
    }

    fun tap() {
        val before = stateFlow.value.session
        update { tickDhikr(it, istanbulDay(), System.currentTimeMillis()) }
        val after = stateFlow.value.session
        if (before.count == 0 && after.count > 0) {
            analytics.track(AnalyticsEvent.DhikrSessionStarted)
        }
        if (!before.completed && after.completed) {
            analytics.track(AnalyticsEvent.DhikrSessionCompleted)
        }
    }

    fun choose(name: String) = update { chooseDhikr(it, name, System.currentTimeMillis()) }

    fun useCustom(id: String) = update { useCustomDhikr(it, id, System.currentTimeMillis()) }

    fun target(value: Int) = update { retargetDhikr(it, value) }

    fun saveCustom(name: String, target: Int, id: String? = null): String? {
        val now = System.currentTimeMillis()
        val (next, error) = if (id == null) {
            createCustomDhikr(stateFlow.value, name, target, now, UUID.randomUUID().toString())
        } else {
            updateCustomDhikr(stateFlow.value, id, name, target, now)
        }
        if (error != null) {
            return error
        }
        persist(next)
        return null
    }

    fun deleteCustom(id: String) = update { deleteCustomDhikr(it, id) }

    fun reset() = update { resetDhikr(it, System.currentTimeMillis()) }

    fun again() = update { againDhikr(it, System.currentTimeMillis()) }

    fun haptic(enabled: Boolean) = update { hapticDhikr(it, enabled) }

    private fun update(change: (DhikrSaved) -> DhikrSaved) {
        val base = if (userId.isBlank()) stateFlow.value else decodeDhikr(store.read(userId), System.currentTimeMillis())
        val next = change(base)
        if (next == stateFlow.value && next == base) {
            return
        }
        persist(next)
    }

    private fun persist(next: DhikrSaved) {
        stateFlow.value = next
        if (userId.isNotBlank()) {
            store.write(userId, encodeDhikr(next))
            sync.publish(DhikrClockCodec.encode(exportDhikrClock(userId, next, System.currentTimeMillis())))
        }
    }
}

private fun istanbulDay(): String = LocalDate.now(ZoneId.of("Europe/Istanbul")).toString()
