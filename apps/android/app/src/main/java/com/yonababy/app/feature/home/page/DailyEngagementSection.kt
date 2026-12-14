package com.yonababy.app.feature.home.page

import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.color.HomeHealth
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.home.model.HomeVisit
import com.yonababy.app.feature.home.model.daysUntil
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.core.designsystem.color.HomeCalendar
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeSectionTitle
import java.time.LocalDate
import java.time.ZoneId

/** Haftanın özeti, günün önerisi ve sıradaki kontrol tek kartta, satır satır durur. */
@Composable
fun DailyEngagementSection(
    week: Int?,
    weekText: String?,
    weekFailed: Boolean,
    dailyTitle: String?,
    dailyFailed: Boolean,
    visit: HomeVisit?,
    onWeek: () -> Unit,
    onRetryWeek: () -> Unit,
    onDaily: () -> Unit,
    onRetryDaily: () -> Unit,
    onVisit: () -> Unit,
) {
    val rows = buildList<@Composable () -> Unit> {
        if (visit != null) {
            add { EngagementRow(R.drawable.ic_home_calendar, HomeCalendar, HomeSurfaceLavender, visit.plan.title, visitLine(visit), onVisit) }
        }
        if (week != null) {
            when {
                weekFailed -> add { TodayRetry(onRetryWeek) }
                weekText != null -> add {
                    EngagementRow(R.drawable.ic_heart, HomeHealth, HomeSurfacePink, stringResource(R.string.home_weekly_heading, week), weekText, onWeek)
                }
                else -> add { HomeSkeleton(64.dp) }
            }
        }
        when {
            dailyTitle != null -> add {
                EngagementRow(R.drawable.ic_sparkle, HomePrimary, HomeSurfacePink, stringResource(R.string.home_daily_pick), dailyTitle, onDaily)
            }
            dailyFailed -> add { TodayRetry(onRetryDaily) }
        }
    }
    if (rows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.home_daily_title), style = HomeSectionTitle, color = HomeText, modifier = Modifier.semantics { heading() })
        HomeRows(rows)
    }
}

/** Aynı kartta ince çizgiyle ayrılan satırlar; üç ana ekran ortak kullanır. */
@Composable
internal fun HomeRows(rows: List<@Composable () -> Unit>) {
    Column(Modifier.fillMaxWidth().homeSurface(HomeSmallShape)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = HomeSurfacePink)
            row()
        }
    }
}

@Composable
private fun visitLine(visit: HomeVisit): String {
    val whenLine = formatIsoDateTr(visit.slot.date) + " " + visit.slot.time
    return when (val left = daysUntil(LocalDate.now(ZoneId.of("Europe/Istanbul")), visit.slot.date)?.coerceAtLeast(0)) {
        null -> whenLine
        0 -> stringResource(R.string.home_visit_today, whenLine)
        else -> stringResource(R.string.home_visit_days, left, whenLine)
    }
}

@Composable
internal fun EngagementRow(icon: Int, tint: Color, wash: Color, title: String, note: String?, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(wash), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = CardTitle, color = HomeText)
            if (!note.isNullOrBlank()) Text(note, style = BodySmall, color = HomeTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = HomeTextSecondary)
    }
}

@Composable
internal fun NameRow(babyName: String?, onOpen: () -> Unit) {
    val name = babyName?.trim().orEmpty()
    EngagementRow(
        R.drawable.ic_home_book, HomeCalendar, HomeSurfaceLavender, stringResource(R.string.world_names),
        if (name.isEmpty()) stringResource(R.string.world_names_note) else stringResource(R.string.world_names_chosen, name), onOpen,
    )
}

@Composable
internal fun JournalRow(onOpen: () -> Unit) =
    EngagementRow(R.drawable.ic_home_journal, HomeHealth, HomeSurfacePink, stringResource(R.string.world_journal), stringResource(R.string.world_journal_note), onOpen)
