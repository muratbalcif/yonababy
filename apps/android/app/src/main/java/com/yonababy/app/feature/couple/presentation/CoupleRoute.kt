package com.yonababy.app.feature.couple.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.couple.page.CoupleScreen
import com.yonababy.app.feature.couple.viewmodel.CoupleViewModel
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel

@Composable
fun CoupleRoute(
    userId: String,
    onRegister: () -> Unit,
    onSpirit: () -> Unit,
) {
    val model: CoupleViewModel = hiltViewModel()
    val pregnancy: PregnancyViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(userId) { model.load() }
    CoupleScreen(state, model, userId, onRegister, pregnancy::changeWeek, onSpirit)
}
