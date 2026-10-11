package com.yonababy.app.feature.pregnancy.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.feature.pregnancy.model.sourceLink
import com.yonababy.app.feature.pregnancy.model.weekParagraphs
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.state.PregnancyArticleUi
import com.yonababy.app.feature.pregnancy.state.PregnancySizeUi
import com.yonababy.app.feature.pregnancy.state.PregnancySourceUi
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.state.WeekMemoryUi
import com.yonababy.app.feature.pregnancy.weekBabyDrawable
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.SurfaceWhite
import com.yonababy.app.ui.TextPrimary

private val card = RoundedCornerShape(24.dp)
private val weeks = (0..41).toList()

@Composable
fun WeekDetail(
    state: PregnancyUiState,
    babyName: String?,
    trimester: Int?,
    memories: WeekMemoryUi,
    onBack: () -> Unit,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
    onChooseName: () -> Unit,
    onAddMemory: () -> Unit,
    onOpenMemory: (JournalEntry) -> Unit,
    onOpenMemories: () -> Unit,
    onRetryMemories: () -> Unit,
) {
    val weekLine = weekLine(state)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Header(onBack) { onEffect(PregnancyUiEffect.Share(shareText(state, weekLine))) }
        WeekChips(state, onAction)
        state.returnWeek?.let { week ->
            Text(
                stringResource(R.string.back_current_week),
                color = Fuchsia,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onAction(PregnancyUiAction.OpenCurrent(week)) }
                    .semantics { role = Role.Button },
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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onAction(PregnancyUiAction.Retry) }
                    .semantics { role = Role.Button },
            )
        }
        state.future?.let { Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp) }
        WeekHeading(state.week, trimester)
        Illustration(state.week)
        state.size?.let { Measurements(it) }
        var section by remember(state.week) { mutableStateOf("bebek") }
        SectionTabs(section) { section = it }
        val article = state.article
        if (section == "anne") {
            MotherCard(article?.motherChanges.orEmpty(), article?.notes.orEmpty())
        } else if (article == null) {
            Text(stringResource(R.string.there_no_note_baby_week), color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        } else {
            BabyCard(article)
        }
       /* article?.sources?.let { sources ->
            if (sources.isNotEmpty()) Sources(sources) { onEffect(PregnancyUiEffect.OpenSource(it)) }
        }*/
        state.status?.let { Text(it, color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp) }
       // WeekRuler(state.week)
        BabyWorld(babyName, memories, onChooseName, onAddMemory, onOpenMemory, onOpenMemories, onRetryMemories)
    }
}

