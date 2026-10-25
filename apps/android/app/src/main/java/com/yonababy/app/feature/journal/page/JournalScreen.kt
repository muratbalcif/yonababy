package com.yonababy.app.feature.journal.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall

import com.yonababy.app.feature.journal.presentation.JournalEvent

import com.yonababy.app.feature.journal.state.JournalUi

import com.yonababy.app.ui.*

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.JournalPhotoCopy
import com.yonababy.app.feature.journal.model.istanbulTodayIso
import com.yonababy.app.feature.journal.model.journalComposerTypes
import com.yonababy.app.feature.journal.model.journalDateLabel
import com.yonababy.app.feature.journal.model.journalFeelingChoices
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.model.journalSuggestions
import com.yonababy.app.feature.journal.model.journalLetterHeading
import com.yonababy.app.feature.journal.model.journalTypeLabel
import com.yonababy.app.feature.journal.model.journalWeekLabel
import java.time.LocalDate

@Composable
fun JournalScreen(
    state: JournalUi,
    guest: Boolean,
    babyName: String?,
    userId: String,
    onBack: () -> Unit,
    onEvent: (JournalEvent) -> Unit,
) {
    BackHandler(enabled = !state.editing) {
        if (state.selected != null) onEvent(JournalEvent.BackToList) else onBack()
    }
    var bookPreview by rememberSaveable(userId) { mutableStateOf(false) }
    val pages = rememberSaveableStateHolder()
    val pageKey = "$userId:" + when {
        state.editing -> "editor:${state.selected?.id ?: "new"}"
        bookPreview -> "book"
        state.selected != null -> "detail:${state.selected.id}"
        else -> "list"
    }
    pages.SaveableStateProvider(pageKey) {
        when {
            state.editing -> key("$userId:${state.selected?.id ?: "new"}") {
                JournalEditor(
                    state.selected,
                    state,
                    babyName,
                    onSave = { title, body, date, mood, type -> onEvent(JournalEvent.Save(title, body, date, mood, type)) },
                    onClose = { onEvent(JournalEvent.CloseEditor) },
                    onEvent = onEvent,
                )
            }
            state.selected != null -> JournalDetail(state, guest, babyName, onEvent, onBack)
            bookPreview -> JournalBookPreview(state, babyName,
                onClose = { bookPreview = false },
                onLoadMore = { onEvent(JournalEvent.Load(false)) },
                onOpen = { onEvent(JournalEvent.Open(it)) },
                onCreate = { bookPreview = false; onEvent(JournalEvent.StartCreate) })
            else -> JournalBoard(state, guest, onEvent, onBack, onBookPreview = { bookPreview = true })
        }
    }
}

