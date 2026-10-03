package com.yonababy.app.ui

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
import com.yonababy.app.spirit.SpiritLibrary
import com.yonababy.app.spirit.SpiritPlace
import com.yonababy.app.spirit.spiritLibrary

data class SpiritReading(
    val scale: Float,
    val theme: String,
    val showArabic: Boolean,
    val keepAwake: Boolean,
)

data class SpiritPalette(
    val background: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
)

private val lightPalette = SpiritPalette(WarmSand, White, TextPrimary, TextSecondary, Fuchsia)
private val darkPalette = SpiritPalette(TextPrimary, DeepFuchsia, White, SoftRose, FuchsiaWash)

@Composable
fun SpiritScreen(
    model: SpiritViewModel,
    enabled: Boolean,
    week: Int?,
    onBack: () -> Unit,
) {
    val catalog by model.state.collectAsState()
    LaunchedEffect(enabled) { model.open(enabled) }
    val library = spiritLibrary(enabled)
    var page by rememberSaveable { mutableStateOf("hub") }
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
                favorites = catalog.favorites,
                history = catalog.history,
                onFavorite = model::toggleFavorite,
                error = catalog.error,
                week = week,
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
