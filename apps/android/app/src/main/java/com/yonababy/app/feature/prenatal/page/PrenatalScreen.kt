package com.yonababy.app.feature.prenatal.page

import com.yonababy.core.watchface.localization.localized

import android.net.Uri
import android.app.DatePickerDialog
import java.time.LocalDate
import java.time.ZoneId
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yonababy.app.R
import com.yonababy.app.feature.prenatal.model.PrenatalBoard
import com.yonababy.app.feature.prenatal.model.PrenatalItem
import com.yonababy.app.feature.prenatal.model.PrenatalWrite
import com.yonababy.app.feature.prenatal.model.prenatalKindLabel
import com.yonababy.app.feature.prenatal.model.prenatalPurpose
import com.yonababy.app.feature.prenatal.model.prenatalScreeningNote
import com.yonababy.app.feature.prenatal.model.prenatalStatusLabel
import com.yonababy.app.feature.prenatal.model.prenatalTitle
import com.yonababy.app.feature.prenatal.presentation.PrenatalActions
import com.yonababy.app.feature.prenatal.state.PrenatalUi
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.TextPrimary
import com.yonababy.core.designsystem.color.TextSecondary
import com.yonababy.core.designsystem.color.White
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.ScreenTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SoftPink = Color(0xFFFAF1F6)
private val CardShape = RoundedCornerShape(22.dp)

