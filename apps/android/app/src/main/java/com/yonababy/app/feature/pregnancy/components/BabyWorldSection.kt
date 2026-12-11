package com.yonababy.app.feature.pregnancy.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.home.page.homePressable
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalListDate
import com.yonababy.app.feature.journal.page.decodeJournalPreview
import com.yonababy.app.feature.journal.state.WeekMemoryUi
import com.yonababy.core.designsystem.color.HomeCalendar
import com.yonababy.core.designsystem.color.HomeHealth
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.BadgeLabel
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeSectionTitle

@Composable
fun BabyWorldSection(
    babyName: String?,
    memories: WeekMemoryUi,
    onChooseName: () -> Unit,
    onOpenJournal: () -> Unit,
    onAddMemory: () -> Unit,
    onOpenMemory: (JournalEntry) -> Unit,
    onOpenMemories: () -> Unit,
    onRetryMemories: () -> Unit,
) {
    val name = babyName?.trim().orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.baby_world_title), style = HomeSectionTitle, color = HomeText, modifier = Modifier.semantics { heading() })
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BabyWorldFeatureCard(
                stringResource(R.string.world_names),
                if (name.isEmpty()) stringResource(R.string.world_names_note) else stringResource(R.string.world_names_chosen, name),
                R.drawable.ic_home_book, HomeCalendar, listOf(HomeSurfaceLavender, Color(0xFFDCC8F2)), Modifier.weight(1f), onChooseName,
            )
            BabyWorldFeatureCard(
                stringResource(R.string.world_journal), stringResource(R.string.world_journal_note),
                R.drawable.ic_home_journal, HomeHealth, listOf(HomeSurfacePink, Color(0xFFF6C6DB)), Modifier.weight(1f), onOpenJournal,
            )
        }
        MemoryCard(memories, onAddMemory, onOpenMemory, onOpenMemories, onRetryMemories)
    }
}

@Composable
private fun BabyWorldFeatureCard(title: String, note: String, icon: Int, tint: Color, wash: List<Color>, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .fillMaxHeight()
            .homePressable(RoundedCornerShape(20.dp), onClick = onClick)
            .background(Brush.linearGradient(wash))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(44.dp))
        Text(title, style = CardTitle, color = HomeText)
        Text(note, style = BodySmall, color = HomeTextSecondary, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = tint, modifier = Modifier.align(Alignment.End).size(20.dp))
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
            .homeSurface(RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = ButtonLabel, color = HomeText, maxLines = 2, overflow = TextOverflow.Ellipsis)
        when {
            memories.loading && latest == null -> Text(stringResource(R.string.development_note_loading), style = BodySmall, color = HomeTextSecondary)
            memories.failed && latest == null -> {
                Text(stringResource(R.string.cannot_loaded_right_now), style = BodySmall, color = HomeTextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                LinkText(stringResource(R.string.common_retry), onRetry)
            }
            latest == null -> {
                Text(note, style = BodySmall, color = HomeTextSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
                LinkText(stringResource(R.string.baby_memory_add), onAdd)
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
                        Text(latest.displayTitle, style = CardTitle, color = HomeText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(journalListDate(latest.entryDate), style = BadgeLabel, color = HomePrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (preview.isNotBlank()) {
                            Text(preview, style = BodySmall, color = HomeTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (memories.items.size > 1 || memories.hasMore) {
                    LinkText(stringResource(R.string.baby_memories_all), onOpenAll)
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
