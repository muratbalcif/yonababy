package com.yonababy.app.feature.spirit.page

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.dhikr.model.DhikrSession
import com.yonababy.app.feature.home.page.homePressable
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.intentionEmpty
import com.yonababy.app.feature.spirit.model.spiritArabicPreview
import com.yonababy.app.feature.spirit.model.spiritCardPreview
import com.yonababy.app.feature.spirit.model.spiritRefreshLabel
import com.yonababy.app.feature.spirit.model.spiritRefreshRole
import com.yonababy.app.feature.spirit.model.spiritVerseMissing
import com.yonababy.app.feature.spirit.model.spiritVerseReference
import com.yonababy.app.feature.spirit.model.spiritVerseUnavailable
import com.yonababy.core.designsystem.color.HomeBirth
import com.yonababy.core.designsystem.color.HomeCalendar
import com.yonababy.core.designsystem.color.HomeHealth
import com.yonababy.core.designsystem.color.HomeNutrition
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeSpirit
import com.yonababy.core.designsystem.color.HomeSurfaceBlueSoft
import com.yonababy.core.designsystem.color.HomeSurfaceGreen
import com.yonababy.core.designsystem.color.HomeSurfaceGreenSoft
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePeach
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeSurfaceSpirit
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.ArabicBody
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeLabel

private val CardShape = RoundedCornerShape(22.dp)

/** Her içerik türünün renk kimliği. */
internal data class SpiritStyle(
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val art: Int,
    val tint: Color,
    val wash: Color,
    val glow: Color,
)

internal fun spiritStyle(kind: String): SpiritStyle = when (kind) {
    "verse", "reading" -> SpiritStyle(R.drawable.ic_home_book, R.drawable.spirit_art_mosque, HomeCalendar, HomeSurfaceLavender, HomeSurfaceLavender)
    "prayer" -> SpiritStyle(R.drawable.ic_home_dua, R.drawable.spirit_art_hands, HomeHealth, HomeSurfacePink, HomeSurfacePeach)
    "reflection" -> SpiritStyle(R.drawable.ic_heart, R.drawable.spirit_art_book, HomeBirth, HomeSurfaceBlueSoft, HomeSurfaceSpirit)
    "dhikr" -> SpiritStyle(R.drawable.ic_spirit_beads, R.drawable.spirit_art_beads, HomeSpirit, HomeSurfaceGreen, HomeSurfaceGreen)
    else -> SpiritStyle(R.drawable.ic_filiz, R.drawable.spirit_art_leaf, HomeNutrition, HomeSurfaceGreenSoft, HomeSurfaceGreenSoft)
}

@Composable
private fun cardTitle(kind: String): String = stringResource(
    when (kind) {
        "intention" -> R.string.todays_intention
        "prayer" -> R.string.loc_spiritjourney_bugunun_duasi
        "verse" -> R.string.loc_spiritjourney_bugunun_ayeti
        "reflection" -> R.string.loc_spiritjourneyhome_bugun_dusun
        "dhikr" -> R.string.dhikr_day
        else -> R.string.loc_spiritjourneyhome_bugunun_okumasi
    },
)

