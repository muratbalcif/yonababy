package com.yonababy.app.feature.spirit.page

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import com.yonababy.app.R
import com.yonababy.app.feature.ads.model.AdsConfig
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.ads.page.NativeAd
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritMoment
import com.yonababy.app.feature.spirit.model.intentionEmpty
import com.yonababy.app.feature.spirit.model.spiritCalmNotice
import com.yonababy.app.feature.spirit.model.spiritRefreshBusy
import com.yonababy.app.feature.spirit.model.spiritRefreshLabel
import com.yonababy.app.feature.spirit.model.spiritRefreshRole
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.feature.spirit.model.spiritCardArabic
import com.yonababy.app.feature.spirit.model.spiritCardPreview
import com.yonababy.app.feature.spirit.model.spiritVerseMissing
import com.yonababy.app.feature.spirit.model.spiritVerseUnavailable
import com.yonababy.app.feature.spirit.model.journeyDoneCount
import com.yonababy.app.feature.spirit.model.journeyFinished
import com.yonababy.app.feature.spirit.model.journeyStepKinds
import com.yonababy.app.feature.spirit.model.spiritMoments
import com.yonababy.app.feature.spirit.model.spiritVerseReference
import com.yonababy.app.feature.spirit.model.spiritWeekPill
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Lavender
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.SageWash
import com.yonababy.app.ui.Spiritual
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White

