package com.yonababy.app.feature.journal.page

import androidx.compose.ui.res.stringResource

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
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
import com.yonababy.app.feature.journal.model.journalListDate
import com.yonababy.app.feature.journal.presentation.JournalEvent
import com.yonababy.app.feature.journal.state.JournalUi
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary

@Composable
internal fun JournalBoard(state: JournalUi, guest: Boolean, onEvent: (JournalEvent) -> Unit, onBack: () -> Unit) {
    val copyCommonRetry = stringResource(R.string.common_retry)
    val empty = !state.loading && state.error == null && state.items.isEmpty()
    Column(Modifier.fillMaxSize().background(Page)) {
        ScreenToolbar(stringResource(R.string.my_journal), onBack, inset = false)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                stringResource(R.string.gentle_moments_journey_live_here),
                color = TextSecondary,
                fontSize = 16.sp,
                lineHeight = 22.sp,
            )
            PrimaryButton(stringResource(R.string.add_new_memory), enabled = !state.loading) { onEvent(JournalEvent.StartCreate) }
            if (guest) {
                Text(
                    stringResource(R.string.memories_stay_guest_account_if_create),
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }
            if (state.loading && state.items.isEmpty()) {
                CircularProgressIndicator(color = Fuchsia)
            }
            state.error?.let {
                Text(it, color = ErrorRed, fontSize = 16.sp)
                SecondaryButton(copyCommonRetry) { onEvent(JournalEvent.Load()) }
            }
            if (empty) {
                Text(stringResource(R.string.do_not_have_memory_yet), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.would_like_write_about_day), color = TextSecondary, fontSize = 16.sp, lineHeight = 24.sp)
            }
            state.items.forEachIndexed { index, entry ->
                JournalMemoryCard(entry.displayTitle, journalListDate(entry.entryDate), entry.body.ifBlank { entry.preview }, index, state.thumbs[entry.id]) {
                    onEvent(JournalEvent.Open(entry))
                }
            }
            if (state.hasMore) {
                SecondaryButton(stringResource(R.string.see_more), enabled = !state.loading) { onEvent(JournalEvent.Load(false)) }
            }
        }
    }
}

@Composable
private fun JournalMemoryCard(title: String, date: String, preview: String, index: Int, thumb: ByteArray?, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        color = Page,
        border = BorderStroke(1.dp, Border),
        modifier = Modifier.fillMaxWidth().semantics { role = Role.Button; contentDescription = title },
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(FuchsiaWash).padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(14.dp))
                    Text(date, color = Fuchsia, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(20.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                thumb?.let { JournalPhotoThumb(it, 24.dp, null) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (preview.isNotBlank()) {
                        Text(preview, color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                Icon(
                    painterResource(journalArt(index)),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(72.dp),
                )
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
internal fun JournalPhotoThumb(bytes: ByteArray, size: Dp, description: String?, large: Boolean = false) {
    val bitmap = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) } ?: return
    Image(
        bitmap.asImageBitmap(),
        contentDescription = description,
        modifier = if (large) {
            Modifier.fillMaxWidth().heightIn(max = size).clip(RoundedCornerShape(16.dp))
        } else {
            Modifier.size(size).clip(RoundedCornerShape(4.dp))
        },
        contentScale = if (large) ContentScale.Fit else ContentScale.Crop,
    )
}

private fun journalArt(index: Int): Int = when (index % 3) {
    0 -> R.drawable.journal_art_hearts
    1 -> R.drawable.journal_art_feet
    else -> R.drawable.journal_art_letter
}
