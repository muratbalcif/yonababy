package com.yonababy.app.session

import com.yonababy.app.state.UiState
import com.yonababy.app.ui.Route
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface ShellSignal {
    data object ArriveHome : ShellSignal
    data object OpenPregnancy : ShellSignal
    data class ShowWeek(val week: Int, val force: Boolean) : ShellSignal
    data class RefreshDaily(val focusId: String? = null) : ShellSignal
    data class RequestDaily(val id: String?) : ShellSignal
}

@Singleton
class ShellState @Inject constructor() {
    val flow = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = flow
    var pendingDaily: Boolean = false
    var pendingDailyId: String? = null
    var dailyBack: Route? = null
    @Volatile var homeGate: CompletableDeferred<Boolean>? = null

    private val signalsFlow = MutableSharedFlow<ShellSignal>(extraBufferCapacity = 16)
    val signals: SharedFlow<ShellSignal> = signalsFlow

    fun signal(value: ShellSignal) {
        signalsFlow.tryEmit(value)
    }
}
