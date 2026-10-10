package com.yonababy.app.feature.spirit.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.RelatedHadith
import com.yonababy.app.feature.spirit.model.SpiritPalette
import com.yonababy.app.feature.spirit.model.SpiritReading
import com.yonababy.app.feature.spirit.model.spiritQuranReference
import com.yonababy.app.feature.spirit.model.spiritShareText
import com.yonababy.app.feature.spirit.model.spiritVerseMissing
import com.yonababy.app.feature.spirit.model.spiritVerseUnavailable
import com.yonababy.app.feature.spirit.model.unpublishedSpirit
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.FuchsiaWash
import java.util.Locale

private val cardShape = RoundedCornerShape(20.dp)
private val buttonShape = RoundedCornerShape(16.dp)
private val turkish = Locale.forLanguageTag("tr")

@Composable
internal fun SpiritText(
    item: SpiritItem?,
    favorite: Boolean,
    reading: SpiritReading,
    palette: SpiritPalette,
    onFavorite: (String) -> Unit,
    onBack: () -> Unit,
    onReading: () -> Unit,
    onOpen: (String) -> Unit = {},
) {
    val scale = reading.scale
    Column(Modifier.fillMaxSize().background(palette.background)) {
        SpiritDetailBar(spiritBarLabel(item), palette, onBack, onReading)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (item == null) {
                Text(unpublishedSpirit, color = palette.ink, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        spiritKindLabel(item).uppercase(turkish),
                        color = palette.accent,
                        fontSize = (12 * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        item.title.ifBlank { "İçerik" },
                        color = palette.ink,
                        fontSize = (28 * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = (34 * scale).sp,
                    )
                }
                SpiritReadingCard(item, reading, palette)
                RelatedHadiths(item.relatedHadiths, palette, scale, onOpen)
                SpiritEditorialNote(editorialLines(item), palette, scale)
                SpiritActionRow(item, favorite, palette, onFavorite)
            }
        }
    }
}

@Composable
private fun SpiritDetailBar(title: String, palette: SpiritPalette, onBack: () -> Unit, onReading: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(60.dp).background(palette.background).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = palette.ink)
        }
        Text(
            title,
            color = palette.ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onReading) {
            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.reading_settings), tint = palette.ink)
        }
    }
}

@Composable
private fun SpiritReadingCard(item: SpiritItem, reading: SpiritReading, palette: SpiritPalette) {
    val scale = reading.scale
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(cardShape)
            .background(palette.surface)
            .border(1.dp, Border, cardShape)
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .padding(top = 4.dp)
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(palette.accent),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val verse = item.quranVerse
            when {
                verse != null -> {
                    if (reading.showArabic) {
                        Text(
                            verse.arabicText,
                            color = palette.ink,
                            fontSize = (22 * scale).sp,
                            lineHeight = (36 * scale).sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(
                        spiritQuranReference(verse.chapterName.ifBlank { item.surahName }, verse.verseNumber),
                        color = palette.muted,
                        fontSize = (14 * scale).sp,
                    )
                    ReadingBody(verse.translationText, palette, scale)
                    if (item.body.isNotBlank() && item.body.trim() != verse.translationText.trim()) {
                        ReadingBody(item.body, palette, scale)
                    }
                }
                spiritVerseUnavailable(item) -> ReadingBody(spiritVerseMissing, palette, scale)
                else -> {
                    val place = listOf(item.surahName, item.ayahNumber?.let { "$it. ayet" }).filter { !it.isNullOrBlank() }.joinToString(" · ")
                    if (place.isNotBlank()) {
                        Text(place, color = palette.muted, fontSize = (14 * scale).sp)
                    }
                    if (reading.showArabic && item.arabicText.isNotBlank()) {
                        Text(
                            item.arabicText,
                            color = palette.ink,
                            fontSize = (22 * scale).sp,
                            lineHeight = (36 * scale).sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (item.transliteration.isNotBlank()) {
                        Text(item.transliteration, color = palette.muted, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp)
                    }
                    ReadingBody(item.body, palette, scale)
                }
            }
        }
    }
}

@Composable
private fun ReadingBody(text: String, palette: SpiritPalette, scale: Float) {
    Text(
        text,
        color = palette.ink,
        fontSize = (17 * scale).sp,
        lineHeight = (27 * scale).sp,
        textAlign = TextAlign.Start,
    )
}

@Composable
private fun SpiritEditorialNote(lines: List<String>, palette: SpiritPalette, scale: Float) {
    if (lines.isEmpty()) {
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = palette.muted, modifier = Modifier.size(16.dp))
            Text(stringResource(R.string.editorial_note), color = palette.muted, fontSize = (14 * scale).sp, fontWeight = FontWeight.Medium)
        }
        lines.forEach { line ->
            Text(line, color = palette.muted, fontSize = (14 * scale).sp, lineHeight = (20 * scale).sp)
        }
    }
}

