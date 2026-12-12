package com.yonababy.app.feature.spirit.page

import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.home.page.HomeRows
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.ads.page.LocalAdsSettings
import com.yonababy.app.feature.ads.page.NativeAd
import com.yonababy.app.feature.dhikr.model.DhikrSession
import com.yonababy.app.feature.home.page.HomeHeader
import com.yonababy.app.feature.home.page.HomeSkeleton
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.spiritCalmNotice
import com.yonababy.app.feature.spirit.model.spiritHomeMoments
import com.yonababy.app.feature.spirit.model.spiritRefreshBusy
import com.yonababy.app.feature.spirit.model.spiritWeekPill
import com.yonababy.app.ui.ErrorRed
import com.yonababy.core.designsystem.color.HomeBackground
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomePrimaryDark
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeGreeting
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.designsystem.theme.HomeSectionTitle

@Composable
internal fun SpiritJourneyHome(
    journey: SpiritJourney?,
    week: Int?,
    day: Int?,
    born: Boolean,
    loading: Boolean,
    error: String?,
    unread: Int,
    session: DhikrSession?,
    refreshing: Set<String>,
    refreshNotice: String?,
    savedIds: Set<String>,
    done: Set<String>,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    onPage: (String) -> Unit,
    onCounter: () -> Unit,
    onRefresh: (String) -> Unit,
    onDone: (String) -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(HomeSurfacePink, HomeBackground, HomeBackground)))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeHeader(unread, onNotifications, onProfile)
            SpiritHeroSection(if (born) stringResource(R.string.spirit_after_birth) else spiritWeekPill(week, day))
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.spirit_today_content), style = HomeSectionTitle, color = HomeText, modifier = Modifier.semantics { heading() })
            // Kart içeriği dururken oluşan yenileme ve favori hatası burada görünür.
            (refreshNotice ?: error?.takeIf { journey != null })?.let {
                Text(it, style = BodySmall, color = ErrorRed, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            when {
                journey != null -> {
                    val (verse, rest) = spiritHomeMoments(journey).partition { it.first == "verse" || it.first == "reading" }
                    val open = { kind: String, item: SpiritItem? ->
                        if (kind == "dhikr") {
                            onCounter()
                        } else if (item != null) {
                            onDone(kind)
                            onPage("item:${item.id}")
                        }
                    }
                    verse.forEach { (kind, item) ->
                        if (item != null) {
                            SpiritVerseCard(kind, item, kind in done, spiritRefreshBusy(refreshing, kind), { onRefresh(kind) }) { open(kind, item) }
                        }
                    }
                    HomeRows(
                        rest.map { (kind, item) ->
                            {
                                SpiritMomentRow(kind, item, item != null && kind in done, spiritRefreshBusy(refreshing, kind), session, { onRefresh(kind) }) { open(kind, item) }
                            }
                        },
                    )
                }
                loading -> repeat(3) { HomeSkeleton(124.dp) }
                else -> JourneyEmpty(error, onRetry)
            }
        }
        // Sunucudaki yerleşim 0 ise kapalıdır; sıra ne olursa olsun reklam günlük içeriğin arasına girmez.
        if (journey != null && LocalAdsSettings.current.spiritualNativePosition > 0) NativeAd("spiritual")
        SpiritLibrarySection(
            savedCount = savedIds.size,
            onExplore = { onPage("themes") },
            onSaved = { onPage("favorites") },
            onHistory = { onPage("history") },
            onCounter = onCounter,
            onReading = { onPage("reading") },
        )
    }
}

@Composable
private fun SpiritHeroSection(pill: String?) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth.value / fontScale >= 330) {
            val full = maxWidth
            Box(Modifier.fillMaxWidth().heightIn(min = 160.dp), contentAlignment = Alignment.CenterStart) {
                HeroArt(Modifier.align(Alignment.CenterEnd).width(full * 0.47f).height(160.dp))
                HeroText(pill, Modifier.width(full * 0.64f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroText(pill, Modifier.fillMaxWidth())
                HeroArt(Modifier.fillMaxWidth().height(130.dp))
            }
        }
    }
}

@Composable
private fun HeroText(pill: String?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        pill?.let {
            Text(
                it,
                style = HomeLabel,
                color = HomePrimaryDark,
                modifier = Modifier.homeSurface(CircleShape, elevation = 2.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Text(stringResource(R.string.todays_spiritual_journey), style = HomeGreeting, color = HomeText, modifier = Modifier.semantics { heading() })
    }
}

/** Kenarları eriyen çizim; ekran zemininden ayrı bir kutu gibi durmaz. */
@Composable
private fun HeroArt(modifier: Modifier) {
    Image(
        painterResource(R.drawable.manevi_yolculuk),
        contentDescription = stringResource(R.string.calm_drawing_mother),
        contentScale = ContentScale.Crop,
        alignment = BiasAlignment(0.4f, 0f),
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 88.dp, topEnd = 88.dp, bottomStart = 28.dp, bottomEnd = 28.dp))
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(Brush.horizontalGradient(0f to Color.Transparent, 0.28f to Color.Black, 0.9f to Color.Black, 1f to Color.Black.copy(alpha = 0.4f)), blendMode = BlendMode.DstIn)
                drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.5f), 0.12f to Color.Black, 0.82f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            },
    )
}

@Composable
private fun JourneyEmpty(error: String?, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().homeSurface(RoundedCornerShape(22.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.there_no_spiritual_reading_set_aside), style = CardTitle, color = HomeText)
        Text(spiritCalmNotice(error), style = BodySmall, color = HomeTextSecondary)
        if (!error.isNullOrBlank()) {
            TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.common_retry), style = ButtonLabel, color = HomePrimary)
            }
        }
    }
}
