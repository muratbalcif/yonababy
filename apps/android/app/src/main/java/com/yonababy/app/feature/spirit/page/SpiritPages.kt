@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.yonababy.app.feature.spirit.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall

import com.yonababy.app.feature.spirit.model.SpiritPalette
import com.yonababy.app.feature.spirit.model.SpiritReading

import com.yonababy.app.ui.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritLibrary
import com.yonababy.app.feature.spirit.model.SpiritPlace
import com.yonababy.app.feature.spirit.model.publishedSpiritText
import com.yonababy.app.feature.spirit.model.SpiritTheme
import com.yonababy.app.feature.spirit.model.spiritOfferItems
import com.yonababy.app.feature.spirit.model.unpublishedSpirit
import com.yonababy.core.designsystem.theme.readingScale

@Composable
internal fun SpiritPages(
    page: String,
    library: SpiritLibrary,
    items: List<SpiritItem>,
    daily: SpiritItem?,
    journey: SpiritJourney?,
    opened: SpiritItem? = null,
    favorites: List<SpiritItem>,
    history: List<SpiritItem>,
    onFavorite: (String) -> Unit,
    error: String? = null,
    loading: Boolean = false,
    themes: List<SpiritTheme> = emptyList(),
    week: Int?,
    day: Int?,
    reading: SpiritReading,
    palette: SpiritPalette,
    dhikrCount: Int,
    favoriteFilter: String,
    onPage: (String) -> Unit,
    onBack: () -> Unit,
    onCount: (Int) -> Unit,
    onFilter: (String) -> Unit,
    onScale: (Float) -> Unit,
    onTheme: (String) -> Unit,
    onArabic: (Boolean) -> Unit,
    onAwake: (Boolean) -> Unit,
    onSaveNote: (String) -> Unit,
    onCounter: () -> Unit = {},
    refreshing: Set<String> = emptySet(),
    refreshNotice: String? = null,
    onRefresh: (String) -> Unit = {},
    done: Set<String> = emptySet(),
    onDone: (String) -> Unit = {},
    themeSlug: String?,
    themeSaving: Boolean,
    noteSaving: Boolean,
    onSelectTheme: (String?) -> Unit,
    onRetry: () -> Unit = {},
) {
    val copyCommonBack = stringResource(R.string.common_back)
    val copyChoiceStaysNextDay1 = stringResource(R.string.choice_stays_next_day)
    val scale = reading.scale
    when {
        page == "categories" -> SpiritTabShell("categories", scale, onBack, onPage) {
            SpiritCategories(themes, items, palette, scale, onPage)
        }
        page == "daily" -> SpiritDaily(daily, palette, scale, onBack, onPage)
        page.startsWith("theme:") -> SpiritThemeItems(themes, items, page.removePrefix("theme:"), palette, scale, onBack, onPage)
        page == "favorites" -> SpiritFavorites(
            favorites,
            scale,
            favoriteFilter,
            loading,
            error,
            onFilter,
            onOpen = { onPage("item:$it") },
            onRemove = onFavorite,
            onBack = onBack,
            onExplore = onBack,
            onRetry = onRetry,
        )
        page == "history" -> SpiritHistory(history, palette, scale, onPage, onBack)
        page == "reading" -> SpiritReadingPage(reading, palette, onScale, onTheme, onArabic, onAwake, onBack)
        page == "themes" -> SpiritColumn(palette) {
            SpiritLink(copyCommonBack, palette, onBack)
            Text(stringResource(R.string.loc_spiritpages_tema), style = HeroTitle.readingScale(scale), color = palette.ink)
            Text(copyChoiceStaysNextDay1, style = BodyLarge.readingScale(scale), color = palette.muted)
            SpiritThemePicker(themes, themeSlug, themeSaving, onSelectTheme)
        }
        page == "dhikr" -> SpiritDhikr(
            journey?.dhikr ?: spiritOfferItems(items, week, "zikir").firstOrNull(),
            palette,
            scale,
            dhikrCount,
            onCount,
            onBack,
        )
        page.startsWith("item:") -> SpiritText(
            (listOfNotNull(opened) + items + favorites + history + listOfNotNull(daily, journey?.intention, journey?.prayer, journey?.reading, journey?.reflection, journey?.dhikr)).firstOrNull { it.id == page.removePrefix("item:") },
            favorites.any { it.id == page.removePrefix("item:") },
            reading,
            palette,
            onFavorite,
            onBack,
            { onPage("reading") },
            { onPage("item:$it") },
        )
        page.startsWith("place:") -> SpiritDetail(placeFor(library, page), items, week, reading, palette, onPage, { onPage("reading") }, onBack)
        else -> SpiritJourneyHome(
            journey,
            week,
            day,
            loading,
            error,
            noteSaving,
            onBack,
            onFavorites = { onPage("favorites") },
            onOpen = onPage,
            onThemes = { onPage("themes") },
            onHistory = { onPage("history") },
            onReading = { onPage("reading") },
            onSaveNote = onSaveNote,
            onCounter = onCounter,
            refreshing = refreshing,
            refreshNotice = refreshNotice,
            onRefresh = onRefresh,
            savedIds = favorites.map { it.id }.toSet(),
            done = done,
            onFavorite = onFavorite,
            onDone = onDone,
            onRetry = onRetry,
        )
    }
}

