package com.yonababy.app.feature.daily.presentation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.page.ReadingsScreen
import com.yonababy.app.feature.daily.viewmodel.DailyViewModel

@Composable
fun ReadingsRoute(items: List<DailyItem>, notice: String?) {
    val daily: DailyViewModel = hiltViewModel()
    ReadingsScreen(items, notice, daily::openListedReading)
}