@Composable
private fun JournalDetail(state: JournalUi, guest: Boolean, babyName: String?, onEvent: (JournalEvent) -> Unit, onBack: () -> Unit) {
    val entry = state.selected ?: return
    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = { onEvent(JournalEvent.CancelDelete) },
            title = { Text(stringResource(R.string.delete_memory)) },
            text = { Text(stringResource(R.string.sure_want_delete_memory)) },
            confirmButton = { TextButton(onClick = { onEvent(JournalEvent.ConfirmDelete) }) { Text(stringResource(R.string.common_delete)) } },
            dismissButton = { TextButton(onClick = { onEvent(JournalEvent.CancelDelete) }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    Column(Modifier.fillMaxSize().background(JournalPaper)) {
        ScreenToolbar(stringResource(R.string.journal_memory), { onEvent(JournalEvent.BackToList) }, inset = false)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFFFFFCF8),
                border = BorderStroke(1.dp, Color(0xFFF0E0DA)),
                shadowElevation = 3.dp,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("♡  BEBEĞİMİN HİKÂYESİ", style = BodySmall, color = JournalClay)
                    Text(journalDateLabel(entry.entryDate, true), style = BodySmall, color = JournalMuted)
                    journalWeekLabel(entry.pregnancyWeek, entry.pregnancyDay, true)?.let { week ->
                        Surface(shape = RoundedCornerShape(16.dp), color = JournalWash) {
                            Text(week, style = BodySmall, color = JournalClay,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                    Text(
                        if (entry.entryType == "letter") journalLetterHeading(babyName)
                        else journalTypeLabel(entry.entryType),
                        style = CardTitle, color = JournalInk,
                    )
                    if (!entry.title.isNullOrBlank()) {
                        Text(entry.title, style = ScreenTitle, color = JournalInk)
                    }
                    journalMoodLabel(entry.mood)?.let { feeling ->
                        Text(feeling, style = Body, color = JournalClay)
                    }
                    if (state.photos.size > 1) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            state.photos.forEach { bytes ->
                                JournalPhotoThumb(bytes, 180.dp, JournalPhotoCopy.photoLabel)
                            }
                        }
                    } else {
                        state.photos.forEach { bytes ->
                            JournalPhotoThumb(bytes, 280.dp, JournalPhotoCopy.photoLabel, large = true)
                        }
                    }
                    if (entry.body.isNotBlank()) {
                        Text(entry.body, style = BodyLarge, color = JournalInk)
                    }
                    Text("♡  Sevgiyle saklanan bir hatıra", style = BodySmall, color = JournalClay)
                }
            }
            Text("📖  Bu sayfa, bebeğinin hatıra kitabının bir parçası.",
                style = BodySmall, color = JournalMuted)
            Text(stringResource(R.string.record_not_medical_follow_up), style = BodySmall, color = JournalMuted)
            if (guest) {
                Text(stringResource(R.string.memory_belongs_guest_account), style = BodySmall, color = JournalMuted)
            }
            state.error?.let { Text(it, style = BodyLarge, color = ErrorRed) }
            if (state.loading) CircularProgressIndicator(color = JournalClay)
            PrimaryButton(stringResource(R.string.common_edit), enabled = !state.loading,
                onClick = { onEvent(JournalEvent.StartEdit) })
            SecondaryButton(stringResource(R.string.common_delete), enabled = !state.loading,
                onClick = { onEvent(JournalEvent.AskDelete) })
            QuietLink(stringResource(R.string.back_readings), onClick = onBack)
        }
    }
}

