package com.yonababy.app.feature.journal.page

import com.yonababy.app.feature.journal.presentation.JournalEvent

import com.yonababy.app.feature.journal.state.JournalUi

import com.yonababy.app.ui.*

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.istanbulTodayIso
import com.yonababy.app.feature.journal.model.journalComposerTypes
import com.yonababy.app.feature.journal.model.journalDateLabel
import com.yonababy.app.feature.journal.model.journalFeelingChoices
import com.yonababy.app.feature.journal.model.journalListBadge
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
    onBack: () -> Unit,
    onEvent: (JournalEvent) -> Unit,
) {
    BackHandler(enabled = !state.editing) {
        if (state.selected != null) onEvent(JournalEvent.BackToList) else onBack()
    }
    val pages = rememberSaveableStateHolder()
    val pageKey = when {
        state.editing -> "editor:${state.selected?.id ?: "new"}"
        state.selected != null -> "detail:${state.selected?.id}"
        else -> "list"
    }
    pages.SaveableStateProvider(pageKey) {
        when {
            state.editing -> key(state.selected?.id ?: "new") {
                JournalEditor(
                    state.selected,
                    state.loading,
                    state.error,
                    babyName,
                    onSave = { title, body, date, mood, type -> onEvent(JournalEvent.Save(title, body, date, mood, type)) },
                    onClose = { onEvent(JournalEvent.CloseEditor) },
                )
            }
            state.selected != null -> JournalDetail(state, guest, babyName, onEvent, onBack)
            else -> JournalList(state, guest, onEvent, onBack)
        }
    }
}

