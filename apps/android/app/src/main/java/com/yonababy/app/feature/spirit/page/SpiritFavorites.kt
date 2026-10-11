package com.yonababy.app.feature.spirit.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritPalette
import com.yonababy.core.designsystem.theme.readingScale
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val Plum = Color(0xFF8C306D)
private val Cream = Color(0xFFFAF5F1)
private val Clay = Color(0xFFC78370)
private val Line = Color(0xFFE6D9D2)
private val CardShape = RoundedCornerShape(20.dp)

private data class FavoriteChip(val key: String, val label: String)

private val favoriteChips = listOf(
    FavoriteChip("", "Tümü"),
    FavoriteChip("dua", "Dualar"),
    FavoriteChip("ayet", "Ayetler"),
    FavoriteChip("editorial", "Yazılar"),
    FavoriteChip("zikir", "Zikirler"),
)

internal fun favoriteFilterKey(filter: String): String {
    favoriteChips.firstOrNull { it.key == filter || it.label == filter }?.let { return it.key }
    return filter
}

internal fun favoriteCaption(item: SpiritItem): String {
    val theme = item.theme.trim()
    if (theme.isNotEmpty()) return theme
    return when (item.type) {
        "dua" -> "Kaydedilen dua"
        "ayet" -> "Kaydedilen ayet"
        "editorial" -> "Kaydedilen yazı"
        "zikir" -> "Kaydedilen zikir"
        else -> "Kaynaklı metin"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpiritFavorites(
    items: List<SpiritItem>,
    palette: SpiritPalette,
    scale: Float,
    filter: String,
    onFilter: (String) -> Unit,
    onPage: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val copySpiritFavoritesRemoved = stringResource(R.string.spirit_favorites_removed)
    val copyCommonUndo1 = stringResource(R.string.common_undo)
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
    val visible = items.filter { it.id !in pending && (key.isEmpty() || it.type == key) }
    val typeCount = items.map { it.type }.filter { it.isNotBlank() }.distinct().size
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FavoriteHeading(palette, scale)
        if (items.isNotEmpty()) {
            FavoriteSummary(items.size, typeCount, palette, scale)
        }
        SnackbarHost(snackbar)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            favoriteChips.forEach { chip ->
                FavoriteChipButton(chip.label, key == chip.key, palette, scale) { onFilter(chip.key) }
            }
        }
        if (visible.isEmpty() && pending.isEmpty()) {
            FavoriteEmpty(key, palette, scale, onFilter, onPage)
        }
        visible.forEach { item ->
            FavoriteCard(item, palette, scale, onOpen = { onPage("item:${item.id}") }) {
                if (pending.containsKey(item.id)) return@FavoriteCard
                pending[item.id] = scope.launch {
                    val result = snackbar.showSnackbar(copySpiritFavoritesRemoved, actionLabel = copyCommonUndo1)
                    if (pending.remove(item.id) != null && result != SnackbarResult.ActionPerformed) onRemove(item.id)
                }
            }
        }
    }
}

@Composable
private fun FavoriteHeading(palette: SpiritPalette, scale: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Favorite, contentDescription = null, tint = Clay, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.spirit_favorites_title), style = HeroTitle.readingScale(scale), color = palette.ink)
            Text(stringResource(R.string.spirit_favorites_subtitle), style = BodySmall.readingScale(scale), color = palette.muted)
        }
    }
}

@Composable
private fun FavoriteSummary(count: Int, typeCount: Int, palette: SpiritPalette, scale: Float) {
    val detail = if (typeCount > 0) "$count kayıt · $typeCount tür" else "$count kayıt"
    Surface(shape = CardShape, color = palette.surface, border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
        Text(detail, style = ButtonLabel.readingScale(scale), color = palette.ink, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
    }
}

@Composable
private fun FavoriteChipButton(label: String, chosen: Boolean, palette: SpiritPalette, scale: Float, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (chosen) Plum else palette.surface,
        border = BorderStroke(1.dp, if (chosen) Plum else Line),
        modifier = Modifier.heightIn(min = 48.dp).semantics {
            role = Role.Button
            selected = chosen
        },
    ) {
        Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, style = CardTitle.readingScale(scale), color = if (chosen) Color.White else palette.ink)
        }
    }
}

@Composable
private fun FavoriteCard(item: SpiritItem, palette: SpiritPalette, scale: Float, onOpen: () -> Unit, onRemove: () -> Unit) {
    Surface(shape = CardShape, color = palette.surface, border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpen, role = Role.Button)
                    .padding(start = 14.dp, top = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(Cream), contentAlignment = Alignment.Center) {
                    Icon(favoriteIcon(item.type), contentDescription = null, tint = Plum, modifier = Modifier.size(18.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.title, style = CardTitle.readingScale(scale), color = palette.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(favoriteCaption(item), style = BodySmall.readingScale(scale), color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Favorite, contentDescription = stringResource(R.string.spirit_favorites_remove), tint = Plum)
            }
        }
    }
}

@Composable
private fun FavoriteEmpty(key: String, palette: SpiritPalette, scale: Float, onFilter: (String) -> Unit, onPage: (String) -> Unit) {
    val label = favoriteChips.firstOrNull { it.key == key }?.label
    Column(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = Clay, modifier = Modifier.size(28.dp))
        if (key.isEmpty()) {
            Text(stringResource(R.string.spirit_favorites_empty_title), style = SectionTitle.readingScale(scale), color = palette.ink)
            Text(
                stringResource(R.string.save_prayers_verses_writings_love_so), style = BodySmall.readingScale(scale),
                color = palette.muted,
            )
            FavoriteChipButton("İçeriklere göz at", false, palette, scale) { onPage("categories") }
        } else {
            Text("${label ?: "Bu kategori"} içinde kayıtlı içerik yok", style = SectionTitle.readingScale(scale), color = palette.ink)
            Text(stringResource(R.string.spirit_favorites_filtered_empty), style = BodySmall.readingScale(scale), color = palette.muted)
            FavoriteChipButton("Tümünü göster", false, palette, scale) { onFilter("") }
        }
    }
}

private fun favoriteIcon(type: String): ImageVector = when (type) {
    "ayet" -> Icons.Outlined.Star
    "editorial" -> Icons.Outlined.Create
    "zikir" -> Icons.Outlined.Favorite
    else -> Icons.Outlined.FavoriteBorder
}
