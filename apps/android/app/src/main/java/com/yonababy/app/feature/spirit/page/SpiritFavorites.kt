package com.yonababy.app.feature.spirit.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.spiritCardPreview
import com.yonababy.core.designsystem.color.Border
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.WatchInk
import com.yonababy.core.designsystem.color.WatchMuted
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.component.PrimaryButton
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.readingScale
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val SoftPink = Color(0xFFFAF1F6)
private val CardShape = RoundedCornerShape(16.dp)

private data class FavoriteChip(val key: String, val label: String)

private val favoriteChips get() = listOf(
    FavoriteChip("", localized("common_all")),
    FavoriteChip("dua", localized("loc_spiritfavorites_dualar")),
    FavoriteChip("ayet", localized("loc_spiritfavorites_ayetler")),
    FavoriteChip("editorial", localized("guide_latest")),
    FavoriteChip("zikir", localized("loc_spiritfavorites_zikirler")),
)

internal fun favoriteFilterKey(filter: String): String {
    favoriteChips.firstOrNull { it.key == filter || it.label == filter }?.let { return it.key }
    return filter
}

internal fun favoriteEmptyKey(filter: String): String {
    val key = favoriteFilterKey(filter)
    return if (key == "dua" || key == "ayet" || key == "editorial" || key == "zikir") key else ""
}

internal fun favoriteKindKey(type: String): String = when (type) {
    "dua", "ayet", "editorial", "zikir", "hadis" -> type
    else -> "other"
}

internal fun favoriteItems(items: List<SpiritItem>, filter: String, hidden: Set<String> = emptySet()): List<SpiritItem> {
    val key = favoriteFilterKey(filter)
    return items.filter { it.id !in hidden && (key.isEmpty() || it.type == key) }
}

@Composable
internal fun SpiritFavorites(
    items: List<SpiritItem>,
    scale: Float,
    filter: String,
    loading: Boolean,
    error: String?,
    onFilter: (String) -> Unit,
    onOpen: (String) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
    onExplore: () -> Unit,
    onRetry: () -> Unit,
) {
    val removed = stringResource(R.string.spirit_favorites_removed)
    val undo = stringResource(R.string.common_undo)
    val key = favoriteFilterKey(filter)
    val pending = remember { mutableStateMapOf<String, Job>() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val removeNow = rememberUpdatedState(onRemove)
    DisposableEffect(Unit) {
        onDispose {
            val leftover = pending.keys.toList()
            pending.values.forEach { it.cancel() }
            pending.clear()
            leftover.forEach { removeNow.value(it) }
        }
    }
    val visible = favoriteItems(items, key, pending.keys)
    Column(
        Modifier
            .fillMaxSize()
            .background(White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FavoriteHeading(scale, onBack)
        FavoriteFilters(key, scale, onFilter)
        SnackbarHost(snackbar)
        if (!error.isNullOrBlank()) {
            Text(error, style = BodySmall.readingScale(scale), color = com.yonababy.app.ui.ErrorRed)
        }
        when {
            loading && items.isEmpty() -> FavoriteLoading()
            visible.isEmpty() && pending.isEmpty() && items.isEmpty() && !error.isNullOrBlank() -> {
                TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.spirit_favorites_retry), style = ButtonLabel.readingScale(scale), color = Fuchsia)
                }
            }
            visible.isEmpty() && pending.isEmpty() && !loading -> FavoriteEmpty(key, scale, onExplore)
            else -> visible.forEach { item ->
                FavoriteCard(item, scale, onOpen = { onOpen(item.id) }) {
                    if (pending.containsKey(item.id)) return@FavoriteCard
                    pending[item.id] = scope.launch {
                        val result = snackbar.showSnackbar(removed, actionLabel = undo)
                        if (pending.remove(item.id) != null && result != SnackbarResult.ActionPerformed) onRemove(item.id)
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteHeading(scale: Float, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = WatchInk)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.spirit_favorites_title),
                style = SectionTitle.readingScale(scale),
                color = WatchInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.spirit_favorites_subtitle),
                style = BodySmall.readingScale(scale),
                color = WatchMuted,
            )
        }
    }
}

