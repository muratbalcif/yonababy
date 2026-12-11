package com.yonababy.app.feature.home.page

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.yonababy.app.R
import com.yonababy.core.designsystem.color.HomeSurfacePink

@Composable
fun HomeSkeleton(height: Dp) {
    val label = stringResource(R.string.home_loading)
    val pulse by rememberInfiniteTransition(label = "homeSkeleton").animateFloat(
        1f, 0.5f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "homeSkeletonAlpha",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { alpha = pulse }
            .clip(HomeLargeShape)
            .background(HomeSurfacePink)
            .semantics { contentDescription = label },
    )
}
