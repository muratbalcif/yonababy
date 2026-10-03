
package com.yonababy.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun YonababyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = DeepRose,
            onPrimary = White,
            primaryContainer = RoseContainer,
            onPrimaryContainer = Color(0xFF593343),

            secondary = DeepSage,
            onSecondary = White,
            secondaryContainer = SageContainer,
            onSecondaryContainer = Color(0xFF314A3B),

            tertiary = Color(0xFFC58A72),
            onTertiary = White,

            background = Background,
            onBackground = TextPrimary,

            surface = SurfaceWhite,
            onSurface = TextPrimary,
            surfaceVariant = RoseContainer,
            onSurfaceVariant = TextSecondary,

            outline = Border,
            error = Error,
            onError = White
        ),
        content = content
    )
}


@Composable
fun PrimaryButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DeepRose,
            contentColor = White,
            disabledContainerColor = RoseContainer,
            disabledContentColor = TextSecondary
        ),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 14.dp
        )
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SecondaryButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = White,
            contentColor = DeepRose,
            disabledContainerColor = White,
            disabledContentColor = TextSecondary
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) DeepRose else Border
        ),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 14.dp
        )
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun QuietLink(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = DeepRose,
            disabledContentColor = TextSecondary
        )
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

