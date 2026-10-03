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

val Cream = Color(0xFFFAF5F1)
val Ink = Color(0xFF302B2A)
val MutedInk = Color(0xFF71635F)
val Clay = Color(0xFFC78370)
val ClayPressed = Color(0xFFCE9281)
val ClayWash = Color(0xFFF3E6E1)
val Leaf = Color(0xFFA9B59A)
val Spiritual = Color(0xFF6E4C6A)
val ErrorRed = Color(0xFF8C2F2F)
private val White = Color(0xFFFFFFFF)

@Composable
fun YonababyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Clay,
            onPrimary = Ink,
            background = Cream,
            surface = White,
            onBackground = Ink,
            onSurface = Ink,
            error = ErrorRed,
        ),
        content = content,
    )
}

@Composable
fun PrimaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Ink, disabledContainerColor = ClayPressed),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SecondaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
    ) {
        Text(label, fontSize = 16.sp, color = Ink)
    }
}

@Composable
fun QuietLink(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) {
        Text(label, color = Ink, fontSize = 16.sp)
    }
}
