package com.yonababy.app.feature.spirit.page

import com.yonababy.app.feature.spirit.viewmodel.SpiritViewModel

import com.yonababy.app.feature.spirit.model.SpiritPalette
import com.yonababy.app.feature.spirit.model.SpiritReading

import com.yonababy.app.ui.*
import com.yonababy.core.designsystem.color.SpiritInk
import com.yonababy.core.designsystem.color.SpiritMuted
import com.yonababy.core.designsystem.color.SpiritRose
import com.yonababy.core.designsystem.color.SpiritSurface

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import com.yonababy.app.feature.spirit.model.SpiritLibrary
import com.yonababy.app.feature.spirit.model.SpiritPlace
import com.yonababy.app.feature.spirit.model.spiritLibrary

private val lightPalette = SpiritPalette(White, SpiritSurface, SpiritInk, SpiritMuted, SpiritRose)
private val darkPalette = SpiritPalette(TextPrimary, DeepFuchsia, White, SoftRose, FuchsiaWash)

@Composable
fun SpiritScreen(
    model: SpiritViewModel,
    enabled: Boolean,
    week: Int?,
    day: Int?,
    journalOpen: Boolean,
    onBack: () -> Unit,
    onJournal: () -> Unit,
) {
    val catalog by model.state.collectAsState()
    LaunchedEffect(enabled) { model.open(enabled) }
    val library = spiritLibrary(enabled)
    var page by rememberSaveable { mutableStateOf("hub") }
    LaunchedEffect(catalog.start) {
        if (catalog.start.isNotBlank()) {
            page = catalog.start
            model.consumeStart()
        }
    }
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var theme by rememberSaveable { mutableStateOf("light") }
    var showArabic by rememberSaveable { mutableStateOf(true) }
    var keepAwake by rememberSaveable { mutableStateOf(false) }
    var dhikrCount by rememberSaveable { mutableIntStateOf(0) }
    var favoriteFilter by rememberSaveable { mutableStateOf("Tümü") }
    val reading = SpiritReading(scale, theme, showArabic, keepAwake)
    val palette = if (useDarkSpirit(theme)) darkPalette else lightPalette
    KeepAwake(keepAwake)
    Box(Modifier.fillMaxSize()) {
        if (library.closed) {
            SpiritClosed(palette, reading.scale, onBack)
        } else {
            SpiritPages(
                page = page,
                library = library,
                items = catalog.items,
                daily = catalog.daily,
                journey = catalog.journey,
                favorites = catalog.favorites,
                history = catalog.history,
                onFavorite = model::toggleFavorite,
                error = catalog.error,
                loading = catalog.loading,
                themes = catalog.themes,
                week = week,
                day = day,
                journalOpen = journalOpen,
                reading = reading,
                palette = palette,
                dhikrCount = dhikrCount,
                favoriteFilter = favoriteFilter,
                onPage = { page = it },
                onBack = onBack,
                onCount = { dhikrCount = it },
                onFilter = { favoriteFilter = it },
                onScale = { scale = it },
                onTheme = { theme = it },
                onArabic = { showArabic = it },
                onAwake = { keepAwake = it },
                onSaveNote = model::saveBabyNote,
                onJournal = onJournal,
                themeSlug = catalog.themeSlug,
                themeSaving = catalog.themeSaving,
                noteSaving = catalog.noteSaving,
                onSelectTheme = model::selectTheme,
            )
        }
    }
}

@Composable
private fun KeepAwake(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        val previous = view.keepScreenOn
        if (enabled) {
            view.keepScreenOn = true
        }
        onDispose {
            if (enabled) {
                view.keepScreenOn = previous
            }
        }
    }
}

@Composable
private fun useDarkSpirit(theme: String): Boolean {
    val systemDark = isSystemInDarkTheme()
    return theme == "dark" || (theme == "system" && systemDark)
}

internal fun placeFor(library: SpiritLibrary, page: String): SpiritPlace? {
    val id = page.removePrefix("place:")
    return (library.hub + library.categories).firstOrNull { it.id == id }
}
