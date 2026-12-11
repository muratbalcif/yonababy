package com.yonababy.app.feature.home.page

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
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.designsystem.theme.HomeSectionTitle
import java.time.LocalDate
import java.time.ZoneId

/** Günün önerisi, varsa sıradaki kontrol ve ikincil kısayollar. */
@Composable
fun DailyEngagementSection(
    dailyTitle: String?,
    dailyFailed: Boolean,
    visit: HomeVisit?,
    shortcuts: List<QuickAction>,
    onDaily: () -> Unit,
    onRetryDaily: () -> Unit,
    onVisit: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.home_daily_title), style = HomeSectionTitle, color = HomeText)
        when {
            dailyTitle != null -> EngagementRow(
                R.drawable.ic_sparkle, HomePrimary, HomeSurfacePink,
                stringResource(R.string.home_daily_pick), dailyTitle, onDaily,
            )
            dailyFailed -> TodayRetry(onRetryDaily)
        }
        if (visit != null) UpcomingAppointmentCard(visit, onVisit)
        QuickActionsSection(shortcuts)
    }
}

@Composable
fun UpcomingAppointmentCard(visit: HomeVisit, onOpen: () -> Unit) {
    val whenLine = formatIsoDateTr(visit.slot.date) + " " + visit.slot.time
    val remain = when (val left = daysUntil(LocalDate.now(ZoneId.of("Europe/Istanbul")), visit.slot.date)?.coerceAtLeast(0)) {
        null -> whenLine
        0 -> stringResource(R.string.home_visit_today, whenLine)
        else -> stringResource(R.string.home_visit_days, left, whenLine)
    }
    EngagementRow(R.drawable.ic_home_calendar, HomeCalendar, HomeSurfaceLavender, remain, visit.plan.title, onOpen)
}

@Composable
private fun EngagementRow(icon: Int, tint: Color, wash: Color, kicker: String, title: String, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().homePressable(HomeSmallShape, onClick = onOpen).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(wash), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(kicker, style = HomeLabel, color = HomeTextSecondary)
            Text(title, style = CardTitle, color = HomeText, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        HomeChevron()
    }
}
