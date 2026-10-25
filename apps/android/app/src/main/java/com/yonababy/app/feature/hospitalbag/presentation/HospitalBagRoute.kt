package com.yonababy.app.feature.hospitalbag.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.hospitalbag.page.HospitalBagScreen
import com.yonababy.app.feature.hospitalbag.viewmodel.HospitalBagViewModel

@Composable
fun HospitalBagRoute(onBack: () -> Unit, onOpenGuide: () -> Unit = {}) {
    val model: HospitalBagViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { model.load() }
    HospitalBagScreen(state, model, onBack, onOpenGuide)
}
