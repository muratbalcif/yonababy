package com.yonababy.app.feature.pregnancy.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomePrimaryDark
import com.yonababy.core.designsystem.color.HomeSecondary
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeBrand
import com.yonababy.core.designsystem.theme.HomeLabel
import kotlinx.coroutines.flow.first

private const val LAST_WEEK = 41

@Composable
fun BabyDevelopmentHeader(week: Int, onWeek: (Int) -> Unit, onShare: () -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.baby_tab_title), style = HomeBrand, color = HomeText, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.baby_tab_note), style = BodySmall, color = HomeTextSecondary)
        }
        Box {
            IconButton({ picking = true }) {
                HeaderIcon { Icon(painterResource(R.drawable.ic_home_calendar), stringResource(R.string.week_pick), tint = HomePrimary, modifier = Modifier.size(20.dp)) }
            }
            DropdownMenu(picking, { picking = false }, Modifier.heightIn(max = 360.dp), scrollState = scroll, containerColor = White) {
                LaunchedEffect(Unit) {
                    val end = snapshotFlow { scroll.maxValue }.first { it in 1 until Int.MAX_VALUE }
                    scroll.scrollTo(end * week / LAST_WEEK)
                }
                (0..LAST_WEEK).forEach {
                    DropdownMenuItem(
                        { Text(stringResource(R.string.week_heading, it), style = CardTitle, color = if (it == week) HomePrimary else HomeText) },
                        { picking = false; onWeek(it) },
                    )
                }
            }
        }
        IconButton(onShare) {
            HeaderIcon { Icon(Icons.Outlined.Share, stringResource(R.string.common_share), tint = HomePrimary, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun HeaderIcon(content: @Composable () -> Unit) {
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(HomeSurfaceLavender), contentAlignment = Alignment.Center) { content() }
}

@Composable
fun PregnancyWeekSelector(selected: Int, current: Int?, onWeek: (Int) -> Unit) {
    // İlk açılışta liste doğrudan seçili haftada başlar; sonraki seçimler ortaya kayar.
    val list = rememberLazyListState((selected - 2).coerceAtLeast(0))
    val scale = LocalDensity.current.fontScale
    LaunchedEffect(selected) {
        snapshotFlow { list.layoutInfo.viewportSize.width }.first { it > 0 }
        val width = list.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
        list.animateScrollToItem(selected, -(list.layoutInfo.viewportSize.width - width) / 2)
    }
    LazyRow(state = list, horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
        items(LAST_WEEK + 1, key = { it }) { week ->
            PregnancyWeekItem(week, week == selected, current, Modifier.widthIn(min = 52.dp * scale.coerceAtMost(1.5f))) { onWeek(week) }
        }
    }
}

@Composable
private fun PregnancyWeekItem(week: Int, selected: Boolean, current: Int?, modifier: Modifier, onClick: () -> Unit) {
    val start by animateColorAsState(if (selected) HomePrimaryDark else HomeSurfaceLavender, tween(200), label = "weekStart")
    val end by animateColorAsState(if (selected) HomePrimary else HomeSurfaceLavender, tween(200), label = "weekEnd")
    val ink by animateColorAsState(if (selected) White else HomePrimaryDark, tween(200), label = "weekInk")
    val now = week == current
    val done = current != null && week < current
    val description = listOfNotNull(
        stringResource(R.string.week_chip, week),
        stringResource(R.string.week_now_desc).takeIf { now },
        stringResource(R.string.week_done_hint).takeIf { done },
    ).joinToString(", ")
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(start, end)))
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(week.toString(), style = CardTitle, color = ink)
        Text(stringResource(R.string.week_unit_short), style = HomeLabel, color = ink)
        // Alt satır her haftada yer tutar; kutuların boyu değişmez.
        Box(Modifier.heightIn(min = 18.dp), contentAlignment = Alignment.Center) {
            when {
                now -> Text(
                    stringResource(R.string.week_now), style = HomeLabel, color = if (selected) HomePrimaryDark else White,
                    modifier = Modifier.clip(CircleShape).background(if (selected) White else HomeSecondary).padding(horizontal = 6.dp),
                )
                done -> Icon(Icons.Filled.Check, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
            }
        }
    }
}
