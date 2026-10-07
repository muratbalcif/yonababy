package com.yonababy.app.feature.dhikr.page

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.dhikr.model.CustomDhikr
import com.yonababy.app.feature.dhikr.model.DhikrBar
import com.yonababy.app.feature.dhikr.model.DhikrRecord
import com.yonababy.app.feature.dhikr.model.dhikrNames
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary
import com.yonababy.app.ui.White
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DhikrPicker(
    customs: List<CustomDhikr>,
    sessionName: String,
    sessionDhikrId: String?,
    highlightedId: String?,
    notice: String,
    onSelectSuggested: (String) -> Unit,
    onUseCustom: (String) -> Unit,
    onSave: (String, Int, String?) -> String?,
    onDelete: (String) -> Unit,
) {
    var editingId by rememberSaveable { mutableStateOf("") }
    var creating by rememberSaveable { mutableStateOf(false) }
    var menuId by rememberSaveable { mutableStateOf("") }
    var deleteId by rememberSaveable { mutableStateOf("") }
    val editing = customs.firstOrNull { it.id == editingId }
    if (creating || editing != null) {
        DhikrCustomForm(
            editing = editing,
            onCancel = {
                creating = false
                editingId = ""
            },
            onSave = { name, target ->
                val error = onSave(name, target, editing?.id)
                if (error == null) {
                    creating = false
                    editingId = ""
                }
                error
            },
        )
        return
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Zikri seç", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        if (notice.isNotBlank()) {
            Text(notice, color = DeepFuchsia, fontSize = 15.sp)
        }
        Text("Önerilenler", color = TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        dhikrNames.forEach { name ->
            val chosen = sessionDhikrId == null && name == sessionName
            DhikrChoice(name, null, chosen) { onSelectSuggested(name) }
        }
        Text("Benim Zikirlerim", color = TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (customs.isEmpty()) {
            Text("Henüz kendi zikrini eklemedin.", color = TextPrimary, fontSize = 16.sp)
            Text("Sık kullandığın zikirleri buraya ekleyebilirsin.", color = TextSecondary, fontSize = 14.sp)
        }
        customs.forEach { item ->
            val chosen = item.id == sessionDhikrId || item.id == highlightedId
            DhikrChoice(item.name, item.defaultTarget, chosen, menu = {
                IconButton(onClick = { menuId = if (menuId == item.id) "" else item.id }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Zikir işlemleri", tint = TextSecondary)
                }
                DropdownMenu(expanded = menuId == item.id, onDismissRequest = { menuId = "" }) {
                    DropdownMenuItem(text = { Text("Zikri kullan") }, onClick = {
                        menuId = ""
                        onUseCustom(item.id)
                    })
                    DropdownMenuItem(text = { Text("Düzenle") }, onClick = {
                        menuId = ""
                        editingId = item.id
                    })
                    DropdownMenuItem(text = { Text("Sil") }, onClick = {
                        menuId = ""
                        deleteId = item.id
                    })
                }
            }) { onUseCustom(item.id) }
        }
        TextButton(
            onClick = { creating = true },
            modifier = Modifier.semantics { contentDescription = "Kendi zikrimi ekle" },
        ) { Text("＋ Kendi zikrimi ekle") }
    }
    if (deleteId.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { deleteId = "" },
            title = { Text("Bu zikri silmek istiyor musun?") },
            text = { Text("Bu işlem zikir listesinden kaldırır. Geçmiş zikir kayıtların silinmez.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(deleteId)
                    deleteId = ""
                }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { deleteId = "" }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun DhikrChoice(
    name: String,
    target: Int?,
    chosen: Boolean,
    menu: @Composable () -> Unit = {},
    onClick: () -> Unit,
) {
    Surface(
        color = if (chosen) FuchsiaWash else White,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = if (target == null) name else "$name, $target hedef"
            },
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (chosen) "✓ $name" else name, color = TextPrimary, fontSize = 16.sp)
                if (target != null) {
                    Text("$target hedef", color = TextSecondary, fontSize = 13.sp)
                }
            }
            menu()
        }
    }
}

@Composable
fun DhikrStats(today: Int, bars: List<DhikrBar>, history: List<DhikrRecord> = emptyList()) {
    val peak = bars.maxOf { it.total }.coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Bugün", color = TextSecondary, fontSize = 14.sp)
        Text("$today", color = TextPrimary, fontSize = 36.sp, fontWeight = FontWeight.SemiBold)
        Text("Son 7 gün", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        bars.forEach { bar ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(bar.label, color = TextSecondary, fontSize = 14.sp, modifier = Modifier.weight(0.22f))
                Box(
                    Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(FuchsiaWash),
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(bar.total / peak.toFloat())
                            .background(DeepFuchsia),
                    )
                }
                Text("${bar.total}", color = TextPrimary, fontSize = 14.sp)
            }
        }
        if (history.isNotEmpty()) {
            val format = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("tr"))
            Text("Geçmiş", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            history.takeLast(8).asReversed().forEach { record ->
                val day = Instant.ofEpochMilli(record.completedAt ?: record.startedAt)
                    .atZone(ZoneId.of("Europe/Istanbul"))
                    .toLocalDate()
                    .format(format)
                Text("${record.dhikrName}  ${record.count} / ${record.target}  $day", color = TextSecondary, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun DhikrResetDialog(onDismiss: () -> Unit, onReset: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sayacı sıfırlamak istiyor musun?") },
        text = { Text("Bugünkü toplam silinmez.") },
        confirmButton = { TextButton(onClick = onReset) { Text("Sıfırla") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}
