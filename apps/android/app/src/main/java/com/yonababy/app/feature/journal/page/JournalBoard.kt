package com.yonababy.app.feature.journal.page

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalListBadge
import com.yonababy.app.feature.journal.model.journalTypeLabel
import com.yonababy.app.feature.journal.model.journalWeekLabel
import com.yonababy.app.feature.journal.presentation.JournalEvent
import com.yonababy.app.feature.journal.state.JournalUi
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.BadgeLabel

@Composable
internal fun JournalBoard(
    state: JournalUi,
    guest: Boolean,
    onEvent: (JournalEvent) -> Unit,
    onBack: () -> Unit,
    onBookPreview: () -> Unit = {}
) {
    val copyCommonRetry = stringResource(R.string.common_retry)
    val empty = !state.loading && state.error == null && state.items.isEmpty()
    Column(Modifier
        .fillMaxSize()
        .background(Page)) {
        ScreenToolbar(stringResource(R.string.my_journal), onBack, inset = false)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.gentle_moments_journey_live_here), style = BodyLarge,
                    color = TextSecondary,
                )

                TextButton(onClick = onBookPreview, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.journal_book_open), style = Body, color = Fuchsia)
                }
            }

            if (guest) {
                item {
                    Text(
                        stringResource(R.string.memories_stay_guest_account_if_create),
                        style = BodySmall,
                        color = TextSecondary,
                    )
                }
            }
            if (state.loading && state.items.isEmpty()) {
                item { CircularProgressIndicator(color = Fuchsia) }
            }
            state.error?.let { message ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(message, style = BodyLarge, color = ErrorRed)
                        SecondaryButton(copyCommonRetry) { onEvent(JournalEvent.Load()) }
                    }
                }
            }
            if (empty) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.do_not_have_memory_yet),
                            style = SectionTitle,
                            color = TextPrimary
                        )
                        Text(
                            stringResource(R.string.would_like_write_about_day),
                            style = BodyLarge,
                            color = TextSecondary
                        )
                        Text(
                            stringResource(R.string.journal_empty_note),
                            style = Body,
                            color = TextSecondary
                        )
                    }
                }
            }
            itemsIndexed(state.items, key = { _, entry -> entry.id }) { index, entry ->
                val date = runCatching { LocalDate.parse(entry.entryDate) }.getOrNull()
                if (index == 0 || state.items[index - 1].entryDate.take(7) != entry.entryDate.take(7)) {
                    Text(
                        date?.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))
                            ?: entry.entryDate,
                        style = CardTitle,
                        color = Fuchsia,
                        modifier = Modifier.padding(top = 12.dp, bottom = 16.dp)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        Modifier
                            .width(46.dp)
                            .padding(top = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            date?.dayOfMonth?.toString() ?: entry.entryDate,
                            style = SectionTitle,
                            color = Fuchsia
                        )
                        date?.let {
                            Text(
                                it.format(
                                    DateTimeFormatter.ofPattern(
                                        "EEE",
                                        Locale.getDefault()
                                    )
                                ), style = BadgeLabel, color = TextSecondary
                            )
                        }
                    }
                    JournalMemoryCard(entry, state.thumbs[entry.id], Modifier.weight(1f)) {
                        onEvent(
                            JournalEvent.Open(entry)
                        )
                    }
                }
            }
            if (state.hasMore) {
                item {
                    SecondaryButton(
                        stringResource(R.string.see_more),
                        enabled = !state.loading
                    ) { onEvent(JournalEvent.Load(false)) }
                }
            }

        }

        PrimaryButton(stringResource(R.string.add_new_memory), enabled = !state.loading) {
            onEvent(
                JournalEvent.StartCreate
            )
        }
    }
}

@Composable
private fun JournalMemoryCard(
    entry: JournalEntry,
    thumb: ByteArray?,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit
) {
    val title = entry.displayTitle
    val week = journalWeekLabel(entry.pregnancyWeek, entry.pregnancyDay, false)
    val preview = entry.body.ifBlank { entry.preview }
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(4.dp),
        color = Page,
        modifier = modifier
            .fillMaxWidth()
            .semantics { role = Role.Button; contentDescription = title },
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        title,
                        style = CardTitle,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    week?.let { Text(it, style = BodySmall, color = TextSecondary) }
                    Text(
                        journalListBadge(entry.entryType, entry.mood),
                        style = BodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (preview.isNotBlank()) {
                        Text(
                            preview,
                            style = BodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (thumb != null) JournalPhotoThumb(thumb, 64.dp, title)
                else Icon(
                    journalTypeIcon(entry.entryType),
                    contentDescription = journalTypeLabel(entry.entryType),
                    tint = Fuchsia,
                    modifier = Modifier.size(22.dp)
                )
            }
            HorizontalDivider(color = Border)
        }
    }
}

@Composable
internal fun JournalPhotoThumb(
    bytes: ByteArray,
    size: Dp,
    description: String?,
    large: Boolean = false
) {
    val bitmap =
        remember(bytes, large) { decodeJournalPreview(bytes, if (large) 1080 else 256) } ?: return
    Image(
        bitmap.asImageBitmap(),
        contentDescription = description,
        modifier = if (large) {
            Modifier
                .fillMaxWidth()
                .heightIn(max = size)
                .clip(RoundedCornerShape(16.dp))
        } else {
            Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        },
        contentScale = ContentScale.Fit,
    )
}

private fun journalTypeIcon(type: String): ImageVector = when (type) {
    "letter" -> Icons.Outlined.FavoriteBorder
    "feeling" -> Icons.Outlined.Star
    else -> Icons.Outlined.Create
}
