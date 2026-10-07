package com.yonababy.app.feature.spirit.page

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.foundation.Image
import com.yonababy.app.R
import com.yonababy.app.feature.ads.model.AdsConfig
import com.yonababy.app.feature.ads.page.NativeAd
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritMoment
import com.yonababy.app.feature.spirit.model.spiritCalmNotice
import com.yonababy.app.feature.spirit.model.spiritCardArabic
import com.yonababy.app.feature.spirit.model.spiritCardPreview
import com.yonababy.app.feature.spirit.model.spiritVerseMissing
import com.yonababy.app.feature.spirit.model.spiritVerseUnavailable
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
) {
    val moments = spiritMoments(journey)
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
        if (moments.isNotEmpty()) {
            JourneyProgress(moments.size)
        }
        when {
            loading && moments.isEmpty() -> JourneySkeleton()
            moments.isEmpty() -> JourneyEmpty(error)
            else -> moments.forEachIndexed { index, moment ->
                MomentCard(moment, journalOpen) {
                    when {
                        moment.kind == "reflection" && journalOpen -> onJournal()
                        moment.kind == "dhikr" -> onCounter()
                        else -> onOpen("item:${moment.item.id}")
                    }
                }
                if (index + 1 == AdsConfig.spiritualNativePosition) {
                    NativeAd("spiritual")
                }
            }
        }
        if (!loading && journey != null) {
            BabyNote(journey.prompt, journey.babyNote, noteSaving, onSaveNote)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            QuietLink("Temalar", onThemes)
            QuietLink("Zikirmatik", onCounter)
            QuietLink("Son okunanlar", onHistory)
            QuietLink("Okuma ayarları", onReading)
        }
    }
}

@Composable
private fun JourneyBar(onBack: () -> Unit, onFavorites: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Ink)
        }
        Text("Manevi Yolculuk", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onFavorites, modifier = Modifier.align(Alignment.CenterEnd)) {
            Icon(ImageVector.vectorResource(R.drawable.ic_heart), contentDescription = "Favoriler", tint = Clay, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun JourneyHero() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bugünün\nmanevi yolculuğu", color = Ink, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Sana, bebeğine ve bu özel yolculuğuna iyi gelecek küçük bir durak.",
                color = Muted,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
        }
        Image(
            painter = painterResource(R.drawable.manevi_yolculuk),
            contentDescription = "Sakin bir anne çizimi",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(108.dp)
                .clip(RoundedCornerShape(24.dp)),
        )
    }
}

@Composable
private fun JourneyProgress(count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { index ->
            if (index > 0) {
                Box(Modifier.width(16.dp).height(2.dp).background(Sage.copy(alpha = 0.7f)))
            }
            Box(
                Modifier
                    .size(if (index == 0) 10.dp else 8.dp)
                    .then(if (index == 0) Modifier.background(Clay, CircleShape) else Modifier.border(1.5.dp, Sage, CircleShape)),
            )
        }
    }
}

@Composable
private fun MomentCard(moment: SpiritMoment, journalOpen: Boolean, onClick: () -> Unit) {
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
                Text(cardTitle(moment.kind, item), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (quote) {
                    Icon(ImageVector.vectorResource(R.drawable.ic_right), contentDescription = null, tint = Clay, modifier = Modifier.size(18.dp))
                }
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
        }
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
private fun JourneyEmpty(error: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Bugün için sana ayrılmış bir manevi içerik bulunmuyor.", color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
        Text(spiritCalmNotice(error), color = Muted, fontSize = 14.sp, lineHeight = 20.sp)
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
    "prayer" -> "Dua"
    "verse" -> "Bir ayet"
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
