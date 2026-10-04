package com.yonababy.app.feature.daily.page

import com.yonababy.app.ui.*

import android.content.Intent
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyCategoryLabel

@Composable
fun DailyHomeCard(item: DailyItem?, date: String?, notice: String?, onOpen: () -> Unit) {
    Surface(onClick = onOpen, shape = RoundedCornerShape(24.dp), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Günün içeriği", color = DeepSage, fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
fun DailyScreen(item: DailyItem?, notice: String?) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (item == null) {
            Text(notice ?: "Bugün için yayımlanmış bir günlük içerik yok.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        } else {
            Text(item.date, color = MutedInk, fontSize = 14.sp)
            Text(dailyCategoryLabel(item.category), color = DeepSage, fontSize = 14.sp)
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

@Composable
fun ReadingsScreen(items: List<DailyItem>, notice: String?, onOpen: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (items.isEmpty()) {
            Text(notice ?: "Yayımlanmış bir yazı yok.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        } else {
            items.forEach { item ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(item.id) }
                        .semantics { role = Role.Button }
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(dailyCategoryLabel(item.category), color = DeepSage, fontSize = 13.sp)
                    Text(item.title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    val preview = item.summary.ifBlank { item.body }
                    if (preview.isNotBlank()) {
                        Text(preview, color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp)
                    }
                }
            }
        }
    }
}