@Composable
private fun JournalList(state: JournalUi, guest: Boolean, onEvent: (JournalEvent) -> Unit, onBack: () -> Unit) {
    val empty = !state.loading && state.error == null && state.items.isEmpty()
    Column(Modifier.fillMaxSize().background(JournalPaper)) {
        ScreenToolbar("Anne Günlüğüm", onBack, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!empty) {
            PrimaryButton("+ Bugününü yaz", enabled = !state.loading, onClick = { onEvent(JournalEvent.StartCreate) })
        }
        if (guest) {
            Text("Anılar bu misafir hesabında durur. Hesabını oluşturursan aynı kayıtlar kalır. Başka bir hesapla giriş bu anıları taşımaz.", color = JournalMuted, fontSize = 14.sp, lineHeight = 20.sp)
        }
        if (state.loading && state.items.isEmpty()) {
            CircularProgressIndicator(color = JournalClay)
        }
        state.error?.let {
            Text(it, color = ErrorRed, fontSize = 16.sp)
            SecondaryButton("Tekrar dene", onClick = { onEvent(JournalEvent.Load()) })
        }
        if (empty) {
            Text("Henüz bir anın yok.", color = JournalInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("Bugününü yazmaya ne dersin?", color = JournalMuted, fontSize = 16.sp, lineHeight = 24.sp)
            PrimaryButton("İlk anımı yaz", enabled = !state.loading, onClick = { onEvent(JournalEvent.StartCreate) })
        }
        state.items.forEach { entry ->
            Surface(onClick = { onEvent(JournalEvent.Open(entry)) }, shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val week = journalWeekLabel(entry.pregnancyWeek, entry.pregnancyDay, false)
                    Text(listOfNotNull(journalDateLabel(entry.entryDate, false), week).joinToString(" · "), color = JournalMuted, fontSize = 13.sp)
                    Text(journalListBadge(entry.entryType, entry.mood), color = JournalInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    val preview = entry.body.ifBlank { entry.preview }
                    if (preview.isNotBlank()) {
                        Text(preview, color = JournalMuted, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (state.hasMore) {
            SecondaryButton("Daha fazla", enabled = !state.loading, onClick = { onEvent(JournalEvent.Load(false)) })
        }
        }
    }
}

@Composable
private fun JournalDetail(state: JournalUi, guest: Boolean, babyName: String?, onEvent: (JournalEvent) -> Unit, onBack: () -> Unit) {
    val entry = state.selected ?: return
    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = { onEvent(JournalEvent.CancelDelete) },
            title = { Text("Bu anı silinsin mi?") },
            text = { Text("Bu anıyı silmek istediğine emin misin?") },
            confirmButton = { TextButton(onClick = { onEvent(JournalEvent.ConfirmDelete) }) { Text("Sil") } },
            dismissButton = { TextButton(onClick = { onEvent(JournalEvent.CancelDelete) }) { Text("Vazgeç") } },
        )
    }
    Column(Modifier.fillMaxSize().background(JournalPaper)) {
        ScreenToolbar(if (entry.entryType == "letter") journalLetterHeading(babyName) else entry.displayTitle, { onEvent(JournalEvent.BackToList) }, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (entry.entryType == "letter") {
            Text(journalLetterHeading(babyName), color = JournalPlum, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(journalDateLabel(entry.entryDate, true), color = JournalMuted, fontSize = 14.sp)
        journalWeekLabel(entry.pregnancyWeek, entry.pregnancyDay, true)?.let { Text(it, color = JournalMuted, fontSize = 14.sp) }
        if (entry.entryType == "letter") {
            journalMoodLabel(entry.mood)?.let { Text(it, color = JournalInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
        } else {
            Text(journalListBadge(entry.entryType, entry.mood), color = JournalInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        if (entry.body.isNotBlank()) {
            Text(entry.body, color = JournalInk, fontSize = 16.sp, lineHeight = 24.sp)
        }
        Text("Bu kayıt tıbbi takip değildir.", color = JournalMuted, fontSize = 13.sp)
        if (guest) {
            Text("Bu anı misafir hesabına bağlıdır.", color = JournalMuted, fontSize = 13.sp)
        }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        if (state.loading) {
            CircularProgressIndicator(color = JournalClay)
        }
        PrimaryButton("Düzenle", enabled = !state.loading, onClick = { onEvent(JournalEvent.StartEdit) })
        SecondaryButton("Sil", enabled = !state.loading, onClick = { onEvent(JournalEvent.AskDelete) })
        QuietLink("İçeriklere dön", onClick = onBack)
        }
    }
}

@Composable
private fun JournalEditor(
    existing: JournalEntry?,
    loading: Boolean,
    error: String?,
    babyName: String?,
    onSave: (String, String, String, String?, String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var body by rememberSaveable { mutableStateOf(existing?.body.orEmpty()) }
    var entryDate by rememberSaveable { mutableStateOf(existing?.entryDate ?: istanbulTodayIso()) }
    var mood by rememberSaveable { mutableStateOf(existing?.mood) }
    var entryType by rememberSaveable { mutableStateOf(existing?.entryType ?: "note") }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val dirty = title != existing?.title.orEmpty() || body != existing?.body.orEmpty() || entryDate != (existing?.entryDate ?: istanbulTodayIso()) || mood != existing?.mood || entryType != (existing?.entryType ?: "note")
    val canSave = if (entryType == "feeling") !mood.isNullOrBlank() else body.isNotBlank()
    val hint = if (entryType == "letter") journalLetterHeading(babyName) else "Aklından geçenleri buraya yaz..."
    fun leave() {
        if (dirty) confirmLeave = true else onClose()
    }
    BackHandler { leave() }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Değişiklikler kaydedilmedi") },
            text = { Text("Çıkmak istiyor musun?") },
            confirmButton = { TextButton(onClick = onClose) { Text("Çık") } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Kal") } },
        )
    }
    Column(Modifier.fillMaxSize().background(JournalPaper).imePadding()) {
        ScreenToolbar(if (existing == null) "Bugününü yaz" else "Anıyı düzenle", ::leave, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (existing == null) "Bugününü yaz" else "Anıyı düzenle", color = JournalInk, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        ChoiceRow(journalComposerTypes(existing?.entryType), entryType, ::journalTypeLabel) { entryType = it }
        Text("Bugün nasıl hissediyorsun?", color = JournalInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        FeelingRow(journalFeelingChoices(mood), mood) { mood = if (mood == it) null else it }
        if (entryType == "moment") {
            ChoiceRow(journalSuggestions, title, { it }) { title = it }
        }
        OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth().aboveKeyboard(), label = { Text("Başlık") }, singleLine = true)
        OutlinedTextField(
            body,
            { body = it },
            modifier = Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text(if (entryType == "feeling") "Açıklama" else "Yazı") },
            placeholder = { Text(hint, color = JournalMuted) },
            minLines = 4,
        )
        SecondaryButton("Tarih seç") {
            val date = runCatching { LocalDate.parse(entryDate) }.getOrElse { LocalDate.parse(istanbulTodayIso()) }
            DatePickerDialog(context, { _, year, month, day ->
                entryDate = "%04d-%02d-%02d".format(year, month + 1, day)
            }, date.year, date.monthValue - 1, date.dayOfMonth).show()
        }
        Text(journalDateLabel(entryDate, true), color = JournalMuted, fontSize = 14.sp)
        Text("Bu kayıt tıbbi takip değildir. Hafta, gebelik tarihin varsa kayıt sırasında hesaplanır.", color = JournalMuted, fontSize = 13.sp, lineHeight = 18.sp)
        error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        if (loading) {
            CircularProgressIndicator(color = JournalClay)
        }
        PrimaryButton("Kaydet", enabled = !loading && canSave, onClick = { onSave(title, body, entryDate, mood, entryType) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceRow(values: List<String>, selected: String?, label: (String) -> String, onSelect: (String) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { value ->
            val chosen = value == selected
            Surface(
                onClick = { onSelect(value) },
                shape = RoundedCornerShape(20.dp),
                color = if (chosen) JournalWash else Color.White,
                border = BorderStroke(1.dp, if (chosen) JournalClay else JournalLeaf),
            ) {
                Text(
                    label(value),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    color = if (chosen) JournalClay else JournalInk,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun FeelingRow(values: List<String>, selected: String?, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { value ->
            val chosen = value == selected
            Surface(
                onClick = { onSelect(value) },
                shape = RoundedCornerShape(20.dp),
                color = if (chosen) JournalWash else Color.White,
                border = BorderStroke(1.dp, if (chosen) JournalClay else JournalLeaf),
            ) {
                Text(
                    journalMoodLabel(value) ?: value,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    color = if (chosen) JournalClay else JournalInk,
                    fontSize = 14.sp,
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
private val JournalPlum = Spiritual
private val JournalLeaf = Sage
