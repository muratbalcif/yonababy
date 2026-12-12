package com.yonababy.app.feature.journal.page

import com.yonababy.core.designsystem.theme.HomeSectionTitle
import com.yonababy.core.designsystem.theme.HomeLabel
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.color.HomeSurfacePink
import com.yonababy.core.designsystem.color.HomePrimary
import com.yonababy.core.designsystem.color.HomeBorder
import com.yonababy.app.feature.journal.model.journalMetaLine
import com.yonababy.app.feature.auth.page.OnboardingBrush
import com.yonababy.app.feature.auth.page.OnboardingBack
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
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
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Button
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.SolidColor
import com.yonababy.app.feature.journal.model.JournalTextHistory
import com.yonababy.app.feature.journal.model.journalDraftCanSave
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
import com.yonababy.app.feature.journal.model.journalLetterHeading
import com.yonababy.app.feature.journal.model.journalTypeLabel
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
    val bookPreview = state.bookPreview
    BackHandler(enabled = !state.editing) {
        when {
            state.selected != null -> onEvent(JournalEvent.BackToList)
            bookPreview -> onEvent(JournalEvent.CloseBookPreview)
            else -> onBack()
        }
    }
    val pages = rememberSaveableStateHolder()
    val pageKey = "$userId:" + when {
        state.editing -> "editor:${state.selected?.id ?: "new"}"
        bookPreview -> "book"
        state.selected != null -> "detail:${state.selected.id}"
        else -> "list"
    }
    (state.error ?: state.photoNotice)?.takeIf { it.isNotBlank() }?.let { message ->
        AlertDialog(
            onDismissRequest = { onEvent(JournalEvent.DismissError) },
            title = { Text(stringResource(R.string.journal_screen_title)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { onEvent(JournalEvent.DismissError) }) {
                    Text(
                        stringResource(R.string.common_acknowledge)
                    )
                }
            },
        )
    }
    pages.SaveableStateProvider(pageKey) {
        when {
            state.editing -> key("$userId:${state.selected?.id ?: "new"}:${state.editorRevision}") {
                JournalEditor(
                    state.selected,
                    state,
                    babyName,
                    onSave = { title, body, date, mood, type ->
                        onEvent(
                            JournalEvent.Save(
                                title,
                                body,
                                date,
                                mood,
                                type
                            )
                        )
                    },
                    onClose = { onEvent(JournalEvent.CloseEditor) },
                    onEvent = onEvent,
                )
            }

            state.selected != null -> JournalDetail(state, guest, onEvent)
            bookPreview -> JournalBookPreview(
                state, babyName,
                onClose = { onEvent(JournalEvent.CloseBookPreview) },
                onLoadMore = { onEvent(JournalEvent.Load(false)) },
                onOpen = { onEvent(JournalEvent.Open(it)) },
                onCreate = { onEvent(JournalEvent.StartCreate) })

            else -> JournalBoard(
                state,
                guest,
                onEvent,
                onBack,
                onBookPreview = { onEvent(JournalEvent.OpenBookPreview) })
        }
    }
}

