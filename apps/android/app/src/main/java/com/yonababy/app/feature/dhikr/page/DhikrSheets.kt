package com.yonababy.app.feature.dhikr.page

import com.yonababy.core.watchface.dhikrDisplayName

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.Display
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall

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
    val copyDhikrActions = stringResource(R.string.dhikr_actions)
    val copyUseDhikr1 = stringResource(R.string.use_dhikr)
    val copyCommonEdit2 = stringResource(R.string.common_edit)
    val copyCommonDelete3 = stringResource(R.string.common_delete)
    val copyAddMyOwnDhikr4 = stringResource(R.string.add_my_own_dhikr)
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
        Text(stringResource(R.string.choose_dhikr), style = ScreenTitle, color = TextPrimary)
        if (notice.isNotBlank()) {
            Text(notice, style = Body, color = DeepFuchsia)
        }
        Text(stringResource(R.string.suggestions), style = CardTitle, color = TextSecondary)
        dhikrNames.forEach { name ->
            val chosen = sessionDhikrId == null && name == sessionName
            DhikrChoice(dhikrDisplayName(name), null, chosen) { onSelectSuggested(name) }
        }
        Text(stringResource(R.string.my_dhikr), style = CardTitle, color = TextSecondary)
        if (customs.isEmpty()) {
            Text(stringResource(R.string.have_not_added_own_dhikr_yet), style = BodyLarge, color = TextPrimary)
            Text(stringResource(R.string.can_add_dhikr_repeat_often), style = BodySmall, color = TextSecondary)
        }
        customs.forEach { item ->
            val chosen = item.id == sessionDhikrId || item.id == highlightedId
            DhikrChoice(item.name, item.defaultTarget, chosen, menu = {
                IconButton(onClick = { menuId = if (menuId == item.id) "" else item.id }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = copyDhikrActions, tint = TextSecondary)
                }
                DropdownMenu(expanded = menuId == item.id, onDismissRequest = { menuId = "" }) {
                    DropdownMenuItem(text = { Text(copyUseDhikr1) }, onClick = {
                        menuId = ""
                        onUseCustom(item.id)
                    })
                    DropdownMenuItem(text = { Text(copyCommonEdit2) }, onClick = {
                        menuId = ""
                        editingId = item.id
                    })
                    DropdownMenuItem(text = { Text(copyCommonDelete3) }, onClick = {
                        menuId = ""
                        deleteId = item.id
                    })
                }
            }) { onUseCustom(item.id) }
        }
        TextButton(
            onClick = { creating = true },
            modifier = Modifier.semantics { contentDescription = copyAddMyOwnDhikr4 },
        ) { Text(stringResource(R.string.add_my_own_dhikr_plus)) }
    }
    if (deleteId.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { deleteId = "" },
            title = { Text(stringResource(R.string.do_want_delete_dhikr)) },
            text = { Text(stringResource(R.string.removes_dhikr_list_past_dhikr_records)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(deleteId)
                    deleteId = ""
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleteId = "" }) { Text(stringResource(R.string.common_cancel)) } },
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
                contentDescription = if (target == null) name else localized("loc_dhikrsheets_hedef", name, target)
            },
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (chosen) localized("loc_dhikrsheets__2", name) else name, style = BodyLarge, color = TextPrimary)
                if (target != null) {
                    Text(stringResource(R.string.loc_dhikrsheets_hedef_2, target), style = BodySmall, color = TextSecondary)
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
        Text(stringResource(R.string.common_today), style = BodySmall, color = TextSecondary)
        Text(stringResource(R.string.loc_hometoday__2, today), style = Display, color = TextPrimary)
        Text(stringResource(R.string.last_days), style = SectionTitle, color = TextPrimary)
        bars.forEach { bar ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(bar.label, style = BodySmall, color = TextSecondary, modifier = Modifier.weight(0.22f))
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
                Text(stringResource(R.string.loc_hometoday__2, bar.total), style = BodySmall, color = TextPrimary)
            }
        }
        if (history.isNotEmpty()) {
            val format = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("tr"))
            Text(stringResource(R.string.history), style = SectionTitle, color = TextPrimary)
            history.takeLast(8).asReversed().forEach { record ->
                val day = Instant.ofEpochMilli(record.completedAt ?: record.startedAt)
                    .atZone(ZoneId.of("Europe/Istanbul"))
                    .toLocalDate()
                    .format(format)
                Text(stringResource(R.string.loc_dhikrsheets_, dhikrDisplayName(record.dhikrName), record.count, record.target, day), style = BodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
fun DhikrResetDialog(onDismiss: () -> Unit, onReset: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.do_want_reset_counter)) },
        text = { Text(stringResource(R.string.todays_total_not_deleted)) },
        confirmButton = { TextButton(onClick = onReset) { Text(stringResource(R.string.reset)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}