@Composable
private fun JournalEditor(
    existing: JournalEntry?,
    state: JournalUi,
    babyName: String?,
    onSave: (String, String, String, String?, String) -> Unit,
    onClose: () -> Unit,
    onEvent: (JournalEvent) -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var body by rememberSaveable { mutableStateOf(existing?.body.orEmpty()) }
    var entryDate by rememberSaveable { mutableStateOf(existing?.entryDate ?: istanbulTodayIso()) }
    var mood by rememberSaveable { mutableStateOf(existing?.mood) }
    var entryType by rememberSaveable { mutableStateOf(existing?.entryType ?: "note") }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    var preparing by rememberSaveable { mutableStateOf(false) }
    var photoSelectionError by rememberSaveable { mutableStateOf<String?>(null) }
    var inspirationExpanded by rememberSaveable { mutableStateOf(false) }
    val dirty = title != existing?.title.orEmpty() || body != existing?.body.orEmpty() || entryDate != (existing?.entryDate ?: istanbulTodayIso()) || mood != existing?.mood || entryType != (existing?.entryType ?: "note")
    val busy = state.loading || state.savingPhoto || preparing
    val canSave = if (entryType == "feeling") !mood.isNullOrBlank() else body.isNotBlank()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val uris = listOfNotNull(uri)
        if (uris.isNotEmpty()) scope.launch {
            preparing = true
            photoSelectionError = null
            try {
                var prepared = 0
                uris.take(state.photoRemaining).forEach { uri ->
                    val bytes = runCatching { withContext(Dispatchers.IO) { journalJpeg(context, uri) } }.getOrNull()
                    if (bytes != null) {
                        onEvent(JournalEvent.StagePhoto(bytes))
                        prepared++
                    }
                }
                if (prepared < uris.size) {
                    photoSelectionError = if (prepared == 0) {
                        "Fotoğraf hazırlanamadı. Lütfen JPEG, PNG veya desteklenen başka bir görsel seçip tekrar dene."
                    } else {
                        "${uris.size - prepared} görsel eklenemedi. Bir anıya en fazla 3 görsel eklenebilir."
                    }
                }
            } finally {
                preparing = false
            }
        }
    }
    LaunchedEffect(state.photoPickerRequest) {
        if (state.photoPickerRequest > 0) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            onEvent(JournalEvent.PickerOpened)
        }
    }
    val hint = if (entryType == "letter") journalLetterHeading(babyName) else stringResource(R.string.journal_body_hint)
    fun leave() {
        if (dirty || state.hasStagedPhoto) confirmLeave = true else onClose()
    }
    BackHandler { leave() }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.changes_were_not_saved)) },
            text = { Text(stringResource(R.string.do_want_leave)) },
            confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.common_leave)) } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.journal_stay)) } },
        )
    }
    Column(Modifier.fillMaxSize().background(JournalPaper).imePadding()) {
        ScreenToolbar(stringResource(if (existing == null) R.string.journal_write_today else R.string.journal_edit_memory), ::leave, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            onClick = {
                val date = runCatching { LocalDate.parse(entryDate) }.getOrElse { LocalDate.parse(istanbulTodayIso()) }
                DatePickerDialog(context, { _, year, month, day ->
                    entryDate = "%04d-%02d-%02d".format(year, month + 1, day)
                }, date.year, date.monthValue - 1, date.dayOfMonth).show()
            },
            shape = RoundedCornerShape(24.dp),
            color = JournalWash,
        ) {
            Text("📅  " + journalDateLabel(entryDate, true) + "  ✎", style = BodySmall,
                color = JournalClay, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
        }
        Text(if (existing == null) "Bugünden bir iz bırak ✨" else "Anını güzelleştir ✨",
            style = ScreenTitle, color = JournalInk)
        Text(stringResource(R.string.journal_write_warm), style = Body, color = JournalMuted)
        JournalTypeCards(journalComposerTypes(existing?.entryType), entryType) { entryType = it }
        Text(stringResource(R.string.how_feeling_today), style = CardTitle, color = JournalInk)
        FeelingRow(journalFeelingChoices(mood), mood) { mood = if (mood == it) null else it }
        if (entryType == "moment") {
            ChoiceRow(journalSuggestions, title, { it }) { title = it }
        }
        OutlinedTextField(
            title,
            { title = it },
            modifier = Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text(stringResource(R.string.journal_title_optional)) },
            singleLine = true,
        )
        OutlinedTextField(
            body,
            { body = it },
            modifier = Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text(stringResource(if (entryType == "feeling") R.string.journal_feeling_note else R.string.journal_body_label)) },
            placeholder = { Text(hint, color = JournalMuted) },
            minLines = 8,
        )
        TextButton(onClick = { inspirationExpanded = !inspirationExpanded }, enabled = !busy) {
            Text(if (inspirationExpanded) "✦  İlham önerilerini gizle" else "✦  Yazmak için ilham al",
                color = JournalClay)
        }
        if (inspirationExpanded) JournalInspirationCard(body = body, busy = busy, onBodyChange = { body = it })
        Text("📖  Bu anı bebeğinin hatıra kitabında yer alacak.", style = BodySmall, color = JournalMuted)
        Text(stringResource(R.string.record_not_medical_follow_up_if), style = BodySmall, color = JournalMuted)
        if (state.stagedPreviews.isNotEmpty()) {
            Text("${state.stagedPreviews.size} görsel seçildi. Görselleri yüklemek için Kaydet düğmesine dokun.", style = BodySmall, color = JournalInk)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.stagedPreviews.forEach { JournalPhotoThumb(it, 64.dp, JournalPhotoCopy.chosen) }
            }
        }
        Surface(
            onClick = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                onEvent(JournalEvent.ChoosePhoto)
            },
            enabled = state.photoRemaining > 0 && !busy,
            shape = RoundedCornerShape(20.dp),
            color = JournalWash,
            border = BorderStroke(1.dp, JournalClay.copy(alpha = 0.45f)),
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("📷", fontSize = 28.sp)
                Text(stringResource(if (state.photoPickerNeedsReward) R.string.journal_photo_watch_add else R.string.choose_photo_ultrasound),
                    style = CardTitle, color = JournalInk)
                Text(state.photoSummary.ifBlank { stringResource(R.string.photos_ultrasound_images_use_same_allowance) },
                    style = BodySmall, color = JournalMuted)
            }
        }
        if (state.hasStagedPhoto && state.selected != null && !busy) {
            SecondaryButton("Seçilen fotoğrafları yüklemeyi tekrar dene", onClick = { onEvent(JournalEvent.AddPhoto) })
        }
        if (state.hasStagedPhoto) {
            val note = when {
                state.rewardRequired -> JournalPhotoCopy.watch
                state.stagedPreviews.size > 1 -> JournalPhotoCopy.laterNeedsAd
                else -> JournalPhotoCopy.withSave
            }
            Text(note, style = BodySmall, color = JournalMuted)
        }
        if (state.selected != null && state.photoNotice != null) {
            Text(stringResource(R.string.journal_text_saved), style = Body, color = JournalInk)
        }
        photoSelectionError?.let { Text(it, style = Body, color = ErrorRed) }
        state.photoNotice?.let { Text(it, style = Body, color = ErrorRed) }
        state.error?.takeIf { it != state.photoNotice }?.let { Text(it, style = Body, color = ErrorRed) }
        if (preparing) {
            Text(stringResource(R.string.journal_photo_preparing), style = BodySmall, color = JournalMuted)
        }
        if (state.loading) {
            Text(stringResource(R.string.journal_saving_text), style = BodySmall, color = JournalMuted)
        }
        if (state.savingPhoto) {
            Text(stringResource(R.string.journal_saving_photo), style = BodySmall, color = JournalMuted)
        }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            PrimaryButton(
                "♥  " + stringResource(R.string.common_save),
                enabled = !busy && canSave,
                onClick = { onSave(title, body, entryDate, mood, entryType) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalTypeCards(values: List<String>, current: String, onSelect: (String) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        values.forEach { type ->
            val chosen = type == current
            Surface(
                onClick = { onSelect(type) },
                shape = RoundedCornerShape(18.dp),
                color = if (chosen) JournalWash else Color.White,
                border = BorderStroke(1.dp, if (chosen) JournalClay else JournalLeaf),
                modifier = Modifier.heightIn(min = 76.dp).semantics {
                    selected = chosen
                    contentDescription = journalTypeLabel(type)
                },
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(when(type) {
                        "letter" -> "💌"
                        "feeling" -> "💕"
                        "moment" -> "📸"
                        else -> "📖"
                    }, fontSize = 22.sp)
                    Text(journalTypeLabel(type), style = BodySmall,
                        color = if (chosen) JournalClay else JournalInk)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceRow(values: List<String>, current: String?, label: (String) -> String, onSelect: (String) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { value ->
            val chosen = value == current
            Surface(
                onClick = { onSelect(value) },
                shape = RoundedCornerShape(20.dp),
                color = if (chosen) JournalWash else Color.White,
                border = BorderStroke(1.dp, if (chosen) JournalClay else JournalLeaf),
                modifier = Modifier.heightIn(min = 48.dp).semantics {
                    selected = chosen
                    contentDescription = label(value)
                },
            ) {
                Text(
                    label(value), style = BodySmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    color = if (chosen) JournalClay else JournalInk,
                )
            }
        }
    }
}

@Composable
private fun FeelingRow(values: List<String>, current: String?, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { value ->
            val chosen = value == current
            val label = journalMoodLabel(value) ?: value
            Surface(
                onClick = { onSelect(value) },
                shape = RoundedCornerShape(20.dp),
                color = if (chosen) JournalWash else Color.White,
                border = BorderStroke(1.dp, if (chosen) JournalClay else JournalLeaf),
                modifier = Modifier.heightIn(min = 48.dp).semantics {
                    selected = chosen
                    contentDescription = label
                },
            ) {
                Text(
                    label, style = BodySmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    color = if (chosen) JournalClay else JournalInk,
                )
            }
        }
    }
}

private val JournalPaper = Page
private val JournalInk = TextPrimary
private val JournalMuted = TextSecondary
private val JournalClay = DeepFuchsia
private val JournalWash = FuchsiaWash
private val JournalLeaf = Sage
