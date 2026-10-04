package com.yonababy.app.feature.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.ui.MenuRow
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.UiState

@Composable
fun ContentHubScreen(state: UiState, onSpirit: () -> Unit, onDaily: () -> Unit, onJournal: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Manevi yolculuk, günün içeriği ve anı defteri.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
        MenuRow(if (state.preferences.spirit) "Manevi yolculuk" else "Manevi yolculuk kapalı", onClick = onSpirit)
        MenuRow("Günün içeriği", onClick = onDaily)
        state.dailyNotice?.let { Text(it, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp) }
        MenuRow("Anı defteri", onClick = onJournal)
    }
}
