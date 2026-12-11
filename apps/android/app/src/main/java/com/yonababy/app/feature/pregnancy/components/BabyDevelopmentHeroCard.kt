package com.yonababy.app.feature.pregnancy.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.home.model.homeActionColumns
import com.yonababy.app.feature.home.page.HomeLargeShape
import com.yonababy.app.feature.home.page.blushFilter
import com.yonababy.app.feature.home.page.homeSurface
import com.yonababy.app.feature.pregnancy.model.WeekFruit
import com.yonababy.app.feature.pregnancy.model.weekTrimester
import com.yonababy.app.feature.pregnancy.state.PregnancySizeUi
import com.yonababy.app.feature.pregnancy.weekBabyDrawable
import com.yonababy.core.designsystem.color.BabyHeroGradient
import com.yonababy.core.designsystem.color.HomeOrange
import com.yonababy.core.designsystem.color.HomePeach
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomePrimaryDark
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.HomeTextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.BabyMeasure
import com.yonababy.core.designsystem.theme.BabyWeekTitle
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.HomeLabel

private val ArtFilter = blushFilter(0.72f, 0.36f, 0.58f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BabyDevelopmentHeroCard(week: Int, isCurrent: Boolean, size: PregnancySizeUi?) {
    Column(
        Modifier
            .fillMaxWidth()
            .homeSurface(HomeLargeShape)
            .background(Brush.verticalGradient(BabyHeroGradient))
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(R.string.week_heading, week), style = BabyWeekTitle, color = HomePrimaryDark, modifier = Modifier.semantics { heading() })
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.trimester_chip, weekTrimester(week)), style = HomeLabel, color = HomePrimaryDark,
                    modifier = Modifier.clip(CircleShape).background(White.copy(alpha = 0.75f)).padding(horizontal = 12.dp, vertical = 6.dp),
                )
                if (isCurrent) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = HomePrimary, modifier = Modifier.size(12.dp))
                        Text(stringResource(R.string.week_now_hint), style = HomeLabel, color = HomePrimaryDark)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Crossfade(week, animationSpec = tween(250), label = "weekArt") { BabyArt(it) }
            Sparkle(Alignment.TopStart, 22, 18)
            Sparkle(Alignment.BottomStart, 34, -26)
            Sparkle(Alignment.TopEnd, -20, 30)
            Sparkle(Alignment.BottomEnd, -30, -18)
        }
        BabyMeasurementRow(week, size)
        EstimateNote(size)
    }
}

/** Kenarları ışık halesiyle eriyen çizim; kart zemininden ayrı bir kutu gibi durmaz. */
@Composable
private fun BabyArt(week: Int) {
    val art = weekBabyDrawable(week)
    if (art == null) {
        Text(
            stringResource(R.string.there_no_development_illustration_week), style = Body, color = HomePrimaryDark,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp),
        )
        return
    }
    Image(
        painterResource(art),
        contentDescription = stringResource(R.string.week_art, week),
        modifier = Modifier
            .heightIn(max = 220.dp)
            .aspectRatio(4f / 3f, matchHeightConstraintsFirst = true)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val area = this.size
                // Yatay elips hale; başın kesilmemesi için dikeyde daha geniştir.
                scale(1f, area.height * 1.2f / area.width, center) {
                    drawRect(
                        Brush.radialGradient(0.6f to Color.Black, 1f to Color.Transparent, center = center, radius = area.width / 2),
                        topLeft = Offset(-area.width, -area.width),
                        size = Size(area.width * 3, area.width * 3),
                        blendMode = BlendMode.DstIn,
                    )
                }
                drawRect(
                    Brush.verticalGradient(0f to Color.Transparent, 0.08f to Color.Black, 0.88f to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn,
                )
            },
        contentScale = ContentScale.Crop,
        colorFilter = ArtFilter,
    )
}

@Composable
private fun BoxScope.Sparkle(place: Alignment, x: Int, y: Int) {
    Icon(
        painterResource(R.drawable.ic_sparkle), contentDescription = null, tint = White,
        modifier = Modifier.align(place).offset(x.dp, y.dp).size(18.dp),
    )
}

private data class Measure(val icon: Int, val value: String, val label: String, val description: String)

