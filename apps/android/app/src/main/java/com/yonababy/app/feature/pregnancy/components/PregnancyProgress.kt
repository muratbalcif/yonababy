package com.yonababy.app.feature.pregnancy.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.core.designsystem.color.Ink
import com.yonababy.core.designsystem.color.MutedInk

@Composable
fun PregnancyProgress(
    loading: Boolean,
    failure: String?,
    future: String?,
    status: String?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (loading) {
            Text("Boyut bilgisi yükleniyor.", color = MutedInk, fontSize = 16.sp)
            Text("Gelişim notu yükleniyor.", color = MutedInk, fontSize = 16.sp)
            return
        }
        if (failure != null) {
            Text(failure, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            status?.let { Text(it, color = Ink, fontSize = 16.sp, lineHeight = 24.sp) }
            return
        }
        future?.let { Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp) }
        status?.let { Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp) }
    }
}