@Composable
internal fun SpiritClosed(palette: SpiritPalette, scale: Float, onBack: () -> Unit) {
    val copyCommonBack = stringResource(R.string.common_back)
    val copySpiritualJourneyLabel1 = stringResource(R.string.spiritual_journey_label)
    val copySpiritualReadingsOff2 = stringResource(R.string.spiritual_readings_off)
    SpiritColumn(palette) {
        SpiritLink(copyCommonBack, palette, onBack)
        Text(copySpiritualJourneyLabel1, style = HeroTitle.readingScale(scale), color = palette.ink)
        Text(copySpiritualReadingsOff2, style = BodyLarge.readingScale(scale), color = palette.ink)
    }
}

@Composable
private fun SpiritCategories(
    themes: List<SpiritTheme>,
    items: List<SpiritItem>,
    palette: SpiritPalette,
    scale: Float,
    onPage: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (themes.isEmpty()) {
            Text(
                stringResource(R.string.there_no_published_category), style = BodyLarge.readingScale(scale),
                color = palette.muted,
            )
        }
        themes.forEach { theme ->
            val count = items.count { it.theme == theme.label }
            val note = if (count == 0) unpublishedSpirit else localized("loc_spiritpages_yayimlanmis_icerik", count)
            SpiritRow(theme.label, note, palette, scale) { onPage("theme:${theme.slug}") }
        }
    }
}

@Composable
private fun SpiritThemeItems(
    themes: List<SpiritTheme>,
    items: List<SpiritItem>,
    slug: String,
    palette: SpiritPalette,
    scale: Float,
    onBack: () -> Unit,
    onPage: (String) -> Unit,
) {
    val copyCommonBack = stringResource(R.string.common_back)
    val copyCategory1 = stringResource(R.string.category)
    val theme = themes.firstOrNull { it.slug == slug }
    val published = items.filter { theme != null && it.theme == theme.label }
    SpiritColumn(palette) {
        SpiritLink(copyCommonBack, palette, onBack)
        Text(theme?.label ?: copyCategory1, style = HeroTitle.readingScale(scale), color = palette.ink)
        if (published.isEmpty()) {
            Text(unpublishedSpirit, style = BodyLarge.readingScale(scale), color = palette.ink)
        }
        published.forEach { item ->
            SpiritRow(item.title, item.summary.ifBlank { localized("loc_spiritpages_kaynakli_metin") }, palette, scale) { onPage("item:${item.id}") }
        }
    }
}

