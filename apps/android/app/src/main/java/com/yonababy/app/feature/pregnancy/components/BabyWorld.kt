package com.yonababy.app.feature.pregnancy.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap
import com.yonababy.app.R
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalListDate
import com.yonababy.app.feature.journal.page.decodeJournalPreview
import com.yonababy.app.feature.journal.state.WeekMemoryUi
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.White
import com.yonababy.core.designsystem.color.WatchInk
import com.yonababy.core.designsystem.color.WatchMuted

private val worldCard = RoundedCornerShape(22.dp)

@Composable
fun BabyWorld(
    babyName: String?,
    memories: WeekMemoryUi,
    onChooseName: () -> Unit,
    onAddMemory: () -> Unit,
    onOpenMemory: (JournalEntry) -> Unit,
    onOpenMemories: () -> Unit,
    onRetryMemories: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.baby_world_title),
            color = WatchInk,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        NameCard(babyName, onChooseName)
        MemoryCard(memories, onAddMemory, onOpenMemory, onOpenMemories, onRetryMemories)
    }
}

@Composable
private fun NameCard(babyName: String?, onChooseName: () -> Unit) {
    val name = babyName?.trim().orEmpty()
    val title = stringResource(R.string.baby_name_title)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(2.dp, worldCard, ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.08f))
            .clip(worldCard)
            .background(White)
            .border(1.dp, Border, worldCard)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, color = WatchMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (name.isEmpty()) {
            Text(
                stringResource(R.string.baby_name_empty),
                color = WatchInk,
                fontSize = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val choose = stringResource(R.string.baby_name_choose)
            Text(
                choose,
                color = Fuchsia,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onChooseName)
                    .semantics { role = Role.Button; contentDescription = choose },
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    color = WatchInk,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onChooseName) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.common_edit), tint = Fuchsia)
                }
            }
        }
    }
}

@Composable
private fun MemoryCard(
    memories: WeekMemoryUi,
    onAdd: () -> Unit,
    onOpen: (JournalEntry) -> Unit,
    onOpenAll: () -> Unit,
    onRetry: () -> Unit,
) {
    val title = stringResource(R.string.baby_week_memory)
    val note = stringResource(R.string.baby_week_memory_note)
    val latest = memories.items.firstOrNull()
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(2.dp, worldCard, ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.08f))
            .clip(worldCard)
            .background(White)
            .border(1.dp, Border, worldCard)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = WatchInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        when {
            memories.loading && latest == null -> Text(stringResource(R.string.development_note_loading), color = WatchMuted, fontSize = 14.sp)
            memories.failed && latest == null -> {
                Text(stringResource(R.string.cannot_loaded_right_now), color = WatchMuted, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                val retry = stringResource(R.string.common_retry)
                Text(
                    retry,
                    color = Fuchsia,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onRetry).semantics { role = Role.Button; contentDescription = retry },
                )
            }
            latest == null -> {
                Text(note, color = WatchMuted, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                val add = stringResource(R.string.baby_memory_add)
                Text(
                    add,
                    color = Fuchsia,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onAdd).semantics { role = Role.Button; contentDescription = add },
                )
            }
            else -> {
                val preview = latest.preview.ifBlank { latest.body }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(latest) }
                        .semantics { role = Role.Button; contentDescription = latest.displayTitle },
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    memories.thumb?.let { bytes -> MemoryThumb(bytes, latest.displayTitle) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(latest.displayTitle, color = WatchInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(journalListDate(latest.entryDate), color = Fuchsia, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (preview.isNotBlank()) {
                            Text(preview, color = WatchMuted, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (memories.items.size > 1 || memories.hasMore) {
                    val all = stringResource(R.string.baby_memories_all)
                    Text(
                        all,
                        color = Fuchsia,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onOpenAll).semantics { role = Role.Button; contentDescription = all },
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoryThumb(bytes: ByteArray, description: String) {
    val bitmap = remember(bytes) { decodeJournalPreview(bytes, 256) } ?: return
    Image(
        bitmap.asImageBitmap(),
        contentDescription = description,
        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
        contentScale = ContentScale.Fit,
    )
}
