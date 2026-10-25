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
        ScreenToolbar("Hatıra Kitabım", onClose, inset = false)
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
                        Text("♡  YONABABY", style = BodySmall, color = DeepFuchsia)
                        Text(
                            babyName?.takeIf { it.isNotBlank() }?.let { "$it için hatıralar" }
                                ?: "Bebeğimin Hikâyesi",
                            style = ScreenTitle, color = TextPrimary,
                        )
                        Text("Sen büyürken biriktirdiğimiz güzel anlar…", style = BodyLarge, color = TextSecondary)
                        Text("${entries.size} anı yüklendi" + if (state.hasMore) " · Daha fazla sayfa var" else "",
                            style = BodySmall, color = DeepFuchsia)
                    }
                }
            }
            if (entries.isEmpty() && !state.loading) {
                item {
                    Text("Kitabının ilk sayfası henüz yazılmadı.", style = CardTitle, color = TextPrimary)
                    PrimaryButton("İlk anımı yaz", onClick = onCreate)
                }
            }
            items(entries, key = { it.id }) { entry ->
                Surface(
                    onClick = { onOpen(entry) },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFFFFCF8),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color(0xFFF0E0DA)),
                    shadowElevation = 2.dp,
                ) {
                    Column(
                        Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("♡  BEBEĞİMİN HİKÂYESİ", style = BodySmall, color = DeepFuchsia)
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
                            Text("♡  $it", style = BodySmall, color = DeepFuchsia)
                        }
                        state.thumbs[entry.id]?.let { bytes ->
                            JournalPhotoThumb(bytes, 250.dp, entry.displayTitle, large = true)
                        }
                        val story = entry.body.ifBlank { entry.preview }
                        if (story.isNotBlank()) {
                            Text(story, style = BodyLarge, color = TextPrimary,
                                maxLines = 10, overflow = TextOverflow.Ellipsis)
                        }
                        Text("Sayfayı aç ve tamamını oku  →", style = BodySmall, color = DeepFuchsia)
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
                item { SecondaryButton("Sonraki sayfaları yükle", enabled = !state.loading, onClick = onLoadMore) }
            }
            if (entries.isNotEmpty()) {
                item { SecondaryButton("Yeni bir anı ekle", onClick = onCreate) }
            }
            item {
                Text("Canlı önizleme, kayıtlı anılarını gösterir. PDF kitap tasarımı farklı olabilir.",
                    style = BodySmall, color = TextSecondary)
            }
        }
    }
}
