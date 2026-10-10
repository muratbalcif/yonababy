package com.yonababy.app.feature.pregnancy.components

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.pregnancy.weekBabyDrawable
import com.yonababy.app.feature.pregnancy.state.PregnancyArticleUi
import com.yonababy.app.feature.pregnancy.state.PregnancySizeUi
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.SageWash
import com.yonababy.app.ui.SurfaceWhite
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.WarmSand

private val Card = RoundedCornerShape(28.dp)

@Composable
fun WeekDetail(
    state: PregnancyUiState,
    onBack: () -> Unit,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
) {
    val copyBackCurrentWeek = stringResource(R.string.back_current_week)
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Header(onBack) { onEffect(PregnancyUiEffect.Share(shareText(state))) }
        WeekChips(state, onAction)
        state.returnWeek?.let { week ->
            Text(
                copyBackCurrentWeek,
                color = Fuchsia,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onAction(PregnancyUiAction.OpenCurrent(week)) }.semantics { role = Role.Button },
            )
        }
        if (state.loading) {
            Text(stringResource(R.string.development_note_loading), color = MutedInk, fontSize = 16.sp)
        }
        state.failure?.let { Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp) }
        if (state.showRetry) {
            Text(
                stringResource(R.string.common_retry),
                color = DeepFuchsia,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onAction(PregnancyUiAction.Retry) }.semantics { role = Role.Button },
            )
        }
        state.future?.let { Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp) }
        TitleBlock(state)
        Illustration(state.week)
        var section by remember(state.week) { mutableStateOf("bebek") }
        SectionTabs(section) { section = it }
        if (section == "anne") {
            MotherCard(state.article?.motherChanges.orEmpty())
        } else {
            state.size?.let { Stats(it) }
            state.article?.let { BabyCard(it) }
                ?: Text(stringResource(R.string.there_no_note_baby_week), color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        }
        state.status?.let { Text(it, color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp) }
        WeekRuler(state.week)
        state.size?.let {
            Text(it.disclaimer, color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit, onShare: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = TextPrimary)
        }
        Text(
            stringResource(R.string.weekly_development),
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onShare) {
            Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.common_share), tint = TextPrimary)
        }
    }
}

@Composable
private fun WeekChips(state: PregnancyUiState, onAction: (PregnancyUiAction) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        state.chips.forEach { week ->
            val selected = week == state.week
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (selected) FuchsiaWash else SurfaceWhite)
                    .border(1.dp, if (selected) Fuchsia else Border, CircleShape)
                    .clickable(enabled = week != state.week) { onAction(PregnancyUiAction.OpenCurrent(week)) }
                    .semantics { role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$week",
                    color = if (selected) DeepFuchsia else Ink,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun TitleBlock(state: PregnancyUiState) {
    val name = state.size?.comparisonName
    Text(
        if (name.isNullOrBlank()) "${state.week}. hafta" else "${state.week}. hafta · $name",
        color = TextPrimary,
        fontSize = 28.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val size = state.size
    if (size != null) {
        val measure = listOf(size.lengthAmount, size.weightAmount).filterNotNull().joinToString(", ")
        Text(measure, color = Ink, fontSize = 16.sp)
        Text("Ölçüm ${size.measurementShort.lowercase()} bazlı.", color = MutedInk, fontSize = 14.sp)
    }
}

@Composable
private fun Illustration(week: Int) {
    val art = weekBabyDrawable(week)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (art == null) {
            Box(
                Modifier.fillMaxWidth().height(168.dp).clip(Card).background(FuchsiaWash),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.there_no_development_illustration_week), color = MutedInk, fontSize = 15.sp)
            }
        } else {
            Image(
                painterResource(art),
                contentDescription = "$week. hafta gelişim çizimi",
                modifier = Modifier.fillMaxWidth().height(240.dp).clip(Card),
                contentScale = ContentScale.Crop,
            )
        }
        Text(
            stringResource(R.string.illustration_development_not_medical_image_measurement),
            color = MutedInk,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun Stats(size: PregnancySizeUi) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Stat("Boy", size.lengthAmount, FuchsiaWash, Modifier.weight(1f))
        size.weightAmount?.let { Stat("Kilo", it, SageWash, Modifier.weight(1f)) }
        Stat("Ölçüm", size.measurementShort, WarmSand, Modifier.weight(1f))
    }
}

@Composable
private fun Stat(label: String, value: String, wash: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(SurfaceWhite).border(1.dp, wash, RoundedCornerShape(20.dp)).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(label, color = MutedInk, fontSize = 12.sp)
    }
}

