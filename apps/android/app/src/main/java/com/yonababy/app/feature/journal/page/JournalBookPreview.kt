package com.yonababy.app.feature.journal.page

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalDateLabel
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.model.journalTypeLabel
import com.yonababy.app.feature.journal.model.journalWeekLabel
import com.yonababy.app.feature.journal.state.JournalUi
import com.yonababy.app.ui.*
import com.yonababy.core.designsystem.theme.*

/**
 * A live, read-only preview built from the journal list state.
 * Paging is explicit: loaded entries are shown, never represented as the complete book.
 */
@Composable
internal fun JournalBookPreview(
    state: JournalUi,
    babyName: String?,
    onClose: () -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (JournalEntry) -> Unit,
    onCreate: () -> Unit,
) {
    val entries = state.items.sortedWith(compareBy<JournalEntry> { it.entryDate }.thenBy { it.createdAt })
    Column(Modifier.fillMaxSize().background(Page)) {
        ScreenToolbar(stringResource(R.string.journal_book_title), onClose, inset = false)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Surface(
                    color = FuchsiaWash,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.journal_book_brand), style = BodySmall, color = DeepFuchsia)
                        Text(
                            babyName?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.journal_book_named_title, it) }
                                ?: stringResource(R.string.journal_book_default_title),
                            style = ScreenTitle, color = TextPrimary,
                        )
                        Text(stringResource(R.string.journal_book_cover_note), style = BodyLarge, color = TextSecondary)
                        Text(stringResource(if (state.hasMore) R.string.journal_book_count_more else R.string.journal_book_count, entries.size),
                            style = BodySmall, color = DeepFuchsia)
                    }
                }
            }
            if (entries.isEmpty() && !state.loading) {
                item {
                    Text(stringResource(R.string.journal_book_empty), style = CardTitle, color = TextPrimary)
                    PrimaryButton(stringResource(R.string.journal_book_first_memory), onClick = onCreate)
                }
            }
            items(entries, key = { it.id }) { entry ->
                Surface(
                    onClick = { onOpen(entry) },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFFFFFFF),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color(0xFFF0E0DA)),
                    shadowElevation = 2.dp,
                ) {
                    Column(
                        Modifier.padding(horizontal = 20.dp, vertical = 24.dp).background(Color.White),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(stringResource(R.string.journal_book_page_brand), style = BodySmall, color = DeepFuchsia)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(journalDateLabel(entry.entryDate, true), style = BodySmall, color = TextSecondary)
                            journalWeekLabel(entry.pregnancyWeek, entry.pregnancyDay, false)?.let {
                                Text(it, style = BodySmall, color = DeepFuchsia)
                            }
                        }
                        Text(entry.title?.takeIf { it.isNotBlank() } ?: entry.displayTitle,
                            style = ScreenTitle, color = TextPrimary)
                        Text(journalTypeLabel(entry.entryType), style = BodySmall, color = DeepFuchsia)
                        journalMoodLabel(entry.mood)?.let {
                            Text(stringResource(R.string.journal_book_mood, it), style = BodySmall, color = DeepFuchsia)
                        }
                        state.thumbs[entry.id]?.let { bytes ->
                            JournalPhotoThumb(bytes, 100.dp, entry.displayTitle, large = true)
                        }
                        val story = entry.body.ifBlank { entry.preview }
                        if (story.isNotBlank()) {
                            Text(story, style = BodyLarge, color = TextPrimary,
                                maxLines = 10, overflow = TextOverflow.Ellipsis)
                        }
                        Text(stringResource(R.string.journal_book_read_page), style = BodySmall, color = DeepFuchsia)
                    }
                }
            }
            if (state.loading) {
                item { CircularProgressIndicator(color = DeepFuchsia) }
            }
            state.error?.let { error ->
                item { Text(error, style = BodySmall, color = ErrorRed) }
            }
            if (state.hasMore) {
                item { SecondaryButton(stringResource(R.string.journal_book_load_more), enabled = !state.loading, onClick = onLoadMore) }
            }
            if (entries.isNotEmpty()) {
                item { SecondaryButton(stringResource(R.string.journal_book_new_memory), onClick = onCreate) }
            }
            item {
                Text(stringResource(R.string.journal_book_disclaimer),
                    style = BodySmall, color = TextSecondary)
            }
        }
    }
}