@Composable
private fun JournalDetail(state: JournalUi, guest: Boolean, onEvent: (JournalEvent) -> Unit) {
    val entry = state.selected ?: return
    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = { onEvent(JournalEvent.CancelDelete) },
            title = { Text(stringResource(R.string.delete_memory)) },
            text = { Text(stringResource(R.string.sure_want_delete_memory)) },
            confirmButton = {
                TextButton(onClick = { onEvent(JournalEvent.ConfirmDelete) }) {
                    Text(
                        stringResource(R.string.common_delete)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(JournalEvent.CancelDelete) }) {
                    Text(
                        stringResource(R.string.common_cancel)
                    )
                }
            },
        )
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(OnboardingBrush)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OnboardingBack(true) { onEvent(JournalEvent.BackToList) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(journalMetaLine(entry), style = HomeLabel, color = HomePrimary)
            Text(entry.displayTitle, style = HeroTitle, color = JournalInk, modifier = Modifier.semantics { heading() })
            JournalTag(journalMoodLabel(entry.mood) ?: journalTypeLabel(entry.entryType))
        }
        state.photos.forEach { JournalPhotoThumb(it, 420.dp, JournalPhotoCopy.photoLabel, large = true) }
        if (entry.body.isNotBlank()) {
            JournalCard { Text(entry.body, style = BodyLarge.copy(lineHeight = 28.sp), color = JournalInk) }
        }
        if (state.loading) {
            CircularProgressIndicator(color = JournalClay)
        }
        PrimaryButton(stringResource(R.string.common_edit), enabled = !state.loading, onClick = { onEvent(JournalEvent.StartEdit) })
        TextButton(
            onClick = { onEvent(JournalEvent.AskDelete) }, enabled = !state.loading,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.common_delete), style = ButtonLabel, color = ErrorRed) }
        if (guest) {
            Text(stringResource(R.string.memory_belongs_guest_account), style = BodySmall, color = JournalMuted)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    photoSelectionError?.let { error ->
        AlertDialog(
            onDismissRequest = { photoSelectionError = null },
            title = { Text(stringResource(R.string.journal_photo_error_title)) },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { photoSelectionError = null }) {
                    Text(
                        stringResource(R.string.common_acknowledge)
                    )
                }
            },
        )
    }
    var inspirationExpanded by rememberSaveable { mutableStateOf(false) }
    var typeExpanded by remember { mutableStateOf(false) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var history by remember {
        mutableStateOf(
            JournalTextHistory(
                "${existing?.id}:${state.editorRevision}",
                title,
                body
            )
        )
    }

    fun editText(newTitle: String, newBody: String) {
        history = history.edit(newTitle, newBody)
        title = newTitle
        body = newBody
    }

    fun restoreText(next: JournalTextHistory) {
        history = next
        title = next.title
        body = next.body
    }

    val dirty =
        title != existing?.title.orEmpty() || body != existing?.body.orEmpty() || entryDate != (existing?.entryDate
            ?: istanbulTodayIso()) || mood != existing?.mood || entryType != (existing?.entryType
            ?: "note")
    val busy = state.loading || state.savingPhoto || preparing
    val canSave = title.trim().length <= 120 && journalDraftCanSave(
        entryType,
        body,
        mood,
        entryDate,
        istanbulTodayIso()
    )
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            val uris = listOfNotNull(uri)
            if (uris.isNotEmpty()) scope.launch {
                preparing = true
                photoSelectionError = null
                try {
                    var prepared = 0
                    uris.take(state.photoRemaining).forEach { uri ->
                        val bytes = runCatching {
                            withContext(Dispatchers.IO) {
                                journalJpeg(
                                    context,
                                    uri
                                )
                            }
                        }.getOrNull()
                        if (bytes != null) {
                            onEvent(JournalEvent.StagePhoto(bytes))
                            prepared++
                        }
                    }
                    if (prepared < uris.size) {
                        photoSelectionError = if (prepared == 0) {
                            localized("loc_journalscreen_fotograf_hazirlanamadi_lutfen_jpeg_png_veya_desteklenen_baska_bir")
                        } else {
                            localized(
                                "loc_journalscreen_gorsel_eklenemedi_bir_aniya_en_fazla_3_gorsel_eklenebilir",
                                uris.size - prepared
                            )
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
    val titleLabel = stringResource(R.string.journal_title_optional)
    val bodyLabel =
        stringResource(if (entryType == "feeling") R.string.journal_feeling_note else R.string.journal_body_label)
    val hint =
        if (entryType == "letter") journalLetterHeading(babyName) else stringResource(R.string.journal_body_hint)

    fun leave() {
        if (dirty || state.hasStagedPhoto) confirmLeave = true else onClose()
    }
    BackHandler { if (preview) preview = false else leave() }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.changes_were_not_saved)) },
            text = { Text(stringResource(R.string.do_want_leave)) },
            confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.common_leave)) } },
            dismissButton = {
                TextButton(onClick = {
                    confirmLeave = false
                }) { Text(stringResource(R.string.journal_stay)) }
            },
        )
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(OnboardingBrush)
            .imePadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconButton(onClick = ::leave, modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White)) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.common_close), tint = JournalInk)
            }
            Text(
                stringResource(if (existing == null) R.string.journal_new_memory else R.string.journal_edit_memory),
                style = CardTitle, modifier = Modifier.weight(1f), color = JournalInk
            )
            Button(enabled = !busy && canSave, onClick = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                onSave(title, body, entryDate, mood, entryType)
            }) { Text(stringResource(R.string.common_save)) }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = {
                    val date = runCatching { LocalDate.parse(entryDate) }.getOrElse {
                        LocalDate.parse(istanbulTodayIso())
                    }
                    DatePickerDialog(context, { _, year, month, day ->
                        entryDate = LocalDate.of(year, month + 1, day).toString()
                    }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
                        datePicker.maxDate = System.currentTimeMillis()
                        datePicker.minDate =
                            LocalDate.of(1900, 1, 1).atStartOfDay(java.time.ZoneId.systemDefault())
                                .toInstant().toEpochMilli()
                    }.show()
                }, enabled = !busy) {
                    Text(
                        journalDateLabel(entryDate, true),
                        style = ButtonLabel,
                        color = HomePrimary
                    )
                }
                Column {
                    TextButton(onClick = { typeExpanded = true }, enabled = !busy) {
                        Text(journalTypeLabel(entryType), style = ButtonLabel, color = HomePrimary)
                    }
                    DropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }) {
                        journalComposerTypes(existing?.entryType).forEach { type ->
                            DropdownMenuItem(text = { Text(journalTypeLabel(type)) }, onClick = {
                                entryType = type; typeExpanded = false
                            })
                        }
                    }
                }
                TextButton(onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    preview = !preview
                }) {
                    Text(
                        stringResource(if (preview) R.string.journal_return_writing else R.string.journal_read_preview),
                        color = HomePrimary
                    )
                }
            }
            JournalCard {
                if (preview) {
                    Text(title.ifBlank { stringResource(R.string.journal_untitled) }, style = HomeSectionTitle, color = JournalInk)
                    Text(journalDateLabel(entryDate, true), style = BodySmall, color = JournalMuted)
                    journalMoodLabel(mood)?.let { JournalTag(it) }
                    Text(
                        body.ifBlank { stringResource(R.string.journal_preview_empty) },
                        style = BodyLarge.copy(lineHeight = 28.sp), color = JournalInk, modifier = Modifier.heightIn(min = 200.dp),
                    )
                    (state.photos + state.stagedPreviews).forEach {
                        JournalPhotoThumb(it, 280.dp, JournalPhotoCopy.photoLabel, large = true)
                    }
                } else {
                    BasicTextField(
                        value = title,
                        onValueChange = { editText(it, body) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().aboveKeyboard().semantics { contentDescription = titleLabel },
                        textStyle = HomeSectionTitle.copy(color = JournalInk),
                        cursorBrush = SolidColor(HomePrimary),
                        decorationBox = { field ->
                            Box(Modifier.heightIn(min = 40.dp), contentAlignment = Alignment.CenterStart) {
                                if (title.isEmpty()) Text(titleLabel, style = HomeSectionTitle, color = JournalMuted)
                                field()
                            }
                        },
                    )
                    if (title.trim().length > 120) {
                        Text(stringResource(R.string.journal_title_limit), style = BodySmall, color = ErrorRed)
                    }
                    HorizontalDivider(color = HomeSurfacePink)
                    BasicTextField(
                        value = body,
                        onValueChange = { editText(title, it) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp).aboveKeyboard().semantics { contentDescription = bodyLabel },
                        textStyle = BodyLarge.copy(color = JournalInk, lineHeight = 28.sp),
                        cursorBrush = SolidColor(HomePrimary),
                        decorationBox = { field ->
                            Box {
                                if (body.isEmpty()) Text(hint, style = BodyLarge.copy(lineHeight = 28.sp), color = JournalMuted)
                                field()
                            }
                        },
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(enabled = !busy && history.canUndo, onClick = { restoreText(history.undo()) }) {
                            Text(stringResource(R.string.journal_undo))
                        }
                        TextButton(enabled = !busy && history.canRedo, onClick = { restoreText(history.redo()) }) {
                            Text(stringResource(R.string.journal_redo))
                        }
                        Text(
                            stringResource(R.string.journal_character_count, body.length),
                            style = HomeLabel,
                            color = if (body.length > 4000) ErrorRed else JournalMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            if (!preview) {
                JournalCard {
                    Text(stringResource(R.string.how_feeling_today), style = CardTitle, color = JournalInk)
                    FeelingRow(journalFeelingChoices(mood), mood, !busy) { mood = if (mood == it) null else it }
                }
                JournalCard {
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = !busy, role = Role.Button) { inspirationExpanded = !inspirationExpanded }.heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.journal_inspiration_title), style = CardTitle, color = JournalInk, modifier = Modifier.weight(1f))
                        Icon(
                            if (inspirationExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = stringResource(if (inspirationExpanded) R.string.journal_hide_inspiration else R.string.journal_show_inspiration),
                            tint = HomePrimary,
                        )
                    }
                    if (inspirationExpanded) JournalInspirationCard(body = body, busy = busy, onBodyChange = { editText(title, it) })
                }
            }

            if (state.stagedPreviews.isNotEmpty()) {
                Text(
                    stringResource(
                        R.string.loc_journalscreen_gorsel_secildi_gorselleri_yuklemek_icin_kaydet_dugmesine_dokun,
                        state.stagedPreviews.size
                    ), style = BodySmall, color = JournalInk
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.stagedPreviews.forEach {
                        JournalPhotoThumb(
                            it,
                            64.dp,
                            JournalPhotoCopy.chosen
                        )
                    }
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
                color = Color.White,
                border = BorderStroke(1.dp, HomeBorder),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        stringResource(if (state.photoPickerNeedsReward) R.string.journal_photo_watch_add else R.string.choose_photo_ultrasound),
                        style = CardTitle, color = HomePrimary
                    )
                    Text(
                        state.photoSummary.ifBlank { stringResource(R.string.photos_ultrasound_images_use_same_allowance) },
                        style = BodySmall, color = JournalMuted
                    )
                }
            }
            if (state.hasStagedPhoto && state.selected != null && !busy) {
                SecondaryButton(
                    localized("loc_journalscreen_secilen_fotograflari_yuklemeyi_tekrar_dene"),
                    onClick = { onEvent(JournalEvent.AddPhoto) })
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


            if (preparing) {
                Text(
                    stringResource(R.string.journal_photo_preparing),
                    style = BodySmall,
                    color = JournalMuted
                )
            }
            Text(
                stringResource(R.string.journal_book_inclusion_note),
                style = BodySmall,
                color = JournalMuted
            )
            Text(
                stringResource(R.string.record_not_medical_follow_up_if),
                style = BodySmall,
                color = JournalMuted
            )
            if (state.loading) {
                Text(
                    stringResource(R.string.journal_saving_text),
                    style = BodySmall,
                    color = JournalMuted
                )
            }
            if (state.savingPhoto) {
                Text(
                    stringResource(R.string.journal_saving_photo),
                    style = BodySmall,
                    color = JournalMuted
                )
            }
        }

    }
}

@Composable
private fun FeelingRow(values: List<String>, current: String?, enabled: Boolean, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        values.forEach { value ->
            val chosen = value == current
            val label = journalMoodLabel(value) ?: value
            Surface(
                onClick = { onSelect(value) },
                enabled = enabled,
                shape = CircleShape,
                color = if (chosen) HomePrimary else HomeSurfacePink,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        selected = chosen
                        contentDescription = label
                    },
            ) {
                Text(
                    label, style = BodySmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    color = if (chosen) Color.White else JournalInk,
                )
            }
        }
    }
}

private val JournalInk = TextPrimary
private val JournalMuted = TextSecondary
private val JournalClay = DeepFuchsia