@Composable
private fun SectionTabs(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceWhite)
            .border(1.dp, Border, RoundedCornerShape(16.dp))
            .padding(4.dp),
    ) {
        listOf("bebek" to "Bebek", "anne" to "Anne").forEach { (key, label) ->
            val on = key == selected
            Text(
                label,
                color = if (on) Color.White else Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) Fuchsia else Color.Transparent)
                    .clickable { onSelect(key) }
                    .semantics { role = Role.Button }
                    .padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun BabyCard(article: PregnancyArticleUi) {
    Column(
        Modifier.fillMaxWidth().clip(Card).background(Brush.verticalGradient(listOf(DeepFuchsia, Fuchsia))).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.baby_week), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        publishedLines(article.babyDevelopment).forEach { line ->
            Text("• $line", color = Color.White, fontSize = 15.sp, lineHeight = 22.sp)
        }
        if (article.notes.isNotBlank()) {
            Text(
                article.notes,
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.12f)).padding(12.dp),
            )
        }
        Text(
            stringResource(R.string.development_differs_person_person_note_not),
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun MotherCard(text: String) {
    val lines = publishedLines(text)
    Column(
        Modifier.fillMaxWidth().clip(Card).background(Brush.verticalGradient(listOf(DeepFuchsia, Fuchsia))).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.in_you_this_week), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        if (lines.isEmpty()) {
            Text(stringResource(R.string.there_no_note_mother_week), color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp, lineHeight = 24.sp)
        } else {
            lines.forEach { line ->
                Text("• $line", color = Color.White, fontSize = 15.sp, lineHeight = 22.sp)
            }
        }
    }
}

@Composable
private fun WeekRuler(week: Int) {
    val start = (week - 8).coerceAtLeast(0)
    val end = (week + 8).coerceAtMost(41)
    val span = (end - start).coerceAtLeast(1)
    Column(
        Modifier.fillMaxWidth().clip(Card).background(SurfaceWhite).border(1.dp, FuchsiaWash, Card).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.where_week), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "$week. hf",
                color = DeepFuchsia,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(FuchsiaWash).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Text(stringResource(R.string.bars_show_week_they_not_length), color = MutedInk, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth().height(72.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
            for (mark in start..end) {
                val selected = mark == week
                Box(
                    Modifier
                        .weight(1f)
                        .height((18 + ((mark - start) * 36 / span)).dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Fuchsia else FuchsiaWash),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$start. hf", color = MutedInk, fontSize = 12.sp)
            Text("$end. hf", color = MutedInk, fontSize = 12.sp)
        }
    }
}

private fun publishedLines(text: String): List<String> {
    return text.split(Regex("(?<=[.!?])\\s+|\\n+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .ifEmpty { listOf(text.trim()) }
        .filter { it.isNotEmpty() }
}

private fun shareText(state: PregnancyUiState): String {
    val size = state.size
    return buildString {
        append("${state.week}. hafta")
        size?.comparisonName?.let { append(" · $it") }
        append('\n')
        size?.let {
            append(it.lengthAmount)
            it.weightAmount?.let { weight -> append(", $weight") }
            append("\nÖlçüm ${it.measurementShort.lowercase()} bazlı.\n")
            append(it.disclaimer)
        }
        state.article?.babyDevelopment?.let {
            append("\n\n")
            append(it)
        }
    }
}