@Composable
private fun BabyMeasurementRow(week: Int, size: PregnancySizeUi?) {
    val trimester = weekTrimester(week)
    val items = buildList {
        if (size != null) {
            add(Measure(R.drawable.ic_week_ruler, size.lengthAmount, stringResource(R.string.week_length) + " · " + size.measurementShort, size.lengthLine))
            size.weightAmount?.let { add(Measure(R.drawable.ic_week_weight, it, stringResource(R.string.week_weight), size.weightLine.orEmpty())) }
        }
        add(
            Measure(
                R.drawable.ic_home_calendar, stringResource(R.string.week_stat_trimester_value, trimester),
                stringResource(R.string.week_stat_trimester), stringResource(R.string.trimester_chip, trimester),
            ),
        )
    }
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = homeActionColumns(maxWidth.value, fontScale, items.size)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { BabyMeasurementItem(it, Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        }
    }
}

@Composable
private fun BabyMeasurementItem(item: Measure, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(White.copy(alpha = 0.78f))
            .clearAndSetSemantics { contentDescription = item.description }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(item.icon), contentDescription = null, tint = HomePrimary, modifier = Modifier.size(20.dp))
        Text(item.value, style = BabyMeasure, color = HomeText, textAlign = TextAlign.Center)
        Text(item.label, style = HomeLabel, color = HomeTextSecondary, textAlign = TextAlign.Center)
    }
}

@Composable
private fun EstimateNote(size: PregnancySizeUi?) {
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { open = !open }.animateContentSize(tween(200)),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = HomePrimaryDark, modifier = Modifier.size(16.dp))
            Text(stringResource(R.string.week_estimate_note), style = HomeLabel, color = HomePrimaryDark)
        }
        if (open) {
            val lines = listOfNotNull(stringResource(R.string.illustration_development_not_medical_image_measurement), size?.measurementLine, size?.disclaimer, size?.sourceLine)
            Text(lines.joinToString("\n"), style = HomeLabel, color = HomePrimaryDark)
        }
    }
}

@Composable
fun BabySizeComparisonCard(fruit: WeekFruit) {
    val locale = LocalConfiguration.current.locales[0]
    Row(
        Modifier
            .fillMaxWidth()
            .homeSurface(RoundedCornerShape(20.dp), HomePeach, 3.dp)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(painterResource(fruitDrawable(fruit.assetName)), contentDescription = null, modifier = Modifier.size(64.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.week_size_title), style = HomeLabel, color = HomeTextSecondary)
            Text(stringResource(R.string.week_size_like, fruit.name.lowercase(locale)), style = BabyMeasure, color = HomeText)
            Text(stringResource(R.string.week_fruit_comparison), style = BodySmall, color = HomeTextSecondary)
        }
        Icon(painterResource(R.drawable.ic_week_ruler), contentDescription = null, tint = HomeOrange, modifier = Modifier.size(24.dp))
    }
}

private fun fruitDrawable(assetName: String): Int = when (assetName) {
    "week_fruit_poppy_seed" -> R.drawable.week_fruit_poppy_seed
    "week_fruit_apple_seed" -> R.drawable.week_fruit_apple_seed
    "week_fruit_lentil" -> R.drawable.week_fruit_lentil
    "week_fruit_blueberry" -> R.drawable.week_fruit_blueberry
    "week_fruit_kidney_bean" -> R.drawable.week_fruit_kidney_bean
    "week_fruit_grape" -> R.drawable.week_fruit_grape
    "week_fruit_strawberry" -> R.drawable.week_fruit_strawberry
    "week_fruit_fig" -> R.drawable.week_fruit_fig
    "week_fruit_lime" -> R.drawable.week_fruit_lime
    "week_fruit_lemon" -> R.drawable.week_fruit_lemon
    "week_fruit_peach" -> R.drawable.week_fruit_peach
    "week_fruit_apple" -> R.drawable.week_fruit_apple
    "week_fruit_avocado" -> R.drawable.week_fruit_avocado
    "week_fruit_pomegranate" -> R.drawable.week_fruit_pomegranate
    "week_fruit_mango" -> R.drawable.week_fruit_mango
    "week_fruit_banana" -> R.drawable.week_fruit_banana
    "week_fruit_coconut" -> R.drawable.week_fruit_coconut
    "week_fruit_grapefruit" -> R.drawable.week_fruit_grapefruit
    "week_fruit_melon" -> R.drawable.week_fruit_melon
    "week_fruit_pineapple" -> R.drawable.week_fruit_pineapple
    "week_fruit_papaya" -> R.drawable.week_fruit_papaya
    "week_fruit_watermelon" -> R.drawable.week_fruit_watermelon
    else -> error("WeekFruit catalog contains an unbundled asset")
}
