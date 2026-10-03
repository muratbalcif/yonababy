package com.yonababy.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import com.yonababy.app.spirit.SpiritItem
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

private val lightPalette = SpiritPalette(Cream, Color.White, Ink, MutedInk, Spiritual)
private val darkPalette = SpiritPalette(Color(0xFF241C22), Color(0xFF3A3140), Cream, Color(0xFFD9C9C4), Color(0xFFE7D3EA))

@Composable
fun SpiritScreen(
    enabled: Boolean,
    week: Int?,
    items: List<SpiritItem>,
    daily: SpiritItem?,
    favorites: List<SpiritItem>,
    history: List<SpiritItem>,
    onFavorite: (String) -> Unit,
    onBack: () -> Unit,
) {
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
                items = items,
                daily = daily,
                favorites = favorites,
                history = history,
                onFavorite = onFavorite,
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