@Composable
private fun SpiritDaily(item: SpiritItem?, palette: SpiritPalette, scale: Float, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val copyCommonBack = stringResource(R.string.common_back)
    val copyDailyReadingList1 = stringResource(R.string.daily_reading_list)
    val copyThereNoPublishedSpiritualAssignmentToday2 = stringResource(R.string.there_no_published_spiritual_assignment_today)
    SpiritColumn(palette) {
        SpiritLink(copyCommonBack, palette, onBack)
        Text(copyDailyReadingList1, style = HeroTitle.readingScale(scale), color = palette.ink)
        if (item == null) {
            Text(copyThereNoPublishedSpiritualAssignmentToday2, style = BodyLarge.readingScale(scale), color = palette.muted)
        } else {
            SpiritRow(item.title, item.summary.ifBlank { localized("loc_spiritpages_gunun_yayimlanmis_icerigi") }, palette, scale) { onOpen("item:${item.id}") }
        }
    }
}

@Composable
private fun SpiritDetail(
    place: SpiritPlace?,
    items: List<SpiritItem>,
    week: Int?,
    reading: SpiritReading,
    palette: SpiritPalette,
    onPage: (String) -> Unit,
    onReading: () -> Unit,
    onBack: () -> Unit,
) {
    val copyCommonBack = stringResource(R.string.common_back)
    val copyReadingSettings1 = stringResource(R.string.reading_settings)
    val copyTitleNotDiagnosisTreatmentReligiousRuling2 = stringResource(R.string.title_not_diagnosis_treatment_religious_ruling)
    val published = place?.let { spiritOfferItems(items, week, it.group) }.orEmpty()
    val title = place?.title ?: localized("spirit_favorites_kind_other")
    SpiritColumn(palette) {
        SpiritLink(copyCommonBack, palette, onBack)
        SpiritLink(copyReadingSettings1, palette, onReading)
        Text(title, style = HeroTitle.readingScale(reading.scale), color = palette.ink)
        if (published.isEmpty()) {
            Text(place?.let { publishedSpiritText(it.id) } ?: unpublishedSpirit, style = BodyLarge.readingScale(reading.scale), color = palette.ink)
        } else {
            published.forEach { item ->
                SpiritRow(item.title, item.summary.ifBlank { localized("loc_spiritpages_kaynakli_metin") }, palette, reading.scale) { onPage("item:${item.id}") }
            }
        }
        if (place?.group == "note") {
            Text(copyTitleNotDiagnosisTreatmentReligiousRuling2, style = BodySmall.readingScale(reading.scale), color = palette.muted)
        }
    }
}

