package com.yonababy.app.feature.home.page

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonababy.app.ui.White
import com.yonababy.core.designsystem.color.HomePrimary

internal val HomeLargeShape = RoundedCornerShape(26.dp)
internal val HomeSmallShape = RoundedCornerShape(18.dp)

internal fun Modifier.homeSurface(shape: Shape, color: Color = White, elevation: Dp = 6.dp): Modifier = this
    .shadow(elevation, shape, ambientColor = HomePrimary.copy(alpha = 0.10f), spotColor = HomePrimary.copy(alpha = 0.18f))
    .clip(shape)
    .background(color)

/** Basınca hafif küçülür. Sistem animasyonları kapalıysa Compose geçişi anında bitirir. */
internal fun Modifier.homePressable(
    shape: Shape,
    color: Color = White,
    label: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(150), label = "homePress")
    graphicsLayer { scaleX = scale; scaleY = scale }
        .homeSurface(shape, color)
        .clickable(source, ripple(), onClickLabel = label, role = Role.Button, onClick = onClick)
}
