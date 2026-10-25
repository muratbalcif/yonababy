package com.yonababy.app.feature.daily.presentation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.page.DailyContentListScreen
import com.yonababy.app.feature.daily.viewmodel.DailyViewModel

@Composable
fun ReadingsRoute(items: List<DailyItem>, date: String?, notice: String?, onBack: () -> Unit) {
    val daily: DailyViewModel = hiltViewModel()
    DailyContentListScreen(items, date, notice, onBack, daily::openListedReading, daily::loadForHome)
}
