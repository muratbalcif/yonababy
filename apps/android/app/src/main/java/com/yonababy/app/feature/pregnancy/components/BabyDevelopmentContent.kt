package com.yonababy.app.feature.pregnancy.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.ads.model.nativeAfterShown
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.ads.page.LocalAdsSettings
import com.yonababy.app.feature.ads.page.NativeAd
import com.yonababy.app.feature.guide.model.GuideCard
import com.yonababy.app.feature.home.page.HomeSkeleton
import com.yonababy.app.feature.home.page.PersonalizedArticlesSection
import com.yonababy.app.feature.home.page.homePressable
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.state.WeekMemoryUi
import com.yonababy.app.feature.pregnancy.model.PregnancyUiAction
import com.yonababy.app.feature.pregnancy.model.PregnancyUiEffect
import com.yonababy.app.feature.pregnancy.model.WeekFruit
import com.yonababy.app.feature.pregnancy.state.PregnancyUiState
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeLabel

internal val CardShape = RoundedCornerShape(20.dp)

@Composable
fun BabyDevelopmentContent(
    state: PregnancyUiState,
    babyName: String?,
    memories: WeekMemoryUi,
    articles: List<GuideCard>,
    onAction: (PregnancyUiAction) -> Unit,
    onEffect: (PregnancyUiEffect) -> Unit,
    onChooseName: () -> Unit,
    onOpenJournal: () -> Unit,
    onAddMemory: () -> Unit,
    onOpenMemory: (JournalEntry) -> Unit,
    onOpenMemories: () -> Unit,
    onRetryMemories: () -> Unit,
    onOpenGuide: (String?) -> Unit,
    onSaveGuide: (String) -> Unit,
) {
    val week = state.week
    val weekLine = weekLine(state)
    val open = { next: Int -> onAction(PregnancyUiAction.OpenCurrent(next)) }
    // Sekme haftadan bağımsızdır; hafta değişince seçim korunur.
    var mother by rememberSaveable { mutableStateOf(false) }
    val side = Modifier.padding(horizontal = 16.dp)
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(side) { BabyDevelopmentHeader(week, open) { onEffect(PregnancyUiEffect.Share(shareText(state, weekLine))) } }
        PregnancyWeekSelector(week, state.currentWeek, open)
        Column(side, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BabyDevelopmentHeroCard(week, week == state.currentWeek, state.size)
            WeekFruit.forWeek(week)?.let { BabySizeComparisonCard(it) }
            DevelopmentSegmentedControl(mother) { mother = it }
        }
        Column(side.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            if (state.failure != null || state.showRetry) WeekFailureNote(state.failure) { onAction(PregnancyUiAction.Retry) }
            if (state.loading) {
                HomeSkeleton(220.dp)
            } else {
                state.future?.let { Text(it, style = BodySmall, color = HomeTextSecondary) }
                key(week) { WeeklyDevelopmentSection(mother, state.article, state.status) }
                state.article?.notes?.takeIf { it.isNotBlank() }?.let { key(week) { WeeklyTipCard(it) } }
                if (state.article != null && nativeAfterShown(2, "baby", LocalAdsSettings.current)) NativeAd("baby")
            }
            BabyWorldSection(babyName, memories, onChooseName, onOpenJournal, onAddMemory, onOpenMemory, onOpenMemories, onRetryMemories)
            // Banner hafta düğmelerinden uzakta, yalnız kayan içeriğin arasında durur.
            BannerAd()
            PersonalizedArticlesSection(articles, onOpenGuide, onSaveGuide, stringResource(R.string.week_articles_title), showCategory = true)
            WeekNavigationBar(state, onAction)
        }
    }
}

@Composable
private fun DevelopmentSegmentedControl(mother: Boolean, onSelect: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(HomeSurfaceLavender).padding(4.dp).height(IntrinsicSize.Max).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(
            Triple(false, R.string.baby_tab_title, R.drawable.ic_heart),
            Triple(true, R.string.week_tab_mine, R.drawable.ic_home_mother),
        ).forEach { (value, label, icon) ->
            val on = value == mother
            val wash by animateColorAsState(if (on) White else White.copy(alpha = 0f), tween(200), label = "segmentWash")
            val ink by animateColorAsState(if (on) HomePrimary else HomeTextSecondary, tween(200), label = "segmentInk")
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 48.dp)
                    .shadow(if (on) 2.dp else 0.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(wash)
                    .selectable(on, role = Role.Tab) { onSelect(value) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                Text(stringResource(label), style = ButtonLabel, color = ink)
            }
        }
    }
}

@Composable
private fun WeekFailureNote(message: String?, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().homeSurface(CardShape).padding(16.dp)) {
        message?.let { Text(it, style = BodySmall, color = HomeText) }
        LinkText(stringResource(R.string.common_retry), onRetry)
    }
}

@Composable
internal fun LinkText(label: String, onClick: () -> Unit) {
    Text(
        label, style = ButtonLabel, color = HomePrimary,
        modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).wrapContentHeight(),
    )
}

@Composable
private fun WeekNavigationBar(state: PregnancyUiState, onAction: (PregnancyUiAction) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.canPrevious) {
                WeekStep(R.string.week_previous, state.week - 1, false, Modifier.weight(1f)) { onAction(PregnancyUiAction.Previous) }
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (state.canNext) {
                WeekStep(R.string.week_next, state.week + 1, true, Modifier.weight(1f)) { onAction(PregnancyUiAction.Next) }
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
        state.returnWeek?.let { mine ->
            LinkText(stringResource(R.string.week_return_mine)) { onAction(PregnancyUiAction.OpenCurrent(mine)) }
        }
    }
}

@Composable
private fun WeekStep(label: Int, week: Int, next: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val align = if (next) TextAlign.End else TextAlign.Start
    val arrow = @Composable {
        Icon(
            if (next) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null, tint = HomePrimary,
        )
    }
    Row(
        modifier.fillMaxHeight().homePressable(CardShape, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (!next) arrow()
        Column(Modifier.weight(1f), horizontalAlignment = if (next) Alignment.End else Alignment.Start) {
            Text(stringResource(label), style = HomeLabel, color = HomeTextSecondary, textAlign = align)
            Text(stringResource(R.string.week_heading, week), style = CardTitle, color = HomeText, textAlign = align)
        }
        if (next) arrow()
    }
}

@Composable
private fun weekLine(state: PregnancyUiState): String {
    val name = WeekFruit.forWeek(state.week)?.name ?: state.size?.comparisonName
    return if (name.isNullOrBlank()) {
        stringResource(R.string.week_number, state.week)
    } else {
        stringResource(R.string.week_number_named, state.week, name)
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
