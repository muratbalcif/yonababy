package com.yonababy.app.feature.home.page

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.pregnancy.model.progressPercent
import com.yonababy.app.feature.pregnancy.weekBabyDrawable
import com.yonababy.core.designsystem.color.HomeHeroGradient
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomePrimaryDark
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomeText
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.designsystem.theme.HomeWeekNumber
import com.yonababy.core.designsystem.theme.HomeWeekUnit

/** Koyu zeminli hafta çizimlerini kart pembesiyle "screen" karışımına sokar; yeni görsel gerekmez. */
private val BlushFilter = blushFilter(0.60f, 0.22f, 0.43f)

internal fun blushFilter(r: Float, g: Float, b: Float): ColorFilter =
    ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1 - r, 0f, 0f, 0f, r * 255,
                0f, 1 - g, 0f, 0f, g * 255,
                0f, 0f, 1 - b, 0f, b * 255,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PregnancyHeroCard(
    week: Int,
    day: Int,
    trimester: Int?,
    dueDate: String,
    daysRemaining: Int?,
    onOpen: () -> Unit,
) {
    val art = weekBabyDrawable(week)
    Column(
        Modifier
            .fillMaxWidth()
            .homePressable(HomeLargeShape, label = stringResource(R.string.home_week_explore), onClick = onOpen)
            .background(Brush.horizontalGradient(HomeHeroGradient)),
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (art != null) {
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                    Image(
                        painterResource(art),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .fillMaxHeight()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    Brush.horizontalGradient(0f to Color.Transparent, 0.45f to Color.Black),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                        contentScale = ContentScale.Crop,
                        colorFilter = BlushFilter,
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth(0.6f).padding(start = 16.dp, top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier.clip(CircleShape).background(White.copy(alpha = 0.85f)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = HomePrimary, modifier = Modifier.size(14.dp))
                    Text(stringResource(R.string.home_journey_title), style = HomeLabel, color = HomePrimaryDark)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column {
                        Row {
                            Text(stringResource(R.string.home_week_number, week), style = HomeWeekNumber, color = HomeText, modifier = Modifier.alignByBaseline())
                            Text(
                                stringResource(R.string.home_week_unit), style = HomeWeekUnit, color = HomeText,
                                modifier = Modifier.alignByBaseline().padding(start = 4.dp),
                            )
                        }
                        if (day > 0) Text(stringResource(R.string.home_plus_days, day), style = BodySmall, color = HomePrimaryDark)
                    }
                    if (trimester != null && trimester in 1..3) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_home_leaf), contentDescription = null, tint = HomePrimaryDark, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.trimester_chip, trimester), style = HomeLabel, color = HomePrimaryDark)
                        }
                    }
                }
                if (dueDate.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(White.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(painterResource(R.drawable.ic_home_calendar), contentDescription = null, tint = HomePrimaryDark, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(stringResource(R.string.home_due_title), style = HomeLabel, color = HomePrimaryDark)
                            Text(dueDate, style = CardTitle, color = HomeText)
                        }
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(HomeSurfacePink.copy(alpha = 0.82f)).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.home_progress_label), style = BodySmall, color = HomePrimaryDark)
                if (daysRemaining != null && daysRemaining >= 0) {
                    Text(stringResource(R.string.home_days_short, daysRemaining), style = ButtonLabel, color = HomeText)
                }
            }
            PregnancyProgressBar(progressPercent(week, day))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = HomePrimaryDark, modifier = Modifier.size(14.dp))
                Text(stringResource(R.string.home_progress_note), style = HomeLabel, color = HomePrimaryDark)
            }
        }
    }
}

@Composable
fun PregnancyProgressBar(percent: Int) {
    val share = remember { Animatable(0f) }
    LaunchedEffect(percent) { share.animateTo(percent / 100f, tween(300)) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f).height(10.dp).clip(CircleShape).background(White).clearAndSetSemantics { }) {
            Box(Modifier.fillMaxWidth(share.value).fillMaxHeight().clip(CircleShape).background(HomePrimary))
        }
        Text(
            stringResource(R.string.home_percent, percent), style = HomeLabel, color = HomePrimaryDark,
            modifier = Modifier.clip(CircleShape).background(White).padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