private val Cream = Page
private val Ink = TextPrimary
private val Muted = TextSecondary
private val Clay = DeepFuchsia
private val Sage = com.yonababy.app.ui.Sage
private val Plum = Spiritual
private val CardShape = RoundedCornerShape(20.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpiritJourneyHome(
    journey: SpiritJourney?,
    week: Int?,
    day: Int?,
    loading: Boolean,
    error: String?,
    journalOpen: Boolean,
    noteSaving: Boolean,
    onBack: () -> Unit,
    onFavorites: () -> Unit,
    onOpen: (String) -> Unit,
    onJournal: () -> Unit,
    onThemes: () -> Unit,
    onHistory: () -> Unit,
    onReading: () -> Unit,
    onSaveNote: (String) -> Unit,
    onCounter: () -> Unit = {},
    refreshing: Set<String> = emptySet(),
    refreshNotice: String? = null,
    onRefresh: (String) -> Unit = {},
    savedIds: Set<String> = emptySet(),
    done: Set<String> = emptySet(),
    onFavorite: (String) -> Unit = {},
    onDone: (String) -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val moments = spiritMoments(journey)
    val steps = journeyStepKinds(journey)
    val finished = journeyFinished(steps, done)
    Column(
        Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        JourneyBar(onBack, onFavorites)
        spiritWeekPill(week, day)?.let { pill ->
            Surface(shape = RoundedCornerShape(20.dp), color = White) {
                Text(pill, color = Plum, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
        JourneyHero()
      /*  if (steps.isNotEmpty()) {
            Text(
                "${journeyDoneCount(steps, done)} / ${steps.size}",
                color = Muted,
                fontSize = 14.sp,
            )
        }*/
        if (finished) {
            Text(stringResource(R.string.have_completed_todays_journey), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
        }
        when {
            loading && journey == null -> JourneySkeleton()
            journey == null && !error.isNullOrBlank() -> {
                IntentionEmpty(false) {}
                JourneyEmpty(error, onRetry)
            }
            journey == null -> JourneyEmpty(error, onRetry)
            else -> {
                val cards = buildList {
                    add(moments.firstOrNull { it.kind == "intention" })
                    addAll(moments.filter { it.kind != "intention" })
                }
                cards.forEachIndexed { index, moment ->
                    if (moment == null) {
                        IntentionEmpty(spiritRefreshBusy(refreshing, "intention")) { onRefresh("intention") }
                    } else {
                        MomentCard(
                            moment,
                            journalOpen,
                            spiritRefreshBusy(refreshing, moment.kind),
                            saved = moment.item.id in savedIds,
                            marked = moment.kind in done,
                            onRefresh = onRefresh,
                            onFavorite = onFavorite,
                        ) {
                            if (moment.kind != "dhikr") {
                                onDone(moment.kind)
                            }
                            when {
                                moment.kind == "reflection" && journalOpen -> onJournal()
                                moment.kind == "dhikr" -> onCounter()
                                else -> onOpen("item:${moment.item.id}")
                            }
                        }
                    }
                    if (index + 1 == AdsConfig.spiritualNativePosition) {
                        NativeAd("spiritual")
                    }
                }
            }
        }
        refreshNotice?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
        if (!loading && journey != null) {
            //Text("Bugünün küçük adımı", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            //QuietLink(if ("step" in done) "Tamamlandı" else "Tamamlandı olarak işaretle", { onDone("step") })
            BabyNote(journey.prompt, journey.babyNote, noteSaving, onSaveNote)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            QuietLink(stringResource(R.string.explore), onThemes)
            QuietLink(stringResource(R.string.spirit_favorites_title), onFavorites)
            QuietLink(stringResource(R.string.history), onHistory)
            QuietLink(stringResource(R.string.dhikr_counter), onCounter)
            QuietLink(stringResource(R.string.reading_settings), onReading)
        }
    }
}

@Composable
private fun JourneyBar(onBack: () -> Unit, onFavorites: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = Ink)
        }
        Text(stringResource(R.string.spiritual_journey), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onFavorites, modifier = Modifier.align(Alignment.CenterEnd)) {
            Icon(ImageVector.vectorResource(R.drawable.ic_heart), contentDescription = stringResource(R.string.favorites), tint = Clay, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun JourneyHero() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.todays_spiritual_journey), color = Ink, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.few_quiet_minutes_yourself_today_can),
                color = Muted,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
        }
        Image(
            painter = painterResource(R.drawable.manevi_yolculuk),
            contentDescription = stringResource(R.string.calm_drawing_mother),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(108.dp)
                .clip(RoundedCornerShape(24.dp)),
        )
    }
}

@Composable
private fun MomentCard(
    moment: SpiritMoment,
    journalOpen: Boolean,
    refreshing: Boolean,
    saved: Boolean,
    marked: Boolean,
    onRefresh: (String) -> Unit,
    onFavorite: (String) -> Unit,
    onClick: () -> Unit,
) {
    val item = moment.item
    val quote = moment.kind == "intention"
    val wash = when (moment.kind) {
        "prayer" -> Lavender
        "reflection" -> Lavender
        else -> SageWash
    }
    val tint = when (moment.kind) {
        "prayer" -> Clay
        "reflection" -> Plum
        else -> Sage
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = if (moment.kind == "dhikr") "Zikir. Zikirmatiği aç." else cardTitle(moment.kind, item)
            },
        shape = CardShape,
        color = White,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, wash),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(36.dp).background(wash, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(ImageVector.vectorResource(cardIcon(moment.kind)), contentDescription = cardTitle(moment.kind, item), tint = tint, modifier = Modifier.size(18.dp))
                }
                Text(
                    (if (marked) "✓ " else "") + cardTitle(moment.kind, item),
                    color = Ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (moment.kind == "prayer" || moment.kind == "verse") {
                    IconButton(onClick = { onFavorite(item.id) }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            if (saved) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (saved) "Kaydedildi. Kaldırmak için dokun." else "Kaydet",
                            tint = Clay,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (spiritRefreshRole(moment.kind) != null) {
                    RefreshMark(moment.kind, refreshing) { onRefresh(moment.kind) }
                } else if (quote) {
                    Icon(ImageVector.vectorResource(R.drawable.ic_right), contentDescription = null, tint = Clay, modifier = Modifier.size(18.dp))
                }
            }
            if (quote && item.title.isNotBlank()) {
                Text(item.title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp)
            }
            if (spiritVerseUnavailable(item)) {
                Text(spiritVerseMissing, color = Ink, fontSize = 14.sp, lineHeight = 22.sp)
            } else {
                spiritCardArabic(item)?.let { arabic ->
                    Text(arabic, color = Ink, fontSize = 18.sp, lineHeight = 30.sp, textAlign = TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
                }
                Text(
                    spiritCardPreview(item),
                    color = Ink,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    maxLines = if (quote) 4 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (moment.kind == "verse") {
                spiritVerseReference(item)?.let { Text(it, color = Muted, fontSize = 13.sp) }
            }
            if (!quote) {
                Text(
                    when {
                        moment.kind == "reflection" && journalOpen -> "Anı defterine yaz →"
                        moment.kind == "dhikr" -> "Zikirmatiği aç →"
                        else -> "Devamını oku →"
                    },
                    color = Clay,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (!isKeyboardVisible()) BannerAd()
        }
    }
}


@Composable
fun isKeyboardVisible(): Boolean {
    val imePx = WindowInsets.ime.getBottom(LocalDensity.current)
    val keyboard = imePx > 0
    return keyboard
}
@Composable
private fun RefreshMark(kind: String, spinning: Boolean, onClick: () -> Unit) {
    if (spinning) {
        SpinningRefresh(kind)
    } else {
        StillRefresh(kind, onClick)
    }
}

@Composable
private fun StillRefresh(kind: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(Icons.Filled.Refresh, contentDescription = spiritRefreshLabel(kind), tint = Muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SpinningRefresh(kind: String) {
    val transition = rememberInfiniteTransition(label = "spirit-refresh")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Restart),
        label = "spirit-refresh-angle",
    )
    IconButton(onClick = {}, enabled = false, modifier = Modifier.size(40.dp)) {
        Icon(
            Icons.Filled.Refresh,
            contentDescription = spiritRefreshLabel(kind),
            tint = Muted,
            modifier = Modifier.size(20.dp).rotate(angle),
        )
    }
}

@Composable
private fun JourneySkeleton() {
    Box(Modifier.fillMaxWidth().height(132.dp).clip(CardShape).background(White))
    repeat(3) {
        Box(Modifier.fillMaxWidth().height(104.dp).clip(CardShape).background(White))
    }
}

@Composable
private fun IntentionEmpty(refreshing: Boolean, onRefresh: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = White,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, SageWash),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(36.dp).background(SageWash, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(ImageVector.vectorResource(R.drawable.ic_filiz), contentDescription = stringResource(R.string.todays_intention), tint = Sage, modifier = Modifier.size(18.dp))
                }
                Text(stringResource(R.string.todays_intention), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                RefreshMark("intention", refreshing, onRefresh)
            }
            Text(intentionEmpty, color = Ink, fontSize = 14.sp, lineHeight = 22.sp)
        }
    }
}

@Composable
private fun JourneyEmpty(error: String?, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.there_no_spiritual_reading_set_aside), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
        Text(spiritCalmNotice(error), color = Muted, fontSize = 14.sp, lineHeight = 20.sp)
        if (!error.isNullOrBlank()) {
            QuietLink(stringResource(R.string.common_retry), onRetry)
        }
    }
}

@Composable
private fun QuietLink(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Muted,
        fontSize = 14.sp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .semantics { role = Role.Button; contentDescription = label }
            .padding(vertical = 8.dp),
    )
}

private fun cardTitle(kind: String, item: SpiritItem): String = when (kind) {
    "intention" -> "Bugünün niyeti"
    "prayer" -> "Bugünün duası"
    "verse" -> "Bugünün ayeti"
    "reflection" -> "Bugün düşün"
    "dhikr" -> "Zikir"
    else -> item.title.ifBlank { "Bugünün okuması" }
}

private fun cardIcon(kind: String): Int = when (kind) {
    "prayer" -> R.drawable.ic_hands
    "verse", "reading" -> R.drawable.ic_book
    "reflection" -> R.drawable.ic_heart
    "dhikr" -> R.drawable.ic_beads
    else -> R.drawable.ic_filiz
}
