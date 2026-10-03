package com.yonababy.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.week.futureNote
import com.yonababy.app.week.noteCopy
import com.yonababy.app.week.sizeCard

@Composable
fun WeekScreen(state: UiState, onBack: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit, onRetry: () -> Unit) {
    val route = state.route as? Route.Week ?: return
    val page = state.week
    val payload = page?.payload
    val card = payload?.let { sizeCard(it) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuietLink("Geri", onClick = onBack)
        Text("${route.week}. hafta", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text(payload?.content?.title ?: "Gelişim notu", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        if (page?.loading == true) {
            Text("Boyut bilgisi yükleniyor.", color = MutedInk, fontSize = 16.sp)
            Text("Gelişim notu yükleniyor.", color = MutedInk, fontSize = 16.sp)
        }
        if (card != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ClayWash,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = card.accessibilityLabel },
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bebeğin boyutu", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(card.comparisonLine, color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                    Text(card.fallbackLine, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
                    Text(card.lengthLine, color = Ink, fontSize = 16.sp)
                    Text(card.measurementLine, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
                    card.weightLine?.let { Text(it, color = Ink, fontSize = 16.sp) }
                    Text(card.disclaimer, color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
                    Text(card.sourceLine, color = MutedInk, fontSize = 14.sp)
                }
            }
        }
        if (page?.loading != true) {
            futureNote(payload?.timing)?.let { Text(it, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp) }
            Text(
                noteCopy(payload?.content, page?.failure),
                color = MutedInk,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            )
        }
        if (page?.failure != null) {
            PrimaryButton("Tekrar dene", onClick = onRetry)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                SecondaryButton("Önceki hafta", enabled = route.week > 0) { onPrevious() }
            }
            Column(Modifier.weight(1f)) {
                SecondaryButton("Sonraki hafta", enabled = route.week < 41) { onNext() }
            }
        }
    }
}
