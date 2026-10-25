package com.yonababy.app.feature.notification.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.BadgeLabel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.feature.notification.model.NoticeDay
import com.yonababy.app.feature.notification.model.inboxClearPrompt
import com.yonababy.app.feature.notification.model.inboxMatchesType
import com.yonababy.app.feature.notification.model.noticeClock
import com.yonababy.app.feature.notification.model.noticeDay
import com.yonababy.app.feature.notification.model.noticeDayLabel
import com.yonababy.app.feature.notification.model.noticeKindLabel
import com.yonababy.app.feature.notification.presentation.NotificationActions
import com.yonababy.app.feature.notification.state.NotificationCenterState
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.QuietLink
import com.yonababy.app.ui.White

private val typeFilters get() = listOf(
    null to localized("common_all"),
    "DAILY_CONTENT" to localized("loc_inboxboard_gunluk"),
    "WEEKLY_PREGNANCY" to localized("loc_screenchrome_gebelik"),
    "SPIRITUAL" to localized("loc_topleveldestination_manevi"),
    "CARE" to localized("loc_settingsscreens_bakim"),
    "FORUM" to localized("loc_inboxboard_forum"),
    "SUBSCRIPTION" to localized("loc_inboxboard_abonelik"),
    "SYSTEM" to localized("loc_spiritpages_sistem"),
    "SECURITY" to localized("loc_inboxboard_guvenlik"),
    "ACCOUNT" to localized("loc_inboxboard_hesap"),
)

private val dayOrder = listOf(NoticeDay.Today, NoticeDay.Yesterday, NoticeDay.Earlier)
private val cardShape = RoundedCornerShape(16.dp)
private val chipShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotificationInboxScreen(
    state: NotificationCenterState,
    actions: NotificationActions,
    onOpen: (String) -> Boolean,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onSettings: () -> Unit,
) {
    val copyDeleteNotification = stringResource(R.string.delete_notification)
    val copySureWantDeleteNotification1 = stringResource(R.string.sure_want_delete_notification)
    val copyCommonDelete2 = stringResource(R.string.common_delete)
    val copyCommonCancel3 = stringResource(R.string.common_cancel)
    val visible = state.items.filter { inboxMatchesType(it.type, state.typeFilter) }
    val detail = state.items.find { it.id == state.detailId }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var deleteBusy by remember { mutableStateOf(false) }
    if (detail != null) {
        BackHandler(onBack = actions::closeDetail)
        NoticeDetail(detail, actions::closeDetail)
        return
    }
    Box(Modifier.fillMaxSize().background(White)) {
        Column(Modifier.fillMaxSize()) {
            InboxHeader(
                unread = state.unreadCount,
                canMarkAll = !state.loading && (state.unreadCount > 0 || state.items.any { !it.isRead }),
                canClear = visible.isNotEmpty() && !state.loading,
                onBack = onBack,
                onSettings = onSettings,
                onMarkAll = actions::markAll,
                onClear = { confirmClear = true },
            )
            InboxFilters(state, actions)
            state.error?.takeIf { state.items.isNotEmpty() }?.let {
                Text(it, style = BodySmall, color = ErrorRed, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.loading && state.items.isEmpty() -> InboxSkeleton()
                    state.items.isEmpty() && state.error != null -> InboxError(onRetry = actions::open)
                    visible.isEmpty() -> EmptyInbox(filtered = state.typeFilter != null || state.unreadOnly)
                    else -> InboxList(visible, actions, onOpen) { pendingDelete = it }
                }
            }
            BannerAd()
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp))
    }
    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { if (!deleteBusy) pendingDelete = null },
            title = { Text(copyDeleteNotification) },
            text = { Text(copySureWantDeleteNotification1) },
            confirmButton = {
                TextButton(
                    enabled = !deleteBusy,
                    onClick = {
                        if (deleteBusy) return@TextButton
                        deleteBusy = true
                        actions.dismiss(id)
                        deleteBusy = false
                        pendingDelete = null
                    },
                ) { Text(copyCommonDelete2) }
            },
            dismissButton = {
                TextButton(enabled = !deleteBusy, onClick = { pendingDelete = null }) { Text(copyCommonCancel3) }
            },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { if (!deleteBusy) confirmClear = false },
            title = { Text(stringResource(R.string.delete_all_notifications)) },
            text = { Text(inboxClearPrompt(visible.size)) },
            confirmButton = {
                TextButton(
                    enabled = !deleteBusy,
                    onClick = {
                        if (deleteBusy) return@TextButton
                        deleteBusy = true
                        actions.dismissShown(visible.map { it.id })
                        deleteBusy = false
                        confirmClear = false
                    },
                ) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(enabled = !deleteBusy, onClick = { confirmClear = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

@Composable
private fun InboxHeader(
    unread: Int,
    canMarkAll: Boolean,
    canClear: Boolean,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onMarkAll: () -> Unit,
    onClear: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = Ink)
        }
        Text(
            stringResource(R.string.notifications), style = SectionTitle,
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (unread > 0) {
            val label = if (unread > 99) "99+" else unread.toString()
            Text(
                label, style = BadgeLabel,
                color = White,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clip(CircleShape)
                    .background(Fuchsia)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
                    .semantics { contentDescription = localized("loc_inboxboard_okunmamis_bildirim", unread) },
            )
        }
        Spacer(Modifier.weight(1f))
        Box {
            IconButton(onClick = { menu = true }, enabled = canMarkAll || canClear) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.notification_actions), tint = Ink)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.mark_all_read)) },
                    enabled = canMarkAll,
                    onClick = {
                        menu = false
                        onMarkAll()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.clear_all)) },
                    enabled = canClear,
                    onClick = {
                        menu = false
                        onClear()
                    },
                )
            }
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.notification_settings), tint = Ink)
        }
    }
}

