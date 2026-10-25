package com.yonababy.app.feature.spirit.model

import androidx.compose.ui.graphics.Color

data class SpiritReading(
    val scale: Float,
    val theme: String,
    val showArabic: Boolean,
    val keepAwake: Boolean,
)

data class SpiritPalette(
    val background: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
)
