package com.yonababy.app.feature.pregnancy.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.yonababy.core.designsystem.color.Ink

@Composable
fun WeekHeader(title: String) {
    Text(title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
}
