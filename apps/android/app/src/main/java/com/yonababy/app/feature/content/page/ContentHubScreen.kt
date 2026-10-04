package com.yonababy.app.feature.content.page

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.feature.content.model.contentMessageLine
import com.yonababy.app.feature.content.model.contentSizeLine
import com.yonababy.app.ui.Border
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.White
import com.yonababy.core.designsystem.color.SpiritInk
import com.yonababy.core.designsystem.color.SpiritMuted
import com.yonababy.core.designsystem.color.SpiritRose
import com.yonababy.core.designsystem.color.SpiritRoseWash

private val Tile = RoundedCornerShape(22.dp)

@Composable
fun ContentHubScreen(
    state: UiState,
    onSpirit: () -> Unit,
    onDaily: () -> Unit,
    onJournal: () -> Unit,
    onWeek: () -> Unit,
    onProfile: () -> Unit,
    onNotifications: () -> Unit,
    onEditDate: () -> Unit,
) {
    val week = state.pregnancy?.week
    val sizeLine = contentSizeLine(state.homeComparison, state.preferences.growth)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) {
        ContentHeader(state.name, week, onNotifications, onProfile)
        Box(Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.manevi_yolculuk),
                contentDescription = "Karşılama görseli",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(250.dp),
            )
            MessageCard(
                contentMessageLine(state.dailyItem?.summary, state.dailyItem?.body, state.dailyNotice),
                Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp).offset(y = 36.dp),
                onDaily,
            )
        }
        Spacer(Modifier.height(52.dp))
        Column(
            Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Hızlı Erişim", color = SpiritInk, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AccessTile("Haftalık\nGelişim", R.drawable.ic_filiz, false, Modifier.weight(1f), onWeek)
                AccessTile("Manevi\nYolculuk", R.drawable.ic_lotus, true, Modifier.weight(1f), onSpirit)
                AccessTile("Anı\nDefteri", R.drawable.ic_book, false, Modifier.weight(1f), onJournal)
            }
            Text("Bu Hafta", color = SpiritInk, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            WeekCard(week, sizeLine, if (week == null) onEditDate else onWeek)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ContentHeader(name: String, week: Int?, onNotifications: () -> Unit, onProfile: () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Merhaba", color = SpiritMuted, fontSize = 16.sp)
                Text(
                    name,
                    color = SpiritInk,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onNotifications) {
                Icon(Icons.Outlined.Notifications, contentDescription = "Bildirimler", tint = SpiritInk)
            }
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .border(1.dp, SpiritRoseWash, CircleShape)
                    .clickable(onClick = onProfile)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Profil"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = SpiritRose)
            }
        }
        Text(
            if (week == null) "Gebelik haftası henüz yok" else "$week. haftasındasın",
            color = SpiritMuted,
            fontSize = 16.sp,
        )
    }
}

@Composable
private fun MessageCard(text: String, modifier: Modifier, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = Tile,
        color = White,
        shadowElevation = 8.dp,
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    ImageVector.vectorResource(R.drawable.ic_filiz),
                    contentDescription = null,
                    tint = SpiritRose,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Bugünün mesajı", color = SpiritInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(text, color = SpiritMuted, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                ImageVector.vectorResource(R.drawable.ic_right),
                contentDescription = null,
                tint = SpiritMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AccessTile(title: String, icon: Int, highlighted: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val label = title.replace("\n", " ")
    Surface(
        onClick = onClick,
        modifier = modifier.height(132.dp).semantics { contentDescription = label },
        shape = Tile,
        color = if (highlighted) SpiritRoseWash else White,
        border = if (highlighted) null else BorderStroke(1.dp, Border),
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                ImageVector.vectorResource(icon),
                contentDescription = null,
                tint = SpiritRose,
                modifier = Modifier.size(32.dp),
            )
            Text(title, color = SpiritInk, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun WeekCard(week: Int?, sizeLine: String?, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = Tile, color = White, border = BorderStroke(1.dp, Border)) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(SpiritRoseWash),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    week?.toString() ?: "–",
                    color = SpiritRose,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (week == null) "Hafta yok" else "$week. Hafta",
                    color = SpiritInk,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    sizeLine ?: if (week == null) "Gebelik tarihi eklendiğinde hafta burada görünür." else "Bu haftanın yayımlanmış ölçüsü yok.",
                    color = SpiritMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }
            Icon(
                ImageVector.vectorResource(R.drawable.ic_right),
                contentDescription = null,
                tint = SpiritMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
