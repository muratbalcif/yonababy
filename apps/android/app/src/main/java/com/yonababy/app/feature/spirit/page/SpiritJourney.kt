package com.yonababy.app.feature.spirit.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.BadgeLabel
import com.yonababy.core.designsystem.theme.ArabicBody

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.yonababy.app.ui.aboveKeyboard
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.spiritShareText
import com.yonababy.app.feature.spirit.model.unpublishedSpirit
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.Page
import com.yonababy.core.designsystem.color.SpiritInk
import com.yonababy.core.designsystem.color.SpiritMuted
import com.yonababy.core.designsystem.color.SpiritRose

private val JourneyCard = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)
private val Cream = Page

@Composable
internal fun SpiritJourneySection(
    journey: SpiritJourney?,
    week: Int?,
    loading: Boolean,
    noteSaving: Boolean,
    onFavorite: (String) -> Unit,
    onSaveNote: (String) -> Unit,
) {
    val shownWeek = journey?.week ?: week
    Text(
        if (shownWeek == null) {
            localized("take_little_time_yourself_baby_today")
        } else {
            localized("loc_spiritjourney_haftandaki_yolculuguna_eslik_eden_kucuk_bir_manevi_durak", shownWeek)
        }, style = BodyLarge,
        color = SpiritInk,
    )
    Text(stringResource(R.string.todays_spiritual_journey_title), style = ScreenTitle, color = SpiritInk)
    if (loading && journey == null) {
        Text(stringResource(R.string.reading_loading), style = BodyLarge, color = SpiritMuted)
        return
    }
    val steps = listOfNotNull(
        journey?.intention?.let { localized("todays_intention") to it },
        journey?.prayer?.let { localized("loc_spiritjourney_bugunun_duasi") to it },
        journey?.reading?.let { readingTitle(it) to it },
        journey?.reflection?.let { localized("loc_spiritjourney_bugunun_tefekkuru") to it },
        journey?.dhikr?.let { localized("loc_spiritjourney_kisa_bir_sakinlesme") to it },
    )
    if (steps.isEmpty()) {
        Text(unpublishedSpirit, style = Body, color = SpiritMuted)
    }
    steps.forEach { (label, item) ->
        JourneyCard(label, item, onFavorite)
    }
    BabyNote(journey?.prompt ?: localized("what_want_tell_today"), journey?.babyNote, noteSaving, onSaveNote)
    Text(
        stringResource(R.string.stop_not_medical_advice_psychological_treatment), style = BodySmall,
        color = SpiritMuted,
    )
}

@Composable
private fun JourneyCard(label: String, item: SpiritItem, onFavorite: (String) -> Unit) {
    val context = LocalContext.current
    var done by rememberSaveable(item.id) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = JourneyCard,
        color = Cream,
        border = BorderStroke(1.dp, Border),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = BadgeLabel, color = SpiritRose)
            Text(item.title, style = SectionTitle, color = SpiritInk)
            if (item.summary.isNotBlank()) {
                Text(item.summary, style = Body, color = SpiritMuted)
            }
            if (item.surahName.isNotBlank() || item.ayahNumber != null) {
                Text(
                    listOf(item.surahName, item.surahNumber?.toString(), item.ayahNumber?.let { localized("loc_spiritjourney_ayet", it) })
                        .filter { !it.isNullOrBlank() }
                        .joinToString(" "), style = BodySmall,
                    color = SpiritMuted,
                )
            }
            if (item.arabicText.isNotBlank()) {
                Text(item.arabicText, style = ArabicBody, color = SpiritInk, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            }
            if (item.transliteration.isNotBlank()) {
                Text(item.transliteration, style = Body, color = SpiritMuted)
            }
            Text(item.body, style = BodyLarge, color = SpiritInk)
            if (item.type == "ayet" && item.mealSource.isNotBlank()) {
                Text(stringResource(R.string.loc_spiritjourney_meal_kaynagi_bu_meal_tek_yorum_degildir, item.mealSource), style = BodySmall, color = SpiritMuted)
            }
            item.sources.firstOrNull()?.let { source ->
                Text(listOf(source.title, source.organization).filter { !it.isNullOrBlank() }.joinToString(" · "), style = BodySmall, color = SpiritMuted)
            }
            TextButton(onClick = { done = true }) {
                Text(if (done) localized("loc_spiritjourney_tamamladin") else localized("loc_spiritjourney_tamamladim"), color = SpiritRose)
            }
            TextButton(onClick = { onFavorite(item.id) }) { Text(stringResource(R.string.save_favorites), color = SpiritInk) }
            TextButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, spiritShareText(item))
                context.startActivity(Intent.createChooser(send, item.title))
            }) { Text(stringResource(R.string.common_share), color = SpiritInk) }
        }
    }
}

@Composable
internal fun BabyNote(prompt: String, saved: String?, saving: Boolean, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(saved.orEmpty()) }
    var finished by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(saved) {
        if (text.isBlank() && !saved.isNullOrBlank()) {
            text = saved
        }
    }
 /*   Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = JourneyCard,
        color = Cream,
        border = BorderStroke(1.dp, Border),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.note_my_baby), color = SpiritRose, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.leave_baby_sentence_today), color = SpiritInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(prompt, color = SpiritMuted, fontSize = 15.sp, lineHeight = 22.sp)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().aboveKeyboard(),
                placeholder = { Text(stringResource(R.string.what_want_tell_today)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
            TextButton(onClick = { onSave(text) }, enabled = !saving) { Text(if (saving) "Kaydediliyor" else "Bebeğime Not", color = SpiritRose) }
            if (!saved.isNullOrBlank()) {
                Text(stringResource(R.string.sentence_was_saved_memory_book), color = SpiritMuted, fontSize = 14.sp)
            }
            TextButton(onClick = { finished = true }) { Text(stringResource(R.string.complete_todays_journey), color = SpiritInk) }
            if (finished) {
                Text(stringResource(R.string.completed_todays_spiritual_journey), color = SpiritInk, fontSize = 16.sp, lineHeight = 24.sp)
            }
        }
    }*/
}

private fun readingTitle(item: SpiritItem): String = if (item.type == "ayet") localized("loc_spiritjourney_bugunun_ayeti") else localized("loc_spiritjourney_bugunun_tefekkuru")
