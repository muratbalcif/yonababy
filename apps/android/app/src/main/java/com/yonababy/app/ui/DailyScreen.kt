package com.yonababy.app.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.yonababy.app.daily.DailyItem
import com.yonababy.app.daily.dailyCategoryLabel

private val Forest = Color(0xFF1B4A42)

@Composable
fun DailyHomeCard(item: DailyItem?, date: String?, notice: String?, onOpen: () -> Unit) {
    Surface(onClick = onOpen, shape = RoundedCornerShape(24.dp), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Günün içeriği", color = Forest, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(date ?: "Bugün", color = MutedInk, fontSize = 13.sp)
            if (item == null) {
                Text(notice ?: "Bugün için yayımlanmış bir günlük içerik yok.", color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
            } else {
                Text(dailyCategoryLabel(item.category), color = MutedInk, fontSize = 13.sp)
                Text(item.title, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                if (item.summary.isNotBlank()) {
                    Text(item.summary, color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
        }
    }
}

@Composable
fun DailyScreen(item: DailyItem?, notice: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuietLink("Geri", onClick = onBack)
        Text("Günün içeriği", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        if (item == null) {
            Text(notice ?: "Bugün için yayımlanmış bir günlük içerik yok.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        } else {
            Text(item.date, color = MutedInk, fontSize = 14.sp)
            Text(dailyCategoryLabel(item.category), color = Forest, fontSize = 14.sp)
            Text(item.title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            if (item.summary.isNotBlank()) {
                Text(item.summary, color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
            }
            Text(item.body, color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
            item.sources.forEach { source ->
                Text(listOfNotNull(source.title, source.organization).joinToString(" · "), color = MutedInk, fontSize = 14.sp)
            }
            Text("Bu metin teşhis, tedavi veya dinî hüküm değildir.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
            SecondaryButton("Paylaş") {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.summary}")
                context.startActivity(Intent.createChooser(send, "Paylaş"))
            }
        }
    }
}
