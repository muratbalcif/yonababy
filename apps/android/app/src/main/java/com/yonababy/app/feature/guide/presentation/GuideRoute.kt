package com.yonababy.app.feature.guide.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.guide.page.GuideScreen
import com.yonababy.app.feature.guide.viewmodel.GuideViewModel

@Composable
fun GuideRoute(slug: String?, onBack: () -> Unit) {
    val model: GuideViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    BackHandler(enabled = state.article != null) { model.closeArticle() }
    LaunchedEffect(slug) { model.load(slug) }
    GuideScreen(state, model, onBack)
}