@Composable
private fun SpiritDhikr(item: SpiritItem?, palette: SpiritPalette, scale: Float, count: Int, onCount: (Int) -> Unit, onBack: () -> Unit) {
    val copyCommonBack = stringResource(R.string.common_back)
    val copyDhikrDay1 = stringResource(R.string.dhikr_day)
    val copyIncrease2 = stringResource(R.string.increase)
    SpiritColumn(palette) {
        SpiritLink(copyCommonBack, palette, onBack)
        Text(item?.title ?: copyDhikrDay1, style = HeroTitle.readingScale(scale), color = palette.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(item?.body ?: unpublishedSpirit, style = BodyLarge.readingScale(scale), color = palette.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            SpiritLink(localized("loc_spiritpages_azalt"), palette) { if (count > 0) onCount(count - 1) }
            Text(stringResource(R.string.loc_hometoday__2, count), style = HeroTitle.readingScale(scale), color = palette.ink)
            SpiritLink(copyIncrease2, palette) { onCount(count + 1) }
        }
    }
}

@Composable
private fun SpiritHistory(items: List<SpiritItem>, palette: SpiritPalette, scale: Float, onPage: (String) -> Unit, onBack: () -> Unit) {
    val copyCommonBack = stringResource(R.string.common_back)
    val copyHistory1 = stringResource(R.string.history)
    val copyNothingHasBeenOpenedYet2 = stringResource(R.string.nothing_has_been_opened_yet)
    SpiritColumn(palette) {
        SpiritLink(copyCommonBack, palette, onBack)
        Text(copyHistory1, style = HeroTitle.readingScale(scale), color = palette.ink)
        if (items.isEmpty()) {
            Text(copyNothingHasBeenOpenedYet2, style = BodyLarge.readingScale(scale), color = palette.muted)
        }
        items.forEach { item ->
            SpiritRow(item.title, item.summary.ifBlank { localized("loc_spiritpages_kaynakli_metin") }, palette, scale) { onPage("item:${item.id}") }
        }
    }
}

@Composable
private fun SpiritReadingPage(
    reading: SpiritReading,
    palette: SpiritPalette,
    onScale: (Float) -> Unit,
    onTheme: (String) -> Unit,
    onArabic: (Boolean) -> Unit,
    onAwake: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val copyCommonBack = stringResource(R.string.common_back)
    val copyReadingSettings1 = stringResource(R.string.reading_settings)
    val copyTextSize2 = stringResource(R.string.text_size)
    val copyShowArabicScriptVersesPrayers3 = stringResource(R.string.show_arabic_script_verses_prayers)
    val copyKeepScreenAwakeWhileRead4 = stringResource(R.string.keep_screen_awake_while_read)
    val copyTheseSettingsOnlyChangeHowRead5 = stringResource(R.string.these_settings_only_change_how_read)
    SpiritColumn(palette) {
        SpiritLink(copyCommonBack, palette, onBack)
        Text(copyReadingSettings1, style = HeroTitle.readingScale(reading.scale), color = palette.ink)
        Text(copyTextSize2, style = CardTitle.readingScale(reading.scale), color = palette.ink)
        Slider(value = reading.scale, onValueChange = onScale, valueRange = 0.9f..1.4f)
        Text(stringResource(R.string.loc_spiritpages_tema), style = CardTitle.readingScale(reading.scale), color = palette.ink)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("light" to localized("common_on"), "dark" to localized("loc_spiritpages_koyu"), "system" to localized("loc_spiritpages_sistem")).forEach { (id, label) ->
                SpiritLink(if (reading.theme == id) localized("loc_spiritpages_secili", label) else label, palette) { onTheme(id) }
            }
        }
        SettingRow(copyShowArabicScriptVersesPrayers3, reading.showArabic, palette, reading.scale, onArabic)
        SettingRow(copyKeepScreenAwakeWhileRead4, reading.keepAwake, palette, reading.scale, onAwake)
        Text(
            copyTheseSettingsOnlyChangeHowRead5,
            color = palette.muted,
            style = BodySmall.readingScale(reading.scale),
        )
    }
}

@Composable
private fun SettingRow(label: String, value: Boolean, palette: SpiritPalette, scale: Float, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = BodyLarge.readingScale(scale), color = palette.ink, modifier = Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange,colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color(0xFF8C306D),
            uncheckedThumbColor =Color(0x838C306D),
            uncheckedTrackColor = Color(0xFFE8E2E5)
        ))
    }
}

@Composable
private fun SpiritLink(label: String, palette: SpiritPalette, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(label, style = BodyLarge, color = palette.ink)
    }
}

@Composable
private fun SpiritColumn(palette: SpiritPalette, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(palette.background).verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = { content() },
    )
}

@Composable
private fun SpiritBand(palette: SpiritPalette, text: String, scale: Float, tall: Boolean = false) {
    Surface(shape = RoundedCornerShape(20.dp), color = palette.accent.copy(alpha = 0.16f), modifier = Modifier.fillMaxWidth().height(if (tall) 140.dp else 96.dp)) {
        Text(text, style = BodyLarge.readingScale(scale), color = palette.ink, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun SpiritRow(title: String, body: String, palette: SpiritPalette, scale: Float, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = palette.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = CardTitle.readingScale(scale), color = palette.accent)
            Text(body, style = BodySmall.readingScale(scale), color = palette.muted)
        }
    }
}
