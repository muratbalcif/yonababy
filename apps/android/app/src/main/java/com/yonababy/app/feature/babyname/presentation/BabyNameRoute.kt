package com.yonababy.app.feature.babyname.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.babyname.page.BabyNameScreen
import com.yonababy.app.feature.babyname.viewmodel.BabyNameViewModel
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel

@Composable
fun BabyNameRoute(
    currentName: String?,
    onLeave: () -> Unit,
) {
    val model: BabyNameViewModel = hiltViewModel()
    val pregnancy: PregnancyViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(currentName) { model.open(currentName) }
    BabyNameScreen(state, model, onLeave, pregnancy::applyBabyName)
}
