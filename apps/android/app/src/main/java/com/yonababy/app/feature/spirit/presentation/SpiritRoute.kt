package com.yonababy.app.feature.spirit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.dhikr.viewmodel.DhikrViewModel
import com.yonababy.app.feature.home.viewmodel.HomeViewModel
import com.yonababy.app.feature.pregnancy.model.millisUntilNextIstanbulDay
import com.yonababy.app.feature.spirit.page.SpiritScreen
import com.yonababy.app.feature.spirit.viewmodel.SpiritViewModel
import com.yonababy.app.navigation.LaunchInbox
import kotlinx.coroutines.delay

@Composable
fun SpiritRoute(
    enabled: Boolean,
    userId: String,
    week: Int?,
    day: Int?,
    onBack: () -> Unit,
    onCounter: () -> Unit,
    onHospitalBag: () -> Unit = {},
    born: Boolean = false,
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
) {
    val model: SpiritViewModel = hiltViewModel()
    val catalog by model.state.collectAsStateWithLifecycle()
    val home: HomeViewModel = hiltViewModel()
    val dash by home.state.collectAsStateWithLifecycle()
    val counter: DhikrViewModel = hiltViewModel()
    val dhikr by counter.state.collectAsStateWithLifecycle()
    val tick by LaunchInbox.ticks.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(userId) {
        counter.bind(userId)
        if (userId.isNotBlank()) home.loadUnread()
    }
    LaunchedEffect(enabled, userId) {
        model.open(enabled, userId)
        while (true) {
            delay(millisUntilNextIstanbulDay())
            model.open(enabled, userId)
        }
    }
    DisposableEffect(lifecycleOwner, enabled, userId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                model.open(enabled, userId)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(tick) {
        val start = LaunchInbox.spiritStart?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        LaunchInbox.spiritStart = null
        model.openAt(start)
    }
    SpiritScreen(
        catalog = catalog,
        actions = model,
        enabled = enabled,
        week = week,
        day = day,
        onBack = onBack,
        onCounter = onCounter,
        onHospitalBag = onHospitalBag,
        born = born,
        unread = dash.unread,
        session = dhikr.session,
        onNotifications = onNotifications,
        onProfile = onProfile,
    )
}