@Composable
private fun WeekHeading(week: Int, trimester: Int?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (trimester != null && trimester in 1..3) {
            Text(
                stringResource(R.string.trimester_chip, trimester),
                color = Fuchsia,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(FuchsiaWash)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Text(
            stringResource(R.string.week_heading, week),
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(R.string.week_together),
            color = MutedInk,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun weekLine(state: PregnancyUiState): String {
    val name = state.size?.comparisonName
    return if (name.isNullOrBlank()) {
        stringResource(R.string.week_number, state.week)
    } else {
        stringResource(R.string.week_number_named, state.week, name)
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
    val listState = rememberLazyListState()
    LaunchedEffect(state.week) {
        listState.animateScrollToItem(state.week.coerceIn(0, 41))
    }
    LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(weeks, key = { it }) { week ->
            val selected = week == state.week
            val description = if (selected) {
                stringResource(R.string.week_chip_selected, week)
            } else {
                stringResource(R.string.week_chip, week)
            }
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (selected) Fuchsia else FuchsiaWash)
                    .border(1.dp, if (selected) Fuchsia else Border, CircleShape)
                    .clickable(enabled = week != state.week) { onAction(PregnancyUiAction.OpenCurrent(week)) }
                    .semantics {
                        role = Role.Button
                        this.selected = selected
                        contentDescription = description
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$week",
                    color = if (selected) SurfaceWhite else Ink,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun Illustration(week: Int) {
    val art = weekBabyDrawable(week)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .shadow(2.dp, card, ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.08f))
                .clip(card)
                .background(FuchsiaWash),
            contentAlignment = Alignment.Center,
        ) {
            if (art == null) {
                Text(
                    stringResource(R.string.there_no_development_illustration_week),
                    color = MutedInk,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                Image(
                    painterResource(art),
                    contentDescription = stringResource(R.string.week_art, week),
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    contentScale = ContentScale.Fit,
                )
            }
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
private fun Measurements(size: PregnancySizeUi) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MeasureCard(stringResource(R.string.week_length), size.lengthAmount, size.lengthLine, Modifier.weight(1f))
            size.weightAmount?.let { amount ->
                MeasureCard(stringResource(R.string.week_weight), amount, size.weightLine.orEmpty(), Modifier.weight(1f))
            }
        }
        Text(size.measurementLine, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        Text(size.disclaimer, color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun MeasureCard(label: String, value: String, description: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceWhite)
            .border(1.dp, Border, RoundedCornerShape(20.dp))
            .semantics { contentDescription = description.ifBlank { "$label $value" } }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, color = MutedInk, fontSize = 13.sp)
        Text(value, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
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
        listOf("bebek" to stringResource(R.string.week_tab_baby), "anne" to stringResource(R.string.week_tab_mother)).forEach { (key, label) ->
            val on = key == selected
            Text(
                label,
                color = if (on) SurfaceWhite else Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) Fuchsia else Color.Transparent)
                    .clickable { onSelect(key) }
                    .semantics { role = Role.Button; this.selected = on }
                    .padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun BabyCard(article: PregnancyArticleUi) {
    NoteCard(stringResource(R.string.baby_week), weekParagraphs(article.babyDevelopment), article.notes) {
        Text(
            stringResource(R.string.development_differs_person_person_note_not),
            color = MutedInk,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun MotherCard(text: String, notes: String) {
    val lines = weekParagraphs(text)
    NoteCard(stringResource(R.string.in_you_this_week), lines, notes) {
        if (lines.isEmpty()) {
            Text(stringResource(R.string.there_no_note_mother_week), color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        }
    }
}

@Composable
private fun NoteCard(title: String, paragraphs: List<String>, notes: String, extra: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(card).background(SurfaceWhite).border(1.dp, Border, card).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        paragraphs.forEach { line ->
            Text(line, color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
        }
        if (notes.isNotBlank()) {
            Text(
                notes,
                color = Ink,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FuchsiaWash).padding(12.dp),
            )
        }
        extra()
    }
}

@Composable
private fun Sources(sources: List<PregnancySourceUi>, onOpen: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(card).background(SurfaceWhite).border(1.dp, Border, card).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.week_sources), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        sources.forEach { source ->
            val link = sourceLink(source.url)
            Text(
                source.label,
                color = if (link == null) Ink else Fuchsia,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.then(
                    if (link == null) {
                        Modifier
                    } else {
                        Modifier
                            .heightIn(min = 48.dp)
                            .clickable { onOpen(link) }
                            .semantics { role = Role.Button; contentDescription = source.label }
                    },
                ),
            )
        }
    }
}

@Composable
private fun WeekRuler(week: Int) {
    val mark = week.coerceIn(0, 41)
    Column(
        Modifier.fillMaxWidth().clip(card).background(SurfaceWhite).border(1.dp, Border, card).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.where_week), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.week_number, mark), color = DeepFuchsia, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.bars_show_week_they_not_length), color = MutedInk, fontSize = 12.sp, lineHeight = 18.sp)
        BoxWithConstraints(Modifier.fillMaxWidth().height(24.dp)) {
            val travel = (maxWidth - 16.dp).coerceAtLeast(0.dp)
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(FuchsiaWash),
            )
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = travel * (mark / 41f))
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Fuchsia),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.week_number, 0), color = MutedInk, fontSize = 12.sp)
            Text(stringResource(R.string.week_number, 41), color = MutedInk, fontSize = 12.sp)
        }
    }
}

private fun shareText(state: PregnancyUiState, weekLine: String): String {
    val size = state.size
    return buildString {
        append(weekLine)
        size?.let {
            append("\n")
            append(it.lengthLine)
            it.weightLine?.let { weight -> append("\n$weight") }
            append("\n")
            append(it.measurementLine)
            append("\n")
            append(it.disclaimer)
        }
        state.article?.babyDevelopment?.let {
            append("\n\n")
            append(it)
        }
    }
}
