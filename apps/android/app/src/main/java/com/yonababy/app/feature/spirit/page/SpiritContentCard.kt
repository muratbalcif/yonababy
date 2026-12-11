package com.yonababy.app.feature.spirit.page

import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.dhikr.model.DhikrSession
import com.yonababy.app.feature.home.page.homePressable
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
import com.yonababy.core.designsystem.color.HomeSpirit
import com.yonababy.core.designsystem.color.HomeSurfaceBlueSoft
import com.yonababy.core.designsystem.color.HomeSurfaceGreen
import com.yonababy.core.designsystem.color.HomeSurfaceGreenSoft
import com.yonababy.core.designsystem.color.HomeSurfaceLavender
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.ArabicBody
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeLabel

private val CardShape = RoundedCornerShape(22.dp)

/** Her içerik türünün renk kimliği. */
internal data class SpiritStyle(
    @param:DrawableRes val icon: Int,
    val tint: Color,
    val wash: Color,
)

internal fun spiritStyle(kind: String): SpiritStyle = when (kind) {
    "verse", "reading" -> SpiritStyle(R.drawable.ic_home_book, HomeCalendar, HomeSurfaceLavender)
    "prayer" -> SpiritStyle(R.drawable.ic_home_dua, HomeHealth, HomeSurfacePink)
    "reflection" -> SpiritStyle(R.drawable.ic_heart, HomeBirth, HomeSurfaceBlueSoft)
    "dhikr" -> SpiritStyle(R.drawable.ic_spirit_beads, HomeSpirit, HomeSurfaceGreen)
    else -> SpiritStyle(R.drawable.ic_filiz, HomeNutrition, HomeSurfaceGreenSoft)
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

/** Günün ayeti öne çıkar; Arapça metin ve çizim yalnız bu kartta durur. */
@Composable
internal fun SpiritVerseCard(kind: String, item: SpiritItem, marked: Boolean, refreshing: Boolean, onRefresh: () -> Unit, onOpen: () -> Unit) {
    val style = spiritStyle(kind)
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Dar ekranda ve büyük yazıda süs çizimi metne yer bırakmak için çekilir.
        val roomy = maxWidth.value / fontScale >= 320
        Box(Modifier.homePressable(CardShape, style.wash, followLabel(kind), onOpen).fillMaxWidth()) {
            if (roomy) {
                Image(painterResource(R.drawable.spirit_art_mosque), contentDescription = null, modifier = Modifier.align(Alignment.BottomEnd).size(108.dp, 99.dp))
            }
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MomentTitle(kind, marked, Modifier.weight(1f))
                    RefreshButton(kind, refreshing, onRefresh)
                }
                Crossfade(item, Modifier.animateContentSize(tween(250)), tween(250), label = "spiritVerse") { shown ->
                    Column(Modifier.fillMaxWidth().padding(end = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (spiritVerseUnavailable(shown)) {
                            Text(spiritVerseMissing, style = BodySmall, color = HomeTextSecondary)
                        } else {
                            // Ayet yalnız kelime sınırında kısalır; harekeler ve harf birleşimi bozulmaz.
                            spiritArabicPreview(shown)?.let {
                                Text(it, style = ArabicBody, color = HomeText, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                            }
                            Text(
                                spiritCardPreview(shown), style = BodySmall, color = HomeTextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = if (roomy) 92.dp else 0.dp),
                            )
                        }
                        spiritVerseReference(shown)?.let { Text(it, style = HomeLabel, color = HomeCalendar) }
                    }
                }
            }
        }
    }
}

/** Diğer içerikler tek kartta satır olarak durur; favori ve paylaşım detay ekranındadır. */
@Composable
internal fun SpiritMomentRow(
    kind: String,
    item: SpiritItem?,
    marked: Boolean,
    refreshing: Boolean,
    session: DhikrSession?,
    onRefresh: () -> Unit,
    onOpen: () -> Unit,
) {
    val style = spiritStyle(kind)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = item != null, onClickLabel = followLabel(kind), role = Role.Button, onClick = onOpen)
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).background(style.wash, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(style.icon), contentDescription = null, tint = style.tint, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            MomentTitle(kind, marked, Modifier)
            Crossfade(item, Modifier.animateContentSize(tween(250)), tween(250), label = "spiritMoment") { shown ->
                val text = when {
                    shown == null -> intentionEmpty
                    kind != "dhikr" -> spiritCardPreview(shown)
                    // Açık sayaç günün zikriyle aynı olmayabilir; bu yüzden adıyla yazılır.
                    session != null && session.count > 0 && !session.completed -> "${session.name} · ${session.count} / ${session.target}"
                    else -> shown.title.ifBlank { spiritCardPreview(shown) }
                }
                Text(text, style = BodySmall, color = HomeTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (spiritRefreshRole(kind) != null) {
            RefreshButton(kind, refreshing, onRefresh)
        } else {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = HomeTextSecondary, modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun MomentTitle(kind: String, marked: Boolean, modifier: Modifier) {
    Text(
        (if (marked) stringResource(R.string.loc_spiritjourneyhome_) else "") + cardTitle(kind),
        style = CardTitle, color = HomeText, modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun followLabel(kind: String): String =
    stringResource(if (kind == "dhikr") R.string.loc_spiritjourneyhome_zikirmatigi_ac else R.string.loc_spiritjourneyhome_devamini_oku)

@Composable
private fun RefreshButton(kind: String, refreshing: Boolean, onRefresh: () -> Unit) {
    IconButton(onClick = onRefresh, enabled = !refreshing, modifier = Modifier.size(48.dp)) {
        Icon(
            Icons.Filled.Refresh,
            contentDescription = spiritRefreshLabel(kind),
            tint = HomeTextSecondary,
            modifier = Modifier.size(20.dp).rotate(if (refreshing) spinningAngle() else 0f),
        )
    }
}

@Composable
private fun spinningAngle(): Float {
    val angle by rememberInfiniteTransition(label = "spiritRefresh").animateFloat(
        0f, 360f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Restart), label = "spiritRefreshAngle",
    )
    return angle
}
