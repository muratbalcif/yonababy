package com.yonababy.app.feature.spirit.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
) {
    LaunchedEffect(Unit) { onLoad() }
    val verse = birthVerse(journey)
    Column(
        Modifier.fillMaxSize().background(Paper).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.common_back), color = Ink, fontSize = 16.sp)
        }
        Text(stringResource(R.string.birth_preparation), color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.special_moment_comes_closer_take_quiet), color = Muted, fontSize = 16.sp, lineHeight = 24.sp)
        Surface(shape = CardShape, color = Wash, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.birth_draws_near), color = Plum, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.set_aside_few_minutes_feel_good), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
            }
        }
        when {
            loading && !birthHasContent(journey) -> {
                Box(Modifier.fillMaxWidth().height(120.dp).background(Color.White, CardShape))
                Box(Modifier.fillMaxWidth().height(96.dp).background(Color.White, CardShape))
            }
            error != null && !birthHasContent(journey) -> {
                Text(error, color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                TextButton(onClick = onLoad, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.common_retry), color = Clay, fontSize = 16.sp)
                }
            }
            !birthHasContent(journey) -> Text(birthPreparationEmpty, color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
            else -> {
                journey?.prayer?.let { item ->
                    BirthCard("Bir Dua", previewSpiritText(item.summary.ifBlank { item.body }), "Duayı oku") { onOpen("item:${item.id}") }
                }
                verse?.let { item ->
                    BirthVerseCard(item) { onOpen("item:${item.id}") }
                }
                journey?.dhikr?.let { item ->
                    BirthCard("Bir Zikir", previewSpiritText(item.body.ifBlank { item.summary }), "Zikri görüntüle") { onOpen("item:${item.id}") }
                }
                journey?.intention?.let { item ->
                    BirthCard("Niyetim", previewSpiritText(item.body.ifBlank { item.summary }), "Niyeti oku") { onOpen("item:${item.id}") }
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
            Text(stringResource(R.string.verse), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            if (!arabic.isNullOrBlank()) {
                Text(
                    arabic,
                    color = Ink,
                    fontSize = 26.sp,
                    lineHeight = 40.sp,
                    textAlign = TextAlign.End,
                    style = TextStyle(textDirection = TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (reference.isNotBlank()) {
                Text(reference, color = Muted, fontSize = 14.sp)
            }
            if (meaning.isNotBlank()) {
                Text(previewSpiritText(meaning), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
            }
            Text(stringResource(R.string.read_verse), color = Clay, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun BirthCard(title: String, preview: String, action: String, onOpen: () -> Unit) {
    Surface(onClick = onOpen, shape = CardShape, color = Color.White, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            if (preview.isNotBlank()) {
                Text(preview, color = Muted, fontSize = 16.sp, lineHeight = 24.sp)
            }
            Text(action, color = Clay, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
