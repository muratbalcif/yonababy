@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.yonababy.app.feature.spirit

import com.yonababy.app.feature.spirit.model.SpiritPalette
import com.yonababy.app.feature.spirit.model.SpiritReading

import com.yonababy.app.ui.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import android.content.Intent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritLibrary
import com.yonababy.app.feature.spirit.model.SpiritPlace
import com.yonababy.app.feature.spirit.model.publishedSpiritText
import com.yonababy.app.feature.spirit.model.spiritItemsOf
import com.yonababy.app.feature.spirit.model.spiritShareText
import com.yonababy.app.feature.spirit.model.unpublishedSpirit

@Composable
internal fun SpiritPages(
    page: String,
    library: SpiritLibrary,
    items: List<SpiritItem>,
    daily: SpiritItem?,
    favorites: List<SpiritItem>,
    history: List<SpiritItem>,
    onFavorite: (String) -> Unit,
    error: String? = null,
    week: Int?,
    reading: SpiritReading,
    palette: SpiritPalette,
    dhikrCount: Int,
    favoriteFilter: String,
    onPage: (String) -> Unit,
    onBack: () -> Unit,
    onCount: (Int) -> Unit,
    onFilter: (String) -> Unit,
    onScale: (Float) -> Unit,
    onTheme: (String) -> Unit,
    onArabic: (Boolean) -> Unit,
    onAwake: (Boolean) -> Unit,
) {
    val scale = reading.scale
    when {
        page == "categories" -> SpiritCategories(library, items, palette, scale, onPage)
        page == "favorites" -> SpiritFavorites(favorites, palette, scale, favoriteFilter, onFilter, onPage) { onPage("hub") }
        page == "history" -> SpiritHistory(history, palette, scale, onPage) { onPage("hub") }
        page == "reading" -> SpiritReadingPage(reading, palette, onScale, onTheme, onArabic, onAwake) { onPage("hub") }
        page == "dhikr" -> SpiritDhikr(spiritItemsOf(items, "zikir").firstOrNull(), palette, scale, dhikrCount, onCount) { onPage("hub") }
        page.startsWith("item:") -> SpiritText(
            (items + favorites + history + listOfNotNull(daily)).firstOrNull { it.id == page.removePrefix("item:") },
            favorites.any { it.id == page.removePrefix("item:") },
            reading,
            palette,
            onFavorite,
            { onPage("hub") },
        ) { onPage("reading") }
        page.startsWith("place:") -> SpiritDetail(placeFor(library, page), items, reading, palette, onPage) { onPage("reading") }
        else -> SpiritHub(library, items, daily, week, palette, scale, error, onPage, onBack)
    }
}

