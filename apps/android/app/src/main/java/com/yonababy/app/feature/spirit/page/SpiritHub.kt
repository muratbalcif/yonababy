package com.yonababy.app.feature.spirit.page

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritLibrary
import com.yonababy.app.feature.spirit.model.SpiritTheme
import com.yonababy.app.feature.spirit.model.spiritItemsOf
import com.yonababy.app.feature.spirit.model.spiritWeekBoard
import com.yonababy.app.ui.White
import com.yonababy.core.designsystem.color.SpiritInk
import com.yonababy.core.designsystem.color.SpiritLilac
import com.yonababy.core.designsystem.color.SpiritMuted
import com.yonababy.core.designsystem.color.SpiritRose
import com.yonababy.core.designsystem.color.SpiritRoseWash
import com.yonababy.core.designsystem.color.SpiritSageWash

private val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val CardShape = RoundedCornerShape(22.dp)
private val Peach = Color(0xFFF8E6D4)
private val Night = Color(0xFF2A1B33)
private val Moon = Color(0xFFF4E2B0)

@Composable
internal fun SpiritHub(
    library: SpiritLibrary,
    items: List<SpiritItem>,
    daily: SpiritItem?,
    journey: SpiritJourney?,
    themes: List<SpiritTheme>,
    themeSlug: String?,
    themeSaving: Boolean,
    noteSaving: Boolean,
    week: Int?,
    scale: Float,
    error: String?,
    loading: Boolean,
    onPage: (String) -> Unit,
    onBack: () -> Unit,
    onFavorite: (String) -> Unit,
    onSaveNote: (String) -> Unit,
    onSelectTheme: (String?) -> Unit,
) {
    val board = spiritWeekBoard(items, week)
    SpiritTabShell("hub", scale, onBack, onPage) {
            error?.let { Text(it, color = SpiritInk, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp) }
            ThemeChoices(themes, themeSlug, themeSaving, onSelectTheme)
            SpiritJourneySection(journey, week, loading, noteSaving, onFavorite, onSaveNote)
            Text(
                if (week == null) "Önerilenler" else "$week. Hafta İçin Önerilenler",
                color = SpiritInk,
                fontSize = (20 * scale).sp,
                fontWeight = FontWeight.Bold,
            )
            if (!board.matched && board.items.isNotEmpty()) {
                Text(
                    "Bu haftaya özel yayımlanmış kayıt yok. Haftası belirtilmemiş kaynaklı içerikler gösteriliyor.",
                    color = SpiritMuted,
                    fontSize = (14 * scale).sp,
                    lineHeight = (20 * scale).sp,
                )
            }
            if (board.items.isEmpty() && daily == null && !loading) {
                Text(library.note, color = SpiritMuted, fontSize = (15 * scale).sp, lineHeight = (22 * scale).sp)
            }
            library.hub.forEach { place ->
                val published = spiritItemsOf(board.items, place.group).firstOrNull()
                SpiritOffer(
                    title = offerTitle(place.id, place.title),
                    body = published?.title ?: "Yayımlanmış kayıt yok",
                    icon = offerIcon(place.id),
                    wash = offerWash(place.id),
                    onClick = { onPage(if (place.id == "dhikr") "dhikr" else "place:${place.id}") },
                )
            }
            daily?.let { item ->
                SpiritOffer(
                    title = item.title,
                    body = item.summary.ifBlank { "Günün yayımlanmış içeriği" },
                    icon = R.drawable.ic_book,
                    wash = Peach,
                    onClick = { onPage("item:${item.id}") },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Quiet("Son okunanlar") { onPage("history") }
                Quiet("Okuma ayarları") { onPage("reading") }
            }
    }
}

@Composable
private fun ThemeChoices(
    themes: List<SpiritTheme>,
    selected: String?,
    saving: Boolean,
    onSelect: (String?) -> Unit,
) {
    if (themes.isEmpty()) {
        return
    }
    Text("Seçtiğin tema bir sonraki günden itibaren eşlik eder.", color = SpiritMuted, fontSize = 14.sp, lineHeight = 20.sp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        themes.forEach { theme ->
            val on = selected == theme.slug
            Surface(
                onClick = { if (!saving) onSelect(if (on) null else theme.slug) },
                shape = RoundedCornerShape(20.dp),
                color = if (on) SpiritRose else White,
                border = if (on) null else BorderStroke(1.dp, Color(0xFFE7DFE3)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    theme.label,
                    color = if (on) White else SpiritInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
internal fun SpiritTabShell(
    selected: String,
    scale: Float,
    onBack: () -> Unit,
    onPage: (String) -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        SpiritMast(onBack)
        Column(
            Modifier
                .offset(y = (-28).dp)
                .clip(Sheet)
                .background(White)
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                if (selected == "hub") {
                    "Bugün kendine ve bebeğine biraz zaman ayır."
                } else {
                    "Bu özel yolculukta, sana ve bebeğine eşlik edecek manevi içerikler, dualar ve ilham verici yazılar burada durur. Yalnız onaylanmış ve kaynaklı metin gösterilir."
                },
                color = SpiritInk,
                fontSize = (16 * scale).sp,
                lineHeight = (24 * scale).sp,
            )
            SpiritPills(selected, onPage)
            content()
        }
    }
}

@Composable
private fun SpiritMast(onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(210.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF3C2A55), Color(0xFF7A4E6E), Color(0xFFE7B48C)))),
    ) {
        Canvas(
            Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val ground = size.height * 0.72f
            val center = size.width * 0.5f
            val moon = Offset(size.width * 0.58f, size.height * 0.34f)
            drawCircle(Moon, 26.dp.toPx(), moon)
            drawCircle(Color.Black, 22.dp.toPx(), moon + Offset(14.dp.toPx(), -8.dp.toPx()), blendMode = BlendMode.Clear)
            drawCircle(Color.White, 2.5.dp.toPx(), Offset(size.width * 0.72f, size.height * 0.24f))
            drawRect(Night, topLeft = Offset(0f, ground), size = androidx.compose.ui.geometry.Size(size.width, size.height - ground))
            drawCircle(Night, 34.dp.toPx(), Offset(center, ground))
            drawRect(Night, topLeft = Offset(center - 8.dp.toPx(), ground - 78.dp.toPx()), size = androidx.compose.ui.geometry.Size(6.dp.toPx(), 78.dp.toPx()))
            drawRect(Night, topLeft = Offset(center - 92.dp.toPx(), ground - 70.dp.toPx()), size = androidx.compose.ui.geometry.Size(5.dp.toPx(), 70.dp.toPx()))
            drawRect(Night, topLeft = Offset(center + 86.dp.toPx(), ground - 70.dp.toPx()), size = androidx.compose.ui.geometry.Size(5.dp.toPx(), 70.dp.toPx()))
            val leaf = Path().apply {
                moveTo(18.dp.toPx(), size.height * 0.2f)
                quadraticTo(42.dp.toPx(), size.height * 0.08f, 28.dp.toPx(), size.height * 0.55f)
                quadraticTo(8.dp.toPx(), size.height * 0.4f, 18.dp.toPx(), size.height * 0.2f)
            }
            drawPath(leaf, Color(0xFF24182C).copy(alpha = 0.55f))
        }
        Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = White)
            }
            Text(
                "Manevi Yolculuk",
                color = White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
internal fun SpiritPills(selected: String, onPage: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("hub" to "Bu Hafta", "categories" to "Kategoriler", "favorites" to "Favoriler").forEach { (id, label) ->
            val on = selected == id
            Surface(
                onClick = { onPage(id) },
                shape = RoundedCornerShape(20.dp),
                color = if (on) SpiritRose else White,
                border = if (on) null else BorderStroke(1.dp, Color(0xFFE7DFE3)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .semantics {
                        role = Role.Tab
                        this.selected = on
                        contentDescription = if (on) "$label seçili" else label
                    },
            ) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        label,
                        color = if (on) White else SpiritInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpiritOffer(title: String, body: String, icon: Int, wash: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = White,
        border = BorderStroke(1.dp, Color(0xFFF0E8EC)),
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(52.dp).background(wash, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ImageVector.vectorResource(icon), contentDescription = null, tint = SpiritRose, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = SpiritInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(body, color = SpiritMuted, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(ImageVector.vectorResource(R.drawable.ic_right), contentDescription = null, tint = SpiritMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun Quiet(label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = Color.Transparent) {
        Text(label, color = SpiritMuted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
    }
}

private fun offerTitle(id: String, fallback: String): String = when (id) {
    "dua" -> "Haftanın Duası"
    "writing" -> "İlham Verici Yazı"
    "verse" -> "Kur'an'dan Bir Ayet"
    "dhikr" -> "Günün Zikri"
    else -> fallback
}

private fun offerIcon(id: String): Int = when (id) {
    "writing" -> R.drawable.ic_filiz
    "verse" -> R.drawable.ic_book
    "dhikr" -> R.drawable.ic_beads
    else -> R.drawable.ic_hands
}

private fun offerWash(id: String): Color = when (id) {
    "writing" -> SpiritSageWash
    "verse" -> Peach
    "dhikr" -> SpiritLilac
    else -> SpiritRoseWash
}
