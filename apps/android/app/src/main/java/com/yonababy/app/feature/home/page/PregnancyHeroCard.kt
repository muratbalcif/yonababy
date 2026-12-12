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
import androidx.compose.foundation.shape.CircleShape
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
                Modifier.fillMaxWidth(0.6f).padding(horizontal = 16.dp, vertical = 44.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FlowRow {
                    Text(stringResource(R.string.home_week_number, week), style = HomeWeekNumber, color = HomeText, modifier = Modifier.alignByBaseline())
                    Text(
                        stringResource(R.string.home_week_unit), style = HomeWeekUnit, color = HomeText,
                        modifier = Modifier.alignByBaseline().padding(start = 4.dp),
                    )
                }
                val detail = listOfNotNull(
                    stringResource(R.string.home_plus_days, day).takeIf { day > 0 },
                    trimester?.takeIf { it in 1..3 }?.let { stringResource(R.string.trimester_chip, it) },
                )
                if (detail.isNotEmpty()) Text(detail.joinToString(" · "), style = BodySmall, color = HomePrimaryDark)
            }
        }
        Column(
            Modifier.fillMaxWidth().background(HomeSurfacePink.copy(alpha = 0.82f)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PregnancyProgressBar(progressPercent(week, day))
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (dueDate.isNotBlank()) {
                    Text(stringResource(R.string.home_due_title) + ": " + dueDate, style = BodySmall, color = HomePrimaryDark)
                }
                if (daysRemaining != null && daysRemaining >= 0) {
                    Text(stringResource(R.string.home_days_short, daysRemaining), style = ButtonLabel, color = HomeText)
                }
            }
        }
    }
}

@Composable
fun PregnancyProgressBar(percent: Int) {
    val share = remember { Animatable(0f) }
    LaunchedEffect(percent) { share.animateTo(percent / 100f, tween(300)) }
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(White).clearAndSetSemantics { }) {
        Box(Modifier.fillMaxWidth(share.value).fillMaxHeight().clip(CircleShape).background(HomePrimary))
    }
}