@Composable
private fun InboxFilters(state: NotificationCenterState, actions: NotificationActions) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ReadSegment(unreadOnly = state.unreadOnly, onSelect = actions::showUnread)
        TypeFilter(
            selected = state.typeFilter,
            onSelect = actions::showType,
            modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp),
        )
    }
}

@Composable
private fun TypeFilter(selected: String?, onSelect: (String?) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val label = typeFilters.firstOrNull { it.first == selected }?.second?.takeIf { selected != null } ?: "Filtre"
    val active = selected != null
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        Row(
            Modifier
                .clip(chipShape)
                .background(if (active) FuchsiaWash else White)
                .border(1.dp, if (active) Fuchsia else Border, chipShape)
                .semantics { role = Role.Button; contentDescription = localized("loc_inboxboard_filtre", label) }
                .clickable { open = true }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                label, style = BadgeLabel,
                color = if (active) Fuchsia else MutedInk,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 120.dp),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            typeFilters.forEach { (filter, name) ->
                DropdownMenuItem(
                    text = { Text(name, fontWeight = if (selected == filter) FontWeight.SemiBold else FontWeight.Normal) },
                    onClick = {
                        open = false
                        onSelect(filter)
                    },
                )
            }
        }
    }
}

@Composable
private fun ReadSegment(unreadOnly: Boolean, onSelect: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(chipShape)
            .border(1.dp, Border, chipShape)
            .height(32.dp),
    ) {
        SegmentLabel(stringResource(R.string.common_all), chosen = !unreadOnly) { onSelect(false) }
        SegmentLabel(stringResource(R.string.unread), chosen = unreadOnly) { onSelect(true) }
    }
}

