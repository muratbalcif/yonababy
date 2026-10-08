package com.yonababy.app.feature.pregnancy.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.pregnancy.components.WeekDetail
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState
import com.yonababy.app.ui.Page

@Composable
fun PregnancyScreen(
    state: PregnancyUiState,
    onBack: () -> Unit,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState())) {
        WeekDetail(state, onBack, onAction, onEffect)
        BannerAd()
    }
}
