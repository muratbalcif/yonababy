package com.yonababy.app.feature.dhikr.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.dhikr.page.DhikrScreen
import com.yonababy.app.feature.dhikr.viewmodel.DhikrViewModel

@Composable
fun DhikrRoute(userId: String, onBack: () -> Unit) {
    val model: DhikrViewModel = hiltViewModel()
    val saved by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(userId) { model.bind(userId) }
    DhikrScreen(
        saved = saved,
        onBack = onBack,
        onTap = model::tap,
        onTarget = model::target,
        onAgain = model::again,
        onHaptic = model::haptic,
        onChoose = model::choose,
        onUseCustom = model::useCustom,
        onSaveCustom = model::saveCustom,
        onCreatedId = { model.state.value.customs.firstOrNull()?.id.orEmpty() },
        onDeleteCustom = model::deleteCustom,
        onReset = model::reset,
    )
}
