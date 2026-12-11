package com.yonababy.app.feature.spirit.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ArabicBody
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.birthHasContent
import com.yonababy.app.feature.spirit.model.birthPreparationEmpty
import com.yonababy.app.feature.spirit.model.birthVerse
import com.yonababy.app.feature.spirit.model.previewSpiritText
import com.yonababy.app.feature.spirit.model.spiritCardArabic
import com.yonababy.app.feature.spirit.model.spiritQuranReference
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.Spiritual
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary

private val Paper = Page
private val Ink = TextPrimary
private val Muted = TextSecondary
private val Clay = DeepFuchsia
private val Wash = FuchsiaWash
private val Plum = Spiritual
private val CardShape = RoundedCornerShape(20.dp)

@Composable
internal fun BirthPreparationPage(
    journey: SpiritJourney?,
    loading: Boolean,
    error: String?,
    onLoad: () -> Unit,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
    onHospitalBag: () -> Unit = {},
) {
    LaunchedEffect(Unit) { onLoad() }
    val verse = birthVerse(journey)
    Column(
        Modifier.fillMaxSize().background(Paper).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.common_back), style = BodyLarge, color = Ink)
        }
        Text(stringResource(R.string.birth_preparation), style = HeroTitle, color = Ink)
        TextButton(onClick = onHospitalBag, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.hospital_bag_open), style = CardTitle, color = Clay)
        }
        Text(stringResource(R.string.special_moment_comes_closer_take_quiet), style = BodyLarge, color = Muted)
        Surface(shape = CardShape, color = Wash, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.birth_draws_near), style = ScreenTitle, color = Plum)
                Text(stringResource(R.string.set_aside_few_minutes_feel_good), style = BodyLarge, color = Ink)
            }
        }
        when {
            loading && !birthHasContent(journey) -> {
                Box(Modifier.fillMaxWidth().height(120.dp).background(Color.White, CardShape))
                Box(Modifier.fillMaxWidth().height(96.dp).background(Color.White, CardShape))
            }
            error != null && !birthHasContent(journey) -> {
                Text(error, style = BodyLarge, color = Ink)
                TextButton(onClick = onLoad, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.common_retry), style = BodyLarge, color = Clay)
                }
            }
            !birthHasContent(journey) -> Text(birthPreparationEmpty, style = BodyLarge, color = Ink)
            else -> {
                journey?.prayer?.let { item ->
                    BirthCard(localized("loc_homeboard_bir_dua"), previewSpiritText(item.summary.ifBlank { item.body }), localized("loc_birthpreparationpage_duayi_oku")) { onOpen("item:${item.id}") }
                }
                verse?.let { item ->
                    BirthVerseCard(item) { onOpen("item:${item.id}") }
                }
                journey?.dhikr?.let { item ->
                    BirthCard(localized("loc_homeboard_bir_zikir"), previewSpiritText(item.body.ifBlank { item.summary }), localized("loc_birthpreparationpage_zikri_goruntule")) { onOpen("item:${item.id}") }
                }
                journey?.intention?.let { item ->
                    BirthCard(localized("loc_birthpreparationpage_niyetim"), previewSpiritText(item.body.ifBlank { item.summary }), localized("loc_birthpreparationpage_niyeti_oku")) { onOpen("item:${item.id}") }
                }
            }
        }
    }
}

@Composable
private fun BirthVerseCard(item: SpiritItem, onOpen: () -> Unit) {
    val arabic = spiritCardArabic(item)
    val verse = item.quranVerse
    val reference = when {
        verse != null -> spiritQuranReference(verse.chapterName.ifBlank { item.surahName }, verse.verseNumber)
        item.ayahNumber != null && item.surahName.isNotBlank() -> spiritQuranReference(item.surahName, item.ayahNumber)
        else -> ""
    }
    val meaning = verse?.translationText?.ifBlank { null } ?: item.body
    Surface(onClick = onOpen, shape = CardShape, color = Color.White, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.verse), style = SectionTitle, color = Ink)
            if (!arabic.isNullOrBlank()) {
                Text(
                    arabic,
                    style = ArabicBody,
                    color = Ink,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (reference.isNotBlank()) {
                Text(reference, style = BodySmall, color = Muted)
            }
            if (meaning.isNotBlank()) {
                Text(previewSpiritText(meaning), style = BodyLarge, color = Ink)
            }
            Text(stringResource(R.string.read_verse), style = CardTitle, color = Clay)
        }
    }
}

@Composable
private fun BirthCard(title: String, preview: String, action: String, onOpen: () -> Unit) {
    Surface(onClick = onOpen, shape = CardShape, color = Color.White, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = SectionTitle, color = Ink)
            if (preview.isNotBlank()) {
                Text(preview, style = BodyLarge, color = Muted)
            }
            Text(action, style = CardTitle, color = Clay)
        }
    }
}