@Composable
private fun SegmentLabel(label: String, chosen: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxHeight()
            .background(if (chosen) FuchsiaWash else White)
            .semantics { role = Role.Button; selected = chosen }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, style = BadgeLabel,
            color = if (chosen) Fuchsia else MutedInk,
            fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun InboxList(
    visible: List<InboxNote>,
    actions: NotificationActions,
    onOpen: (String) -> Boolean,
    onAskDelete: (String) -> Unit,
) {
    val grouped = visible.groupBy { noticeDay(it.createdAt) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        dayOrder.forEach { day ->
            val rows = grouped[day].orEmpty()
            if (rows.isEmpty()) return@forEach
            item(key = "day-${day.name}") {
                Text(
                    noticeDayLabel(day), style = ButtonLabel,
                    color = MutedInk,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
            }
            items(rows, key = { it.id }) { item ->
                SwipeNotice(onAskDelete = { onAskDelete(item.id) }) {
                    NoticeCard(item, onOpen = { actions.openItem(item.id, onOpen) }, onDelete = { onAskDelete(item.id) })
                }
            }
        }
    }
}

@Composable
private fun InboxSkeleton() {
    val copyLoadingNotifications = stringResource(R.string.loading_notifications)
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).semantics { contentDescription = copyLoadingNotifications },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(3) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(cardShape)
                    .background(FuchsiaWash),
            )
        }
    }
}

@Composable
private fun InboxError(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.notifications_could_not_loaded), style = SectionTitle, color = Ink)
        Spacer(Modifier.height(8.dp))
        QuietLink(stringResource(R.string.common_retry), onClick = onRetry)
    }
}

@Composable
private fun EmptyInbox(filtered: Boolean) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.Notifications, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            if (filtered) localized("loc_inboxboard_bu_suzgecte_bildirim_yok") else localized("loc_inboxboard_henuz_bildirimin_yok"), style = SectionTitle,
            color = Ink,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (filtered) localized("loc_inboxboard_baska_bir_tur_secebilirsin") else localized("loc_inboxboard_yeni_bildirimlerin_burada_gorunecek"), style = Body,
            color = MutedInk,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeNotice(onAskDelete: () -> Unit, content: @Composable () -> Unit) {
    val copyCommonDelete = stringResource(R.string.common_delete)
    val askDelete = rememberUpdatedState(onAskDelete)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                askDelete.value()
            }
            false
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().clip(cardShape).background(ErrorRed).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(copyCommonDelete, color = White, fontWeight = FontWeight.SemiBold)
            }
        },
        content = { content() },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoticeCard(item: InboxNote, onOpen: () -> Unit, onDelete: () -> Unit) {
    val whenLabel = noticeClock(item.createdAt)
    var menu by remember { mutableStateOf(false) }
    val description = buildString {
        append(noticeKindLabel(item.type))
        append(". ")
        append(item.title)
        if (!item.isRead) append(localized("loc_inboxboard_okunmamis"))
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = description }
            .combinedClickable(onClick = onOpen, onLongClick = onDelete),
        shape = cardShape,
        color = if (item.isRead) White else FuchsiaWash,
        border = BorderStroke(1.dp, if (item.isRead) Border else FuchsiaWash),
    ) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            if (!item.isRead) {
                Box(Modifier.width(3.dp).fillMaxHeight().background(Fuchsia))
            }
            Row(Modifier.weight(1f).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(White).border(1.dp, Border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(noticeIcon(item.type), contentDescription = noticeKindLabel(item.type), tint = Fuchsia, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            item.title, style = BodyLarge,
                            color = Ink,
                            fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box {
                            IconButton(onClick = { menu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_delete), tint = MutedInk)
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.common_delete)) },
                                    onClick = {
                                        menu = false
                                        onDelete()
                                    },
                                )
                            }
                        }
                    }
                    if (item.body.isNotBlank()) {
                        Text(item.body, style = BodySmall, color = MutedInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (whenLabel.isNotEmpty()) {
                        Text(whenLabel, style = Caption, color = MutedInk, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeDetail(item: InboxNote, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(White).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = Ink)
        }
        Text(noticeKindLabel(item.type), style = ButtonLabel, color = Fuchsia)
        Text(item.title, style = ScreenTitle, color = Ink)
        val whenLabel = noticeClock(item.createdAt)
        if (whenLabel.isNotEmpty()) {
            Text(whenLabel, style = BodySmall, color = MutedInk)
        }
        Text(item.body, style = BodyLarge, color = Ink)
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
