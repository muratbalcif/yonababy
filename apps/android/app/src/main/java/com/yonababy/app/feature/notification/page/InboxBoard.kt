package com.yonababy.app.feature.notification.page

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.feature.notification.model.inboxMatchesType
import com.yonababy.app.feature.notification.model.noticeClock
import com.yonababy.app.feature.notification.model.noticeKindLabel
import com.yonababy.app.feature.notification.viewmodel.NotificationViewModel
import com.yonababy.app.ui.Clay
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.QuietLink
import com.yonababy.app.ui.SurfaceWhite
import com.yonababy.app.ui.White

private val typeFilters = listOf(
    null to "Tümü",
    "DAILY_CONTENT" to "Günlük",
    "WEEKLY_PREGNANCY" to "Gebelik",
    "SPIRITUAL" to "Manevi",
    "CARE" to "Bakım",
    "FORUM" to "Forum",
    "SUBSCRIPTION" to "Abonelik",
    "SYSTEM" to "Sistem",
    "SECURITY" to "Güvenlik",
    "ACCOUNT" to "Hesap",
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotificationInboxScreen(model: NotificationViewModel, onOpen: (String) -> Boolean) {
    val state by model.state.collectAsState()
    val visible = state.items.filter { inboxMatchesType(it.type, state.typeFilter) }
    val detail = state.items.find { it.id == state.detailId }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { model.open() }
    if (detail != null) {
        BackHandler(onBack = model::closeDetail)
        NoticeDetail(detail, model::closeDetail)
        return
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuietLink("Tümünü okundu işaretle", enabled = state.items.any { !it.isRead } && !state.loading, onClick = model::markAll)
            if (visible.isNotEmpty()) {
                QuietLink("Tümünü temizle", enabled = !state.loading) { confirmClear = true }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            typeFilters.forEach { (filter, label) ->
                val chosen = state.typeFilter == filter
                Text(
                    label,
                    color = if (chosen) Clay else MutedInk,
                    fontSize = 14.sp,
                    fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .semantics { role = Role.Button; selected = chosen }
                        .combinedClickable(onClick = { model.showType(filter) })
                        .padding(vertical = 4.dp),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(chosen = !state.unreadOnly, label = "Tümü") { model.showUnread(false) }
            FilterChip(chosen = state.unreadOnly, label = "Okunmamış") { model.showUnread(true) }
        }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 15.sp) }
        when {
            state.loading && visible.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Clay)
            }
            visible.isEmpty() && state.error != null -> QuietLink("Tekrar dene", onClick = model::open)
            visible.isEmpty() -> EmptyInbox(filtered = state.typeFilter != null || state.unreadOnly)
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(visible, key = { it.id }) { item ->
                    SwipeNotice(item, onDismiss = { model.dismiss(item.id) }) {
                        NoticeCard(
                            item,
                            onOpen = { model.openItem(item.id, onOpen) },
                            onDelete = { pendingDelete = item.id },
                        )
                    }
                }
            }
        }
    }
    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Bildirimi sil") },
            text = { Text("Bu bildirim listeden kalkar.") },
            confirmButton = {
                TextButton(onClick = {
                    model.dismiss(id)
                    pendingDelete = null
                }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Vazgeç") } },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Tümünü temizle") },
            text = { Text("Görünen bildirimler listeden kalkar.") },
            confirmButton = {
                TextButton(onClick = {
                    model.dismissShown(visible.map { it.id })
                    confirmClear = false
                }) { Text("Temizle") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Vazgeç") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FilterChip(chosen: Boolean, label: String, onClick: () -> Unit) {
    Text(
        label,
        color = if (chosen) Clay else MutedInk,
        fontSize = 14.sp,
        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .semantics { role = Role.Button; selected = chosen }
            .combinedClickable(onClick = onClick)
            .padding(vertical = 4.dp),
    )
}

@Composable
private fun EmptyInbox(filtered: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Notifications, contentDescription = null, tint = Clay, modifier = Modifier.size(36.dp))
        Text(
            if (filtered) "Bu süzgeçte bildirim yok" else "Henüz bildirimin yok",
            color = Ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            if (filtered) "Başka bir tür seçebilirsin." else "Yeni bildirimler burada görünecek.",
            color = MutedInk,
            fontSize = 15.sp,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeNotice(item: InboxNote, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDismiss()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(ErrorRed).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text("Sil", color = White, fontWeight = FontWeight.SemiBold)
            }
        },
        content = { content() },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoticeCard(item: InboxNote, onOpen: () -> Unit, onDelete: () -> Unit) {
    val whenLabel = noticeClock(item.createdAt)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onOpen, onLongClick = onDelete),
        shape = RoundedCornerShape(16.dp),
        color = if (item.isRead) SurfaceWhite else FuchsiaWash,
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(noticeIcon(item.type), contentDescription = noticeKindLabel(item.type), tint = Clay, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        item.title,
                        color = Ink,
                        fontSize = 16.sp,
                        fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!item.isRead) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Fuchsia)
                                .semantics { contentDescription = "Okunmamış" },
                        )
                    }
                }
                if (item.body.isNotBlank()) {
                    Text(item.body, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (whenLabel.isNotEmpty()) {
                    Text(whenLabel, color = MutedInk, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun NoticeDetail(item: InboxNote, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuietLink("Geri", onClick = onBack)
        Text(noticeKindLabel(item.type), color = Clay, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(item.title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        val whenLabel = noticeClock(item.createdAt)
        if (whenLabel.isNotEmpty()) {
            Text(whenLabel, color = MutedInk, fontSize = 14.sp)
        }
        Text(item.body, color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
    }
}

private fun noticeIcon(type: String): ImageVector = when (type) {
    "WEEKLY_PREGNANCY" -> Icons.Outlined.FavoriteBorder
    "SPIRITUAL" -> Icons.Outlined.Favorite
    "SUBSCRIPTION" -> Icons.Outlined.Star
    "SYSTEM" -> Icons.Outlined.Info
    "SECURITY" -> Icons.Outlined.Lock
    "ACCOUNT" -> Icons.Outlined.Person
    else -> if (type.startsWith("FORUM_")) Icons.AutoMirrored.Outlined.List else Icons.Outlined.Notifications
}
