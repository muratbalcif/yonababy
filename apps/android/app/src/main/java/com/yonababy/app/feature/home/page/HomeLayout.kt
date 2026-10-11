package com.yonababy.app.feature.home.page

import android.annotation.SuppressLint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.feature.home.model.HomeWeekSpan
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.weekBabyDrawable
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White
import com.yonababy.core.designsystem.color.WatchCanvas

private val card = RoundedCornerShape(20.dp)
private val tile = RoundedCornerShape(16.dp)
private val Peach = Color(0xFFFCFCFC)

@Composable
fun HomeMast(
    hello: String,
    initial: String,
    unread: Int,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(hello, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Text("Bu yolculukta yalnız değilsin.", color = TextSecondary, fontSize = 14.sp)
        }
        Box {
            IconButton(onClick = onNotifications) {
                Icon(Icons.Outlined.Notifications, contentDescription = "Bildirimler", tint = TextSecondary)
            }
            if (unread > 0) {
                Text(
                    if (unread > 9) "9+" else "$unread",
                    color = White,
                    fontSize = 5.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 3.dp)
                        .clip(CircleShape)
                        .background(Fuchsia)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                        .semantics { contentDescription = "$unread okunmamış bildirim" },
                )
            }
        }
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(FuchsiaWash)
                .clickable(onClick = onProfile)
                .semantics { role = Role.Button; contentDescription = "Profil" },
            contentAlignment = Alignment.Center,
        ) {
            if (initial.isBlank()) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = Fuchsia)
            } else {
                Text(initial, color = Fuchsia, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun HomeHeroCard(
    week: Int,
    line: String,
    note: String,
    span: HomeWeekSpan,
    due: String,
    onOpen: () -> Unit,
    onEditDate: () -> Unit,
) {
    val art = weekBabyDrawable(week)
    Column(
        Modifier.fillMaxWidth().clip(card).background(Peach).border(1.dp, Border, card).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Hamilelik Haftası", color = Fuchsia, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("$week. Hafta", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                Text(line, color = TextSecondary, fontSize = 14.sp)
                if (note.isNotBlank()) {
                    Text(note, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            if (art != null) {
                Image(
                    painterResource(art),
                    contentDescription = "$week. hafta gelişim çizimi",
                    modifier = Modifier.size(96.dp).clip(CircleShape).background(WatchCanvas),
                    contentScale = ContentScale.Fit,
                )
            }
        }
        LinearProgressIndicator(
            progress = { span.progress },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
            color = Fuchsia,
            trackColor = White,
        )
        Text("${span.passed} hafta geçti · ${span.left} hafta kaldı", color = TextSecondary, fontSize = 12.sp)
        if (due.isNotBlank()) Text(due, color = TextPrimary, fontSize = 14.sp)
        Text(
            "Detayları gör",
            color = Fuchsia,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onOpen).semantics { role = Role.Button },
        )
        Text(
            "Gebelik tarihini değiştir",
            color = Fuchsia,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onEditDate).semantics { role = Role.Button },
        )
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun HomeFacts(week: Int, day: Int, due: String, remaining: Int?) {
    val facts = buildList {
        add(Triple(Icons.Outlined.FavoriteBorder, "$week", "Hafta"))
        add(Triple(Icons.Outlined.Info, "$day", "Gün"))
        add(Triple(Icons.Outlined.DateRange, due.ifBlank { "—" }, "Doğum"))
        if (remaining != null && remaining >= 0) add(Triple(Icons.Outlined.DateRange, "$remaining", "Kalan gün"))
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        val narrow = maxWidth < 360.dp
        val rows = if (narrow) facts.chunked(2) else listOf(facts)
        Column(
            Modifier.fillMaxWidth().clip(card).background(White).border(1.dp, Border, card).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    row.forEachIndexed { index, fact ->
                        if (index > 0) Box(Modifier.width(1.dp).height(36.dp).background(Border))
                        FactCell(fact.first, fact.second, fact.third, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FactCell(icon: ImageVector, value: String, label: String, modifier: Modifier) {
    Column(
        modifier.padding(horizontal = 8.dp).semantics { contentDescription = "$label $value" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(18.dp))
        Text(value, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(label, color = TextSecondary, fontSize = 12.sp)
    }
}

@Composable
fun HomeGrowthCard(week: Int, article: WeekContent, onOpen: () -> Unit) {
    val art = weekBabyDrawable(week)
    val preview = article.babyDevelopment.ifBlank { article.summary }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(card)
            .background(White)
            .border(1.dp, Border, card)
            .clickable(onClick = onOpen)
            .semantics { role = Role.Button; contentDescription = "Bebeğinin gelişimi" }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Bebeğinin Gelişimi", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        if (art != null) {
            Image(
                painterResource(art),
                contentDescription = "$week. hafta gelişim çizimi",
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(tile).background(WatchCanvas),
                contentScale = ContentScale.Inside,
            )
        }
        Text(preview, color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
        Text("Detayları gör", color = Fuchsia, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun HomeSectionTitle(title: String, action: String?, onAction: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                color = Fuchsia,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onAction).semantics { role = Role.Button },
            )
        }
    }
}

@Composable
fun HomeMomentRow(title: String, body: String, wash: Color, onOpen: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(tile)
            .background(White)
            .border(1.dp, Border, tile)
            .clickable(onClick = onOpen)
            .semantics { role = Role.Button; contentDescription = title }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(wash))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (body.isNotBlank()) {
                Text(body, color = TextSecondary, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
    }
}

@Composable
fun HomeMessageCard(kicker: String, title: String, body: String, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Kendine iyi bak, her adım çok kıymetli.", color = TextSecondary, fontSize = 14.sp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(card)
                .background(FuchsiaWash)
                .border(1.dp, Border, card)
                .clickable(onClick = onOpen)
                .semantics { role = Role.Button; contentDescription = title }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(kicker, color = Fuchsia, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (body.isNotBlank()) Text(body, color = TextSecondary, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text("Detayları gör", color = Fuchsia, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

data class HomeShortcut(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun HomeShortcuts(items: List<HomeShortcut>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 88.dp)
                            .clip(tile)
                            .background(White)
                            .border(1.dp, Border, tile)
                            .clickable(onClick = item.onClick)
                            .semantics { role = Role.Button; contentDescription = item.label }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(FuchsiaWash),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(item.icon, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(20.dp))
                        }
                        Text(item.label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (row.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun HomeReadingRow(items: List<DailyItem>, onOpen: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items, key = { it.id }) { item ->
            Column(
                Modifier
                    .width(200.dp)
                    .heightIn(min = 120.dp)
                    .clip(tile)
                    .background(White)
                    .border(1.dp, Border, tile)
                    .clickable { onOpen(item.id) }
                    .semantics { role = Role.Button; contentDescription = item.title }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(dailyCategoryLabel(item.category), color = Fuchsia, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(item.title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (item.summary.isNotBlank()) {
                    Text(item.summary, color = TextSecondary, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