@Composable
private fun SpiritActionRow(item: SpiritItem, favorite: Boolean, palette: SpiritPalette, onFavorite: (String) -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ActionButton(
            label = if (favorite) "Favorilerden çıkar" else "Favorilere ekle",
            palette = palette,
            filled = favorite,
            modifier = Modifier.weight(1f),
            onClick = { onFavorite(item.id) },
        ) {
            Icon(
                if (favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        ActionButton(
            label = "Paylaş",
            palette = palette,
            filled = true,
            modifier = Modifier.weight(1f),
            onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, spiritShareText(item))
                context.startActivity(Intent.createChooser(send, "Paylaş"))
            },
        ) {
            Icon(Icons.Outlined.Share, contentDescription = null, tint = palette.ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    palette: SpiritPalette,
    filled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val share = label == "Paylaş"
    val background = if (filled) FuchsiaWash else palette.background
    val border = if (share) FuchsiaWash else palette.accent
    val textColor = if (share) palette.ink else palette.accent
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(buttonShape)
            .background(background)
            .border(1.dp, border, buttonShape)
            .clickable(onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Text(
            label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun RelatedHadiths(
    items: List<RelatedHadith>,
    palette: SpiritPalette,
    scale: Float,
    onOpen: (String) -> Unit,
) {
    if (items.isEmpty()) {
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.related_hadith), color = palette.ink, fontSize = (18 * scale).sp, fontWeight = FontWeight.SemiBold)
        items.forEach { row ->
            val label = listOf(row.title, row.collection, row.hadithNumber).filter { it.isNotBlank() }.joinToString(" · ")
            Text(
                label,
                color = palette.accent,
                fontSize = (16 * scale).sp,
                lineHeight = (24 * scale).sp,
                modifier = Modifier.clickable { onOpen(row.id) },
            )
        }
    }
}

private fun spiritBarLabel(item: SpiritItem?): String = when {
    item == null -> "Manevi"
    item.quranVerse != null || item.type == "ayet" -> "Ayet"
    item.type == "dua" -> "Dua"
    item.type == "zikir" -> "Zikir"
    item.type == "hadis" -> "Hadis"
    item.title.contains("niyet", ignoreCase = true) -> "Niyet"
    else -> "Manevi"
}

private fun spiritKindLabel(item: SpiritItem): String = when {
    item.quranVerse != null || item.type == "ayet" -> "Bir ayet"
    item.type == "dua" -> "Bir dua"
    item.type == "zikir" -> "Zikir"
    item.type == "hadis" -> "Hadis"
    item.title.contains("niyet", ignoreCase = true) -> "Bugünün niyeti"
    item.type == "editorial" -> "Yazı"
    else -> "Manevi"
}

private fun editorialLines(item: SpiritItem): List<String> {
    val meal = item.mealSource.takeIf { it.isNotBlank() }?.let { "Meal kaynağı: $it. Bu meal tek yorum değildir." }
    val quran = if (item.quranVerse != null) "Kaynak: Quran Foundation" else null
    val sources = item.sources.map { source ->
        listOfNotNull(source.title, source.organization).joinToString(" · ")
    }.filter { it.isNotBlank() }
    return listOfNotNull(meal, quran) + sources
}
