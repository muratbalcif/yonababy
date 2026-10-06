package com.yonababy.app.feature.spirit.page

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.spirit.model.SpiritTheme
import com.yonababy.app.ui.White
import com.yonababy.core.designsystem.color.SpiritInk
import com.yonababy.core.designsystem.color.SpiritMuted
import com.yonababy.core.designsystem.color.SpiritRose
import com.yonababy.core.designsystem.color.SpiritRoseWash

private val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val Night = Color(0xFF2A1B33)
private val Moon = Color(0xFFF4E2B0)

@Composable
internal fun SpiritThemePicker(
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
                color = if (on) SpiritRoseWash else White,
                border = BorderStroke(1.dp, if (on) SpiritRose else com.yonababy.app.ui.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    theme.label,
                    color = if (on) SpiritRose else SpiritInk,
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
                .fillMaxWidth()
                .background(White, Sheet)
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
                color = if (on) SpiritRoseWash else White,
                border = BorderStroke(1.dp, if (on) SpiritRose else com.yonababy.app.ui.Border),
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
                        color = if (on) SpiritRose else SpiritInk,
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
