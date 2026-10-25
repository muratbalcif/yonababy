package com.yonababy.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.yonababy.core.designsystem.color.Background
import com.yonababy.core.designsystem.color.Border
import com.yonababy.core.designsystem.color.DeepFuchsia
import com.yonababy.core.designsystem.color.DeepSage
import com.yonababy.core.designsystem.color.Error
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.FuchsiaWash
import com.yonababy.core.designsystem.color.SageWash
import com.yonababy.core.designsystem.color.SoftRose
import com.yonababy.core.designsystem.color.SurfaceWhite
import com.yonababy.core.designsystem.color.TextPrimary
import com.yonababy.core.designsystem.color.TextSecondary
import com.yonababy.core.designsystem.color.White

@Composable
fun YonababyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Fuchsia,
            onPrimary = White,
            primaryContainer = FuchsiaWash,
            onPrimaryContainer = DeepFuchsia,
            secondary = DeepSage,
            onSecondary = White,
            secondaryContainer = SageWash,
            onSecondaryContainer = DeepSage,
            tertiary = SoftRose,
            onTertiary = TextPrimary,
            background = Background,
            onBackground = TextPrimary,
            surface = SurfaceWhite,
            onSurface = TextPrimary,
            surfaceVariant = FuchsiaWash,
            onSurfaceVariant = TextSecondary,
            outline = Border,
            error = Error,
            onError = White,
        ),
        typography = YonababyTypography,
        content = content,
    )
}
