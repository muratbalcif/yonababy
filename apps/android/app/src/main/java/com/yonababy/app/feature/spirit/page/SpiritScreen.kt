package com.yonababy.app.feature.spirit.page

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.spirit.presentation.SpiritActions
import com.yonababy.app.feature.spirit.state.SpiritUi
import com.yonababy.app.navigation.PageTrail

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

import com.yonababy.app.feature.spirit.model.SpiritPalette
import com.yonababy.app.feature.spirit.model.SpiritReading

import com.yonababy.app.ui.*
import com.yonababy.app.feature.dhikr.model.DhikrSession
import com.yonababy.core.designsystem.color.HomeBackground
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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

private val lightPalette = SpiritPalette(HomeBackground, White, HomeText, HomeTextSecondary, HomePrimary)
private val darkPalette = SpiritPalette(TextPrimary, DeepFuchsia, White, White.copy(alpha = 0.72f), FuchsiaWash)

@Composable
fun SpiritScreen(
    catalog: SpiritUi,
    actions: SpiritActions,
    enabled: Boolean,
    week: Int?,
    day: Int?,
    onBack: () -> Unit,
    onCounter: () -> Unit,
    onHospitalBag: () -> Unit = {},
    born: Boolean = false,
    unread: Int = 0,
    session: DhikrSession? = null,
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
) {
    val library = spiritLibrary(enabled)
    var page by rememberSaveable { mutableStateOf("hub") }
    var behind by rememberSaveable { mutableStateOf("") }
    fun show(next: PageTrail) {
        page = next.page
        behind = next.behind
    }
    LaunchedEffect(catalog.start) {
        if (catalog.start.isNotBlank()) {
            show(PageTrail(page, behind).replace(catalog.start))
            actions.consumeStart()
        }
    }
    LaunchedEffect(page) {
        if (page.startsWith("item:")) {
            actions.openItem(page.removePrefix("item:"))
        }
    }
    fun stepBack() {
        val popped = PageTrail(page, behind).pop()
        if (popped != null) show(popped) else onBack()
    }
    BackHandler { stepBack() }
    val pages = rememberSaveableStateHolder()
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var theme by rememberSaveable { mutableStateOf("light") }
    var showArabic by rememberSaveable { mutableStateOf(true) }
    var keepAwake by rememberSaveable { mutableStateOf(false) }
    var dhikrCount by rememberSaveable { mutableIntStateOf(0) }
    var favoriteFilter by rememberSaveable { mutableStateOf(localized("common_all")) }
    val reading = SpiritReading(scale, theme, showArabic, keepAwake)
    val palette = if (useDarkSpirit(theme)) darkPalette else lightPalette
    KeepAwake(keepAwake)
    Box(Modifier.fillMaxSize()) {
        if (library.closed) {
            SpiritClosed(palette, reading.scale, ::stepBack)
        } else {
            pages.SaveableStateProvider(page) {
            if (page == "birth") {
                BirthPreparationPage(
                    journey = catalog.birth,
                    loading = catalog.birthLoading,
                    error = catalog.birthError,
                    onLoad = actions::loadBirth,
                    onOpen = { show(PageTrail(page, behind).open(it)) },
                    onBack = ::stepBack,
                    onHospitalBag = onHospitalBag,
                )
            } else SpiritPages(
                page = page,
                library = library,
                items = catalog.items,
                daily = catalog.daily,
                journey = catalog.journey,
                opened = catalog.opened,
                favorites = catalog.favorites,
                history = catalog.history,
                onFavorite = actions::toggleFavorite,
                error = catalog.error,
                loading = catalog.loading,
                themes = catalog.themes,
                week = week,
                day = day,
                born = born,
                unread = unread,
                session = session,
                onNotifications = onNotifications,
                onProfile = onProfile,
                reading = reading,
                palette = palette,
                dhikrCount = dhikrCount,
                favoriteFilter = favoriteFilter,
                onPage = { show(PageTrail(page, behind).open(it)) },
                onBack = ::stepBack,
                onCount = { dhikrCount = it },
                onFilter = { favoriteFilter = it },
                onScale = { scale = it },
                onTheme = { theme = it },
                onArabic = { showArabic = it },
                onAwake = { keepAwake = it },
                onCounter = onCounter,
                refreshing = catalog.refreshing,
                refreshNotice = catalog.refreshNotice,
                onRefresh = actions::refreshMoment,
                done = catalog.done,
                onDone = actions::markStep,
                themeSlug = catalog.themeSlug,
                themeSaving = catalog.themeSaving,
                onSelectTheme = actions::selectTheme,
                onRetry = actions::reload,
            )
            }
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