@Composable
private fun SpiritHub(
    library: SpiritLibrary,
    items: List<SpiritItem>,
    daily: SpiritItem?,
    week: Int?,
    palette: SpiritPalette,
    scale: Float,
    error: String?,
    onPage: (String) -> Unit,
    onBack: () -> Unit,
) {
    SpiritColumn(palette) {
        SpiritLink("Geri", palette, onBack)
        Text("Manevi yolculuk", color = palette.ink, fontSize = (28 * scale).sp, fontWeight = FontWeight.SemiBold)
        SpiritBand(palette, "İsteğe bağlı manevi alan. Yalnız onaylanmış ve kaynaklı metin gösterilir. yonababy dinî otorite değildir.", scale)
        error?.let { Text(it, color = palette.ink, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpiritLink("Bu hafta", palette) { onPage("hub") }
            SpiritLink("Kategoriler", palette) { onPage("categories") }
            SpiritLink("Favoriler", palette) { onPage("favorites") }
            SpiritLink("Son okunanlar", palette) { onPage("history") }
        }
        Text(
            if (week == null) "Önerilenler" else "$week. hafta için önerilenler",
            color = palette.ink,
            fontSize = (18 * scale).sp,
            fontWeight = FontWeight.SemiBold,
        )
        daily?.let { item ->
            SpiritRow(item.title, item.summary.ifBlank { "Günün yayımlanmış içeriği" }, palette, scale) {
                onPage("item:${item.id}")
            }
        }
        library.hub.forEach { place ->
            val published = spiritItemsOf(items, place.group)
            SpiritRow(place.title, published.firstOrNull()?.title ?: library.note, palette, scale) {
                onPage(if (place.id == "dhikr") "dhikr" else "place:${place.id}")
            }
        }
        SpiritLink("Okuma ayarları", palette) { onPage("reading") }
    }
}

@Composable
internal fun SpiritClosed(palette: SpiritPalette, scale: Float, onBack: () -> Unit) {
    SpiritColumn(palette) {
        SpiritLink("Geri", palette, onBack)
        Text("Manevi yolculuk", color = palette.ink, fontSize = (28 * scale).sp, fontWeight = FontWeight.SemiBold)
        Text("Manevi içerikler kapalı.", color = palette.ink, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp)
    }
}

@Composable
private fun SpiritCategories(
    library: SpiritLibrary,
    items: List<SpiritItem>,
    palette: SpiritPalette,
    scale: Float,
    onPage: (String) -> Unit,
) {
    SpiritColumn(palette) {
        SpiritLink("Geri", palette) { onPage("hub") }
        Text("Kategoriler", color = palette.ink, fontSize = (28 * scale).sp, fontWeight = FontWeight.SemiBold)
        library.categories.forEach { place ->
            val published = spiritItemsOf(items, place.group)
            val note = when {
                place.group == "note" -> "Sağlık hizmeti değildir. Yayımlanmış kayıt yok."
                published.isEmpty() -> library.note
                else -> published.joinToString { it.title }
            }
            SpiritRow(place.title, note, palette, scale) { onPage("place:${place.id}") }
        }
    }
}

@Composable
private fun SpiritDetail(
    place: SpiritPlace?,
    items: List<SpiritItem>,
    reading: SpiritReading,
    palette: SpiritPalette,
    onPage: (String) -> Unit,
    onReading: () -> Unit,
) {
    val published = place?.let { spiritItemsOf(items, it.group) }.orEmpty()
    val title = place?.title ?: "İçerik"
    SpiritColumn(palette) {
        SpiritLink("Geri", palette) { onPage("hub") }
        SpiritLink("Okuma ayarları", palette, onReading)
        Text(title, color = palette.ink, fontSize = (28 * reading.scale).sp, fontWeight = FontWeight.SemiBold)
        if (published.isEmpty()) {
            Text(place?.let { publishedSpiritText(it.id) } ?: unpublishedSpirit, color = palette.ink, fontSize = (16 * reading.scale).sp, lineHeight = (24 * reading.scale).sp)
        } else {
            published.forEach { item ->
                SpiritRow(item.title, item.summary.ifBlank { "Kaynaklı metin" }, palette, reading.scale) { onPage("item:${item.id}") }
            }
        }
        if (place?.group == "note") {
            Text("Bu başlık teşhis, tedavi veya dinî hüküm değildir.", color = palette.muted, fontSize = (14 * reading.scale).sp, lineHeight = (20 * reading.scale).sp)
        }
    }
}

@Composable
private fun SpiritText(
    item: SpiritItem?,
    favorite: Boolean,
    reading: SpiritReading,
    palette: SpiritPalette,
    onFavorite: (String) -> Unit,
    onBack: () -> Unit,
    onReading: () -> Unit,
) {
    val context = LocalContext.current
    SpiritColumn(palette) {
        SpiritLink("Geri", palette, onBack)
        SpiritLink("Okuma ayarları", palette, onReading)
        Text(item?.title ?: "İçerik", color = palette.ink, fontSize = (28 * reading.scale).sp, fontWeight = FontWeight.SemiBold)
        item?.let { current ->
            val place = listOf(current.surahName, current.ayahNumber?.let { "$it. ayet" }).filter { !it.isNullOrBlank() }.joinToString(" · ")
            if (place.isNotBlank()) {
                Text(place, color = palette.muted, fontSize = (14 * reading.scale).sp)
            }
            if (reading.showArabic && current.arabicText.isNotBlank()) {
                Text(
                    current.arabicText,
                    color = palette.ink,
                    fontSize = (22 * reading.scale).sp,
                    lineHeight = (36 * reading.scale).sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(current.body, color = palette.ink, fontSize = (16 * reading.scale).sp, lineHeight = (24 * reading.scale).sp)
            if (current.mealSource.isNotBlank()) {
                Text("Meal kaynağı: ${current.mealSource}. Bu meal tek yorum değildir.", color = palette.muted, fontSize = (14 * reading.scale).sp, lineHeight = (20 * reading.scale).sp)
            }
            current.sources.forEach { source ->
                Text(listOfNotNull(source.title, source.organization).joinToString(" · "), color = palette.muted, fontSize = (14 * reading.scale).sp, lineHeight = (20 * reading.scale).sp)
            }
            SpiritLink(if (favorite) "Favorilerden çıkar" else "Favorilere ekle", palette) { onFavorite(current.id) }
            SpiritLink("Paylaş", palette) {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, spiritShareText(current))
                context.startActivity(Intent.createChooser(send, "Paylaş"))
            }
        } ?: Text(unpublishedSpirit, color = palette.ink, fontSize = (16 * reading.scale).sp, lineHeight = (24 * reading.scale).sp)
    }
}

@Composable
private fun SpiritDhikr(item: SpiritItem?, palette: SpiritPalette, scale: Float, count: Int, onCount: (Int) -> Unit, onBack: () -> Unit) {
    SpiritColumn(palette) {
        SpiritLink("Geri", palette, onBack)
        Text(item?.title ?: "Günün zikri", color = palette.ink, fontSize = (28 * scale).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(item?.body ?: unpublishedSpirit, color = palette.muted, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            SpiritLink("Azalt", palette) { if (count > 0) onCount(count - 1) }
            Text("$count", color = palette.ink, fontSize = (32 * scale).sp, fontWeight = FontWeight.SemiBold)
            SpiritLink("Arttır", palette) { onCount(count + 1) }
        }
    }
}

@Composable
private fun SpiritFavorites(
    items: List<SpiritItem>,
    palette: SpiritPalette,
    scale: Float,
    filter: String,
    onFilter: (String) -> Unit,
    onPage: (String) -> Unit,
    onBack: () -> Unit,
) {
    val filters = listOf("Tümü" to "", "Dualar" to "dua", "Ayetler" to "ayet", "Yazılar" to "editorial", "Zikirler" to "zikir")
    val visible = items.filter { filter == "Tümü" || filters.firstOrNull { name -> name.first == filter }?.second == it.type }
    SpiritColumn(palette) {
        SpiritLink("Geri", palette, onBack)
        Text("Favorilerim", color = palette.ink, fontSize = (28 * scale).sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            filters.forEach { (name, _) ->
                SpiritLink(if (name == filter) "$name seçili" else name, palette) { onFilter(name) }
            }
        }
        if (visible.isEmpty()) {
            Text("Favori yok. Yayımlanmış içerik kaydedilmeden liste dolmaz.", color = palette.muted, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp)
        }
        visible.forEach { item ->
            SpiritRow(item.title, item.theme.ifBlank { "Kaynaklı metin" }, palette, scale) { onPage("item:${item.id}") }
        }
    }
}

@Composable
private fun SpiritHistory(items: List<SpiritItem>, palette: SpiritPalette, scale: Float, onPage: (String) -> Unit, onBack: () -> Unit) {
    SpiritColumn(palette) {
        SpiritLink("Geri", palette, onBack)
        Text("Son okunanlar", color = palette.ink, fontSize = (28 * scale).sp, fontWeight = FontWeight.SemiBold)
        if (items.isEmpty()) {
            Text("Henüz açılmış bir içerik yok.", color = palette.muted, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp)
        }
        items.forEach { item ->
            SpiritRow(item.title, item.summary.ifBlank { "Kaynaklı metin" }, palette, scale) { onPage("item:${item.id}") }
        }
    }
}

@Composable
private fun SpiritReadingPage(
    reading: SpiritReading,
    palette: SpiritPalette,
    onScale: (Float) -> Unit,
    onTheme: (String) -> Unit,
    onArabic: (Boolean) -> Unit,
    onAwake: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    SpiritColumn(palette) {
        SpiritLink("Geri", palette, onBack)
        Text("Okuma ayarları", color = palette.ink, fontSize = (28 * reading.scale).sp, fontWeight = FontWeight.SemiBold)
        Text("Metin boyutu", color = palette.ink, fontSize = (16 * reading.scale).sp, fontWeight = FontWeight.SemiBold)
        Slider(value = reading.scale, onValueChange = onScale, valueRange = 0.9f..1.4f)
        Text("Tema", color = palette.ink, fontSize = (16 * reading.scale).sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("light" to "Açık", "dark" to "Koyu", "system" to "Sistem").forEach { (id, label) ->
                SpiritLink(if (reading.theme == id) "$label seçili" else label, palette) { onTheme(id) }
            }
        }
        SettingRow("Ayet ve dualarda Arapça yazıyı göster", reading.showArabic, palette, reading.scale, onArabic)
        SettingRow("Okuma sırasında ekranın kapanmasını engelle", reading.keepAwake, palette, reading.scale, onAwake)
        Text(
            "Bu ayarlar yalnız bu alandaki okuma düzenini değiştirir. İçerik metni eklemez.",
            color = palette.muted,
            fontSize = (14 * reading.scale).sp,
            lineHeight = (20 * reading.scale).sp,
        )
    }
}

@Composable
private fun SettingRow(label: String, value: Boolean, palette: SpiritPalette, scale: Float, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = palette.ink, fontSize = (16 * scale).sp, modifier = Modifier.weight(1f), lineHeight = (24 * scale).sp)
        Switch(checked = value, onCheckedChange = onChange)
    }
}

@Composable
private fun SpiritLink(label: String, palette: SpiritPalette, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(label, color = palette.ink, fontSize = 16.sp)
    }
}

@Composable
private fun SpiritColumn(palette: SpiritPalette, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(palette.background).verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = { content() },
    )
}

@Composable
private fun SpiritBand(palette: SpiritPalette, text: String, scale: Float, tall: Boolean = false) {
    Surface(shape = RoundedCornerShape(20.dp), color = palette.accent.copy(alpha = 0.16f), modifier = Modifier.fillMaxWidth().height(if (tall) 140.dp else 96.dp)) {
        Text(text, color = palette.ink, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun SpiritRow(title: String, body: String, palette: SpiritPalette, scale: Float, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = palette.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = palette.accent, fontSize = (16 * scale).sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = palette.muted, fontSize = (14 * scale).sp, lineHeight = (20 * scale).sp)
        }
    }
}