@Composable
fun PrenatalScreen(state: PrenatalUi, actions: PrenatalActions, onBack: () -> Unit, onOpenGuide: (String) -> Unit = {}) {
    val english = LocalConfiguration.current.locales[0].language == "en"
    val board = state.board
    var selected by remember { mutableStateOf<PrenatalItem?>(null) }
    var adding by remember { mutableStateOf(false) }
    var customTitle by remember { mutableStateOf("") }
    var awaitingCustom by remember { mutableStateOf(false) }
    var customBefore by remember { mutableStateOf<PrenatalBoard?>(null) }
    LaunchedEffect(state.board, state.error, awaitingCustom) {
        if (awaitingCustom && state.board != null && state.board !== customBefore) { adding = false; awaitingCustom = false }
        if (awaitingCustom && state.error != null) awaitingCustom = false
    }
    val upcomingTitle = stringResource(R.string.prenatal_upcoming)
    val scheduledTitle = stringResource(R.string.prenatal_scheduled)
    val recommendedTitle = stringResource(R.string.prenatal_recommended)
    val pendingTitle = stringResource(R.string.prenatal_pending)
    val calendarTitle = stringResource(R.string.prenatal_calendar)
    val completedTitle = stringResource(R.string.prenatal_completed)
    BackHandler(enabled = selected != null || adding) {
        when {
            adding -> adding = false
            selected != null -> selected = null
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().background(White).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.common_back), style = Body, color = TextPrimary)
            }
            Text(stringResource(R.string.prenatal_title), style = ScreenTitle, color = TextPrimary)
        }
        item {
            Surface(shape = CardShape, color = SoftPink, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val week = board?.week
                    val day = board?.day
                    Text(
                        if (week == null) stringResource(R.string.prenatal_week_unknown) else stringResource(R.string.prenatal_week_line, week, day ?: 0),
                        style = CardTitle,
                        color = Fuchsia,
                    )
                    Text(if (english) board?.disclaimerEn.orEmpty() else board?.disclaimerTr.orEmpty(), style = BodySmall, color = TextSecondary)
                }
            }
        }
        if (state.loading && board == null) item { CircularProgressIndicator(color = Fuchsia) }
        state.error?.let { message ->
            item {
                Column {
                    Text(message, style = Body, color = Fuchsia)
                    if (board == null && !state.loading) {
                        TextButton(onClick = actions::load) {
                            Text(stringResource(R.string.common_retry), color = Fuchsia)
                        }
                    }
                }
            }
        }
        section(upcomingTitle, board?.upcoming.orEmpty(), english) { selected = it }
        section(scheduledTitle, board?.scheduled.orEmpty(), english) { selected = it }
        section(recommendedTitle, board?.doctorRecommended.orEmpty(), english) { selected = it }
        section(pendingTitle, board?.resultPending.orEmpty(), english) { selected = it }
        section(calendarTitle, board?.calendar.orEmpty(), english) { selected = it }
        section(completedTitle, board?.completed.orEmpty(), english) { selected = it }
        item {
            TextButton(onClick = { customTitle = ""; adding = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.prenatal_add), color = Fuchsia)
            }
        }
    }
    selected?.let { item ->
        PrenatalDetail(item, english, actions, onOpenGuide, state, onClose = { selected = null })
    }
    if (adding) {
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.prenatal_add)) },
            text = { OutlinedTextField(customTitle, { customTitle = it.take(120) }, label = { Text(stringResource(R.string.prenatal_name)) }) },
            confirmButton = {
                TextButton(enabled = customTitle.isNotBlank() && !awaitingCustom && state.savingKey == null, onClick = { customBefore = state.board; awaitingCustom = true; actions.addCustom(customTitle) }) { Text(stringResource(R.string.prenatal_save)) }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text(stringResource(R.string.common_back)) } },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: String,
    rows: List<PrenatalItem>,
    english: Boolean,
    onOpen: (PrenatalItem) -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = "head-$title") { Text(title, style = CardTitle, color = TextPrimary) }
    items(rows, key = { "$title-${it.id ?: it.definitionId ?: it.titleTr}" }) { row ->
        Surface(shape = CardShape, color = SoftPink, modifier = Modifier.fillMaxWidth().clickable { onOpen(row) }) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(prenatalTitle(row, english), style = CardTitle, color = TextPrimary)
                Text(prenatalStatusLabel(row.status, english), style = BodySmall, color = Fuchsia)
                row.windowStart?.let { start ->
                    Text(stringResource(R.string.prenatal_window, start, row.windowEnd ?: start), style = BodySmall, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun PrenatalDetail(item: PrenatalItem, english: Boolean, actions: PrenatalActions, onOpenGuide: (String) -> Unit, state: PrenatalUi, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember(item.id, item.status) { mutableStateOf(item.status) }
    var statusExpanded by remember { mutableStateOf(false) }
    var awaitingSave by remember(item.id, item.definitionId) { mutableStateOf(false) }
    var beforeSave by remember(item.id, item.definitionId) { mutableStateOf<PrenatalBoard?>(null) }
    LaunchedEffect(state.board, state.error, awaitingSave) {
        if (awaitingSave && state.board != null && state.board !== beforeSave) onClose()
        if (awaitingSave && state.error != null) awaitingSave = false
    }
    var appointment by remember(item.id, item.appointmentAt) { mutableStateOf(item.appointmentAt.orEmpty()) }
    var reminder by remember(item.id, item.reminderAt) { mutableStateOf(item.reminderAt.orEmpty()) }
    var doctor by remember(item.id, item.doctorName) { mutableStateOf(item.doctorName.orEmpty()) }
    var hospital by remember(item.id, item.hospitalName) { mutableStateOf(item.hospitalName.orEmpty()) }
    var notes by remember(item.id, item.notes) { mutableStateOf(item.notes.orEmpty()) }
    var remind by remember(item.id, item.reminderEnabled) { mutableStateOf(item.reminderEnabled) }
    var fileError by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = item.id
        if (uri == null || id == null) return@rememberLauncherForActivityResult
        scope.launch {
            val file = readDocument(context, uri)
            if (file == null) { fileError = localized("loc_prenatalscreen_pdf_jpeg_veya_png_biciminde_en_fazla_8_mb_dosya_secin"); return@launch }
            fileError = null
            actions.attach(item, file.bytes, file.mime, file.name)
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(prenatalTitle(item, english)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(prenatalPurpose(item, english), style = BodySmall, color = TextSecondary)
                Text(prenatalKindLabel(item.testKind, english), style = Body, color = Fuchsia)
                Text(prenatalScreeningNote(item, english), style = BodySmall, color = TextSecondary)
                item.sourceName?.let { Text(stringResource(R.string.prenatal_source, it, item.guidelineVersion.orEmpty()), style = BodySmall) }
                item.guideSlug?.let { slug ->
                    TextButton(onClick = { onOpenGuide(slug) }) { Text(stringResource(R.string.guide_related), color = Fuchsia) }
                }
                Text(stringResource(R.string.prenatal_status), style = BodySmall)
                TextButton(onClick = { statusExpanded = true }) { Text(prenatalStatusLabel(status, english), color = Fuchsia) }
                DropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
                    listOf("NOT_PLANNED", "DOCTOR_RECOMMENDED", "SCHEDULED", "COMPLETED", "RESULT_PENDING", "NOT_APPLICABLE", "DECLINED").forEach { option ->
                        DropdownMenuItem(text = { Text(prenatalStatusLabel(option, english)) }, onClick = {
                            status = option
                            statusExpanded = false
                        })
                    }
                }
                TextButton(onClick = { pickPrenatalDate(context, appointment) { appointment = it } }) {
                    Text(stringResource(R.string.prenatal_appointment) + localized("loc_prenatalscreen_") + appointment.take(10).ifBlank { localized("choose_date") }, color = Fuchsia)
                }
                if (appointment.isNotBlank()) TextButton(onClick = { appointment = ""; remind = false }) { Text(stringResource(R.string.loc_prenatalscreen_randevuyu_temizle)) }
                OutlinedTextField(doctor, { doctor = it.take(120) }, label = { Text(stringResource(R.string.prenatal_doctor)) })
                OutlinedTextField(hospital, { hospital = it.take(120) }, label = { Text(stringResource(R.string.prenatal_hospital)) })
                OutlinedTextField(notes, { notes = it.take(500) }, label = { Text(stringResource(R.string.prenatal_note)) })
                TextButton(onClick = { remind = !remind }) {
                    Text(if (remind) stringResource(R.string.prenatal_reminder_on) else stringResource(R.string.prenatal_reminder_off))
                }
                if (remind) {
                    TextButton(onClick = { pickPrenatalDate(context, reminder) { reminder = it } }) {
                        Text(stringResource(R.string.prenatal_reminder_at) + localized("loc_prenatalscreen_") + reminder.take(10).ifBlank { localized("choose_date") }, color = Fuchsia)
                    }
                }
                fileError?.let { Text(it, style = BodySmall, color = Fuchsia) }
                state.error?.let { Text(it, style = BodySmall, color = Fuchsia) }
                Text(stringResource(R.string.prenatal_files, item.attachmentCount), style = BodySmall)
                if (item.id != null) {
                    TextButton(onClick = { picker.launch(arrayOf("application/pdf", "image/jpeg", "image/png")) }) {
                        Text(stringResource(R.string.prenatal_upload), color = Fuchsia)
                    }
                }
                if (item.custom && item.id != null) {
                    TextButton(onClick = { actions.remove(item); onClose() }) { Text(stringResource(R.string.prenatal_remove)) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = state.savingKey == null && !awaitingSave && (!remind || (appointment.isNotBlank() && reminder.isNotBlank())), onClick = {
                beforeSave = state.board
                awaitingSave = true
                actions.save(item, PrenatalWrite(
                    status = status,
                    appointmentAt = appointment.ifBlank { null },
                    doctorName = doctor.ifBlank { null },
                    hospitalName = hospital.ifBlank { null },
                    notes = notes.ifBlank { null },
                    reminderEnabled = remind && appointment.isNotBlank(),
                    reminderAt = if (remind) reminder.ifBlank { null } else null,
                    completedAt = item.completedAt,
                ))
            }) { Text(stringResource(R.string.prenatal_save)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.common_back)) } },
    )
}

private data class PickedFile(val bytes: ByteArray, val mime: String, val name: String)

private suspend fun readDocument(context: android.content.Context, uri: Uri): PickedFile? = withContext(Dispatchers.IO) {
    val mime = context.contentResolver.getType(uri) ?: return@withContext null
    val name = uri.lastPathSegment ?: "belge"
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
    if (mime !in setOf("application/pdf", "image/jpeg", "image/png") || bytes.size > 8_388_608) return@withContext null
    PickedFile(bytes, mime, name)
}

private fun pickPrenatalDate(context: android.content.Context, current: String, onDate: (String) -> Unit) {
    val today = LocalDate.now(ZoneId.of("Europe/Istanbul"))
    val initial = runCatching { LocalDate.parse(current.take(10)) }.getOrDefault(today)
    DatePickerDialog(context, { _, year, month, day ->
        val date = LocalDate.of(year, month + 1, day)
        onDate(date.atStartOfDay(ZoneId.of("Europe/Istanbul")).toInstant().toString())
    }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
}