@Composable
internal fun SpiritContentCard(
    kind: String,
    item: SpiritItem?,
    saved: Boolean,
    marked: Boolean,
    refreshing: Boolean,
    session: DhikrSession?,
    onRefresh: () -> Unit,
    onFavorite: (String) -> Unit,
    onOpen: () -> Unit,
) {
    val style = spiritStyle(kind)
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Dar ekranda ve büyük yazıda süs çizimi metne yer bırakmak için çekilir.
        val roomy = maxWidth.value / fontScale >= 320
        val surface = if (item == null) Modifier.homeSurface(CardShape) else Modifier.homePressable(CardShape, label = followLabel(kind, session), onClick = onOpen)
        Box(
            surface
                .fillMaxWidth()
                .background(Brush.horizontalGradient(0.45f to White, 1f to style.glow.copy(alpha = 0.75f))),
        ) {
            if (roomy) {
                Image(painterResource(style.art), contentDescription = null, modifier = Modifier.align(Alignment.BottomEnd).size(108.dp, 99.dp))
            }
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.padding(top = 14.dp).size(44.dp).background(style.wash, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(painterResource(style.icon), contentDescription = null, tint = style.tint, modifier = Modifier.size(24.dp))
                }
                Column(Modifier.weight(1f)) {
                    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            (if (marked) stringResource(R.string.loc_spiritjourneyhome_) else "") + cardTitle(kind),
                            style = CardTitle,
                            color = HomeText,
                            modifier = Modifier.weight(1f).padding(vertical = 8.dp).semantics { heading() },
                        )
                        SpiritCardActions(kind, item, saved, refreshing, onRefresh, onFavorite)
                    }
                    Crossfade(item, Modifier.animateContentSize(tween(250)), tween(250), label = "spiritContent") { shown ->
                        Column(
                            Modifier.fillMaxWidth().padding(end = if (roomy) 84.dp else 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (shown == null) Text(intentionEmpty, style = BodySmall, color = HomeTextSecondary) else SpiritCardText(kind, shown, session)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpiritCardText(kind: String, item: SpiritItem, session: DhikrSession?) {
    if ((kind == "intention" || kind == "dhikr") && item.title.isNotBlank()) {
        Text(item.title, style = CardTitle, color = HomeText, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    if (spiritVerseUnavailable(item)) {
        Text(spiritVerseMissing, style = BodySmall, color = HomeTextSecondary)
    } else {
        // Ayet yalnız kelime sınırında kısalır; harekeler ve harf birleşimi bozulmaz.
        spiritArabicPreview(item)?.let {
            Text(it, style = ArabicBody, color = HomeText, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
        }
        Text(
            spiritCardPreview(item),
            style = BodySmall,
            color = HomeTextSecondary,
            maxLines = if (kind == "verse") 2 else 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (kind == "verse") {
        spiritVerseReference(item)?.let { Text(it, style = HomeLabel, color = HomeCalendar) }
    }
    if (kind == "dhikr" && session != null && session.count > 0) DhikrProgress(session)
    if (kind != "intention") {
        // Kartın tamamı aynı eylemi açar; ekran okuyucu onu karttan duyar.
        Text(followLabel(kind, session), style = ButtonLabel, color = HomePrimary, modifier = Modifier.clearAndSetSemantics {})
    }
}

@Composable
private fun followLabel(kind: String, session: DhikrSession?): String = stringResource(
    when {
        kind == "dhikr" && session != null && session.count > 0 && !session.completed -> R.string.spirit_dhikr_resume
        kind == "dhikr" -> R.string.loc_spiritjourneyhome_zikirmatigi_ac
        kind == "reflection" -> R.string.loc_spiritjourneyhome_tumunu_oku
        else -> R.string.loc_spiritjourneyhome_devamini_oku
    },
)

/** Zikirmatikte açık olan sayacı gösterir; günün zikriyle aynı olmayabileceği için adı da yazar. */
@Composable
private fun DhikrProgress(session: DhikrSession) {
    Row(
        Modifier.padding(vertical = 4.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CircularProgressIndicator(
            progress = { if (session.target == 0) 0f else session.count / session.target.toFloat() },
            modifier = Modifier.size(34.dp).clearAndSetSemantics {},
            color = HomeSpirit,
            trackColor = HomeSurfaceGreen,
            strokeWidth = 4.dp,
        )
        Column(Modifier.weight(1f)) {
            Text(session.name, style = ButtonLabel, color = HomeText)
            Text("${session.count} / ${session.target}", style = HomeLabel, color = HomeTextSecondary)
        }
    }
}

@Composable
private fun SpiritCardActions(
    kind: String,
    item: SpiritItem?,
    saved: Boolean,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onFavorite: (String) -> Unit,
) {
    if (item != null && kind != "dhikr") {
        val label = stringResource(if (saved) R.string.loc_spiritjourneyhome_kaydedildi_kaldirmak_icin_dokun else R.string.common_save)
        IconButton(onClick = { onFavorite(item.id) }, modifier = Modifier.size(48.dp)) {
            Crossfade(saved, animationSpec = tween(200), label = "spiritSaved") { on ->
                Icon(if (on) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = label, tint = HomePrimary, modifier = Modifier.size(22.dp))
            }
        }
    }
    if (spiritRefreshRole(kind) != null) {
        IconButton(onClick = onRefresh, enabled = !refreshing, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.Filled.Refresh,
                contentDescription = spiritRefreshLabel(kind),
                tint = HomeTextSecondary,
                modifier = Modifier.size(22.dp).rotate(if (refreshing) spinningAngle() else 0f),
            )
        }
    }
}

@Composable
private fun spinningAngle(): Float {
    val angle by rememberInfiniteTransition(label = "spiritRefresh").animateFloat(
        0f, 360f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Restart), label = "spiritRefreshAngle",
    )
    return angle
}