@Composable
private fun FavoriteFilters(key: String, scale: Float, onFilter: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        favoriteChips.forEach { chip ->
            val chosen = key == chip.key
            Surface(
                onClick = { onFilter(chip.key) },
                shape = RoundedCornerShape(20.dp),
                color = if (chosen) Fuchsia else White,
                border = BorderStroke(1.dp, if (chosen) Fuchsia else Border),
                modifier = Modifier.heightIn(min = 44.dp).semantics {
                    role = Role.Button
                    selected = chosen
                },
            ) {
                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        chip.label,
                        style = ButtonLabel.readingScale(scale),
                        color = if (chosen) White else WatchInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteCard(item: SpiritItem, scale: Float, onOpen: () -> Unit, onRemove: () -> Unit) {
    val kind = favoriteKindLabel(item.type)
    Surface(shape = CardShape, color = White, border = BorderStroke(1.dp, Border), modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpen, role = Role.Button)
                    .padding(start = 14.dp, top = 14.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(SoftPink), contentAlignment = Alignment.Center) {
                    Icon(favoriteIcon(item.type), contentDescription = null, tint = Fuchsia, modifier = Modifier.size(18.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(kind, style = BodySmall.readingScale(scale), color = WatchMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.title, style = CardTitle.readingScale(scale), color = WatchInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val preview = spiritCardPreview(item)
                    if (preview.isNotBlank() && preview != item.title) {
                        Text(preview, style = BodySmall.readingScale(scale), color = WatchMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Favorite, contentDescription = stringResource(R.string.spirit_favorites_remove), tint = Fuchsia)
            }
        }
    }
}

@Composable
private fun FavoriteEmpty(key: String, scale: Float, onExplore: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(SoftPink), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Favorite, contentDescription = null, tint = Fuchsia, modifier = Modifier.size(28.dp))
        }
        Text(favoriteEmptyTitle(key), style = SectionTitle.readingScale(scale), color = WatchInk)
        Text(favoriteEmptyBody(key), style = BodySmall.readingScale(scale), color = WatchMuted)
        PrimaryButton(stringResource(R.string.spirit_favorites_explore), onClick = onExplore)
    }
}

@Composable
private fun FavoriteLoading() {
    Row(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalArrangement = Arrangement.Center) {
        CircularProgressIndicator(color = Fuchsia, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun favoriteKindLabel(type: String): String = when (favoriteKindKey(type)) {
    "dua" -> stringResource(R.string.spirit_favorites_kind_dua)
    "ayet" -> stringResource(R.string.spirit_favorites_kind_ayet)
    "editorial" -> stringResource(R.string.spirit_favorites_kind_writing)
    "zikir" -> stringResource(R.string.spirit_favorites_kind_dhikr)
    "hadis" -> stringResource(R.string.spirit_favorites_kind_hadith)
    else -> stringResource(R.string.spirit_favorites_kind_other)
}

@Composable
private fun favoriteEmptyTitle(key: String): String = when (key) {
    "dua" -> stringResource(R.string.spirit_favorites_empty_dua)
    "ayet" -> stringResource(R.string.spirit_favorites_empty_verse)
    "editorial" -> stringResource(R.string.spirit_favorites_empty_writing)
    "zikir" -> stringResource(R.string.spirit_favorites_empty_dhikr)
    else -> stringResource(R.string.spirit_favorites_empty_title)
}

@Composable
private fun favoriteEmptyBody(key: String): String = when (key) {
    "dua" -> stringResource(R.string.spirit_favorites_empty_dua_body)
    "ayet" -> stringResource(R.string.spirit_favorites_empty_verse_body)
    "editorial" -> stringResource(R.string.spirit_favorites_empty_writing_body)
    "zikir" -> stringResource(R.string.spirit_favorites_empty_dhikr_body)
    else -> stringResource(R.string.spirit_favorites_empty_body)
}

@Composable
private fun favoriteIcon(type: String): ImageVector = when (type) {
    "ayet" -> ImageVector.vectorResource(R.drawable.ic_book)
    "editorial" -> ImageVector.vectorResource(R.drawable.ic_filiz)
    "zikir" -> ImageVector.vectorResource(R.drawable.ic_beads)
    "dua" -> ImageVector.vectorResource(R.drawable.ic_hands)
    else -> ImageVector.vectorResource(R.drawable.ic_heart)
}
