
package com.yonababy.app.ui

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

// Brand colors
val Cream = Color(0xFFF5F9F8)
val Ink = Color(0xFF263735)
val MutedInk = Color(0xFF526E75)

val Clay = Color(0xFF38817D)
val ClayPressed = Color(0xFF204A46)
val ClayWash = Color(0xFFCFE3DA)

val Leaf = Color(0xFF9DB9AA)
val Spiritual = Color(0xFF72938D)
val ErrorRed = Color(0xFFB65F5F)

private val White = Color(0xFFFFFFFF)
private val SkyMist = Color(0xFFDCEAF0)
private val OutlineColor = Color(0xFFB8CCC6)

@Composable
fun YonababyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Clay,
            onPrimary = White,
            primaryContainer = ClayWash,
            onPrimaryContainer = Ink,

            secondary = Spiritual,
            onSecondary = White,
            secondaryContainer = SkyMist,
            onSecondaryContainer = Ink,

            background = Cream,
            onBackground = Ink,

            surface = White,
            onSurface = Ink,
            surfaceVariant = ClayWash,
            onSurfaceVariant = MutedInk,

            outline = OutlineColor,
            error = ErrorRed,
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
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Clay,
            contentColor = White,
            disabledContainerColor = ClayWash,
            disabledContentColor = MutedInk
        ),
        contentPadding = PaddingValues(
            horizontal = 16.dp,
            vertical = 12.dp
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
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = Ink,
            disabledContentColor = MutedInk
        ),
        border = ButtonDefaults.outlinedButtonBorder(enabled)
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
            contentColor = Spiritual,
            disabledContentColor = MutedInk
        )
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
