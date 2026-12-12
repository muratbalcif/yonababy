package com.yonababy.app.feature.journal.page

import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomePrimaryDark
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.theme.HomeSectionTitle
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.app.feature.pregnancy.components.LinkText
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.model.journalMetaLine
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.app.feature.auth.page.OnboardingBrush
import com.yonababy.app.feature.auth.page.OnboardingBack
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalTypeLabel
import com.yonababy.app.feature.journal.presentation.JournalEvent
import com.yonababy.app.feature.journal.state.JournalUi
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall

@Composable
internal fun JournalBoard(
    state: JournalUi,
    guest: Boolean,
    onEvent: (JournalEvent) -> Unit,
    onBack: () -> Unit,
    onBookPreview: () -> Unit = {}
) {
    val empty = !state.loading && state.error == null && state.items.isEmpty()
    Column(Modifier.fillMaxSize().background(OnboardingBrush)) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OnboardingBack(true, onBack)
                    Text(
                        stringResource(R.string.world_journal), style = HeroTitle, color = HomeText,
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                    )
                    Text(stringResource(R.string.gentle_moments_journey_live_here), style = BodyLarge, color = HomeTextSecondary)
                    if (state.items.isNotEmpty()) LinkText(stringResource(R.string.journal_book_open), onBookPreview)
                }
            }
            if (state.loading && state.items.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().heightIn(min = 160.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = HomePrimary)
                    }
                }
            }
            state.error?.let { message ->
                item {
                    JournalCard {
                        Text(message, style = BodyLarge, color = ErrorRed)
                        SecondaryButton(stringResource(R.string.common_retry)) { onEvent(JournalEvent.Load()) }
                    }
                }
            }
            if (empty) {
                item {
                    JournalCard(Alignment.CenterHorizontally) {
                        Image(painterResource(R.drawable.journal_art_letter), contentDescription = null, modifier = Modifier.height(96.dp))
                        Text(stringResource(R.string.do_not_have_memory_yet), style = HomeSectionTitle, color = HomeText, textAlign = TextAlign.Center)
                        Text(stringResource(R.string.would_like_write_about_day), style = BodyLarge, color = HomeTextSecondary, textAlign = TextAlign.Center)
                    }
                }
            }
            items(state.items, key = { it.id }) { entry ->
                JournalMemoryCard(entry, state.thumbs[entry.id]) { onEvent(JournalEvent.Open(entry)) }
            }
            if (state.hasMore) {
                item {
                    SecondaryButton(stringResource(R.string.see_more), enabled = !state.loading) { onEvent(JournalEvent.Load(false)) }
                }
            }
            if (guest) {
                item {
                    Text(stringResource(R.string.memories_stay_guest_account_if_create), style = BodySmall, color = HomeTextSecondary)
                }
            }
        }
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            PrimaryButton(stringResource(R.string.add_new_memory), enabled = !state.loading) { onEvent(JournalEvent.StartCreate) }
        }
    }
}

internal val JournalCardShape = RoundedCornerShape(20.dp)

@Composable
internal fun JournalCard(align: Alignment.Horizontal = Alignment.Start, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().homeSurface(JournalCardShape).padding(16.dp),
        horizontalAlignment = align,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
internal fun JournalTag(label: String) {
    Text(
        label, style = HomeLabel, color = HomePrimaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clip(CircleShape).background(HomeSurfacePink).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun JournalMemoryCard(entry: JournalEntry, thumb: ByteArray?, onOpen: () -> Unit) {
    val title = entry.displayTitle
    val preview = entry.body.ifBlank { entry.preview }
    Row(
        Modifier
            .fillMaxWidth()
            .homeSurface(JournalCardShape)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (thumb != null) JournalPhotoThumb(thumb, 64.dp, null)
        else Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(if (entry.entryType == "letter") HomeSurfaceLavender else HomeSurfacePink),
            contentAlignment = Alignment.Center,
        ) {
            Icon(journalTypeIcon(entry.entryType), contentDescription = journalTypeLabel(entry.entryType), tint = HomePrimary, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(journalMetaLine(entry), style = HomeLabel, color = HomePrimary)
            Text(title, style = CardTitle, color = HomeText, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (preview.isNotBlank() && preview != title) {
                Text(preview, style = BodySmall, color = HomeTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            journalMoodLabel(entry.mood)?.takeIf { it != title }?.let { JournalTag(it) }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = HomeTextSecondary,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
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
                .heightIn(max = size)
                .aspectRatio(bitmap.width.toFloat() / bitmap.height)
                .clip(RoundedCornerShape(16.dp))
        } else {
            Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        },
        contentScale = if (large) ContentScale.Fit else ContentScale.Crop,
    )
}

private fun journalTypeIcon(type: String): ImageVector = when (type) {
    "letter" -> Icons.Outlined.MailOutline
    "feeling" -> Icons.Outlined.FavoriteBorder
    else -> Icons.Outlined.Create
}
