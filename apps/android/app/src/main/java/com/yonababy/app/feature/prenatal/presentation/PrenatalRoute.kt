package com.yonababy.app.feature.prenatal.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.prenatal.page.PrenatalScreen
import com.yonababy.app.feature.prenatal.viewmodel.PrenatalViewModel

@Composable
fun PrenatalRoute(onBack: () -> Unit, onOpenGuide: (String) -> Unit = {}) {
    val model: PrenatalViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { model.load() }
    PrenatalScreen(state, model, onBack, onOpenGuide)
}
