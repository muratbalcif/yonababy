package com.yonababy.app.feature.journal.page

import com.yonababy.app.feature.journal.viewmodel.JournalViewModel

import com.yonababy.app.feature.journal.state.JournalUi

import com.yonababy.app.ui.*

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.istanbulTodayIso
import com.yonababy.app.feature.journal.model.journalDisplayTitle
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.model.journalMoods
import com.yonababy.app.feature.journal.model.journalSuggestions
import com.yonababy.app.feature.journal.model.journalTypeLabel
import com.yonababy.app.feature.journal.model.journalTypes
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import java.time.LocalDate

@Composable
fun JournalScreen(model: JournalViewModel, guest: Boolean, onBack: () -> Unit) {
    val state by model.state.collectAsState()
    LaunchedEffect(Unit) { model.load() }
    when {
        state.editing -> key(state.selected?.id ?: "new") {
            JournalEditor(state.selected, state.loading, state.error, model::save, model::closeEditor)
        }
        state.selected != null -> JournalDetail(state, guest, model, onBack)
        else -> JournalList(state, guest, model, onBack)
    }
}

@Composable
private fun JournalList(state: JournalUi, guest: Boolean, model: JournalViewModel, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenToolbar("Anı defteri", onBack, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (guest) {
            Text("Anılar bu misafir hesabında durur. Hesabını oluşturursan aynı kayıtlar kalır. Başka bir hesapla giriş bu anıları taşımaz.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        }
        if (state.loading && state.items.isEmpty()) {
            CircularProgressIndicator(color = Clay)
        }
        state.error?.let {
            Text(it, color = ErrorRed, fontSize = 16.sp)
            SecondaryButton("Tekrar dene", onClick = { model.load() })
        }
        if (!state.loading && state.error == null && state.items.isEmpty()) {
            Text("Henüz bir anın yok. İstersen bugünden bir not bırakabilirsin.", color = MutedInk, fontSize = 16.sp, lineHeight = 24.sp)
        }
        state.items.forEach { entry ->
            Surface(onClick = { model.open(entry) }, shape = RoundedCornerShape(20.dp), color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(formatIsoDateTr(entry.entryDate), color = MutedInk, fontSize = 13.sp)
                    Text(entry.displayTitle, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    if (entry.preview.isNotBlank() && entry.preview != entry.displayTitle) {
                        Text(entry.preview, color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp)
                    }
                    val week = entry.pregnancyWeek?.let { "$it. hafta" }
                    val mood = journalMoodLabel(entry.mood)
                    Text(listOfNotNull(journalTypeLabel(entry.entryType), week, mood).joinToString(" · "), color = MutedInk, fontSize = 13.sp)
                }
            }
        }
        if (state.hasMore) {
            SecondaryButton("Daha fazla", enabled = !state.loading, onClick = { model.load(reset = false) })
        }
        PrimaryButton("Yeni anı", enabled = !state.loading, onClick = model::startCreate)
        }
    }
}

@Composable
private fun JournalDetail(state: JournalUi, guest: Boolean, model: JournalViewModel, onBack: () -> Unit) {
    val entry = state.selected ?: return
    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = model::cancelDelete,
            title = { Text("Bu anı silinsin mi?") },
            text = { Text("Silinen not geri alınamaz.") },
            confirmButton = { TextButton(onClick = model::confirmDelete) { Text("Sil") } },
            dismissButton = { TextButton(onClick = model::cancelDelete) { Text("Vazgeç") } },
        )
    }
    Column(Modifier.fillMaxSize()) {
        ScreenToolbar(entry.displayTitle, model::backToList, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(formatIsoDateTr(entry.entryDate), color = MutedInk, fontSize = 14.sp)
        entry.pregnancyWeek?.let { Text("$it. hafta", color = MutedInk, fontSize = 14.sp) }
        Text(journalTypeLabel(entry.entryType), color = MutedInk, fontSize = 14.sp)
        journalMoodLabel(entry.mood)?.let { Text(it, color = MutedInk, fontSize = 14.sp) }
        Text(entry.body, color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
        Text("Bu kayıt tıbbi takip değildir.", color = MutedInk, fontSize = 13.sp)
        if (guest) {
            Text("Bu anı misafir hesabına bağlıdır.", color = MutedInk, fontSize = 13.sp)
        }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        if (state.loading) {
            CircularProgressIndicator(color = Clay)
        }
        PrimaryButton("Düzenle", enabled = !state.loading, onClick = model::startEdit)
        SecondaryButton("Sil", enabled = !state.loading, onClick = model::askDelete)
        QuietLink("İçeriklere dön", onClick = onBack)
        }
    }
}

@Composable
private fun JournalEditor(
    existing: JournalEntry?,
    loading: Boolean,
    error: String?,
    onSave: (String, String, String, String?, String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var body by rememberSaveable { mutableStateOf(existing?.body.orEmpty()) }
    var entryDate by rememberSaveable { mutableStateOf(existing?.entryDate ?: istanbulTodayIso()) }
    var mood by rememberSaveable { mutableStateOf(existing?.mood) }
    var entryType by rememberSaveable { mutableStateOf(existing?.entryType ?: "note") }
    var more by rememberSaveable { mutableStateOf(existing != null) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val dirty = title != existing?.title.orEmpty() || body != existing?.body.orEmpty() || entryDate != (existing?.entryDate ?: istanbulTodayIso()) || mood != existing?.mood || entryType != (existing?.entryType ?: "note")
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
    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenToolbar(if (existing == null) "Yeni anı" else "Anıyı düzenle", ::leave, inset = false)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(body, { body = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Not") }, minLines = 4)
        OutlinedTextField(entryDate, { entryDate = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Tarih") })
        SecondaryButton("Tarih seç") {
            val date = runCatching { LocalDate.parse(entryDate) }.getOrElse { LocalDate.parse(istanbulTodayIso()) }
            DatePickerDialog(context, { _, year, month, day ->
                entryDate = "%04d-%02d-%02d".format(year, month + 1, day)
            }, date.year, date.monthValue - 1, date.dayOfMonth).show()
        }
        Text(journalDisplayTitle(title, body, entryDate), color = MutedInk, fontSize = 14.sp)
        if (!more) {
            QuietLink("İsteğe bağlı alanlar") { more = true }
        } else {
            OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Başlık") })
            ChoiceRow(journalTypes, entryType, ::journalTypeLabel) { entryType = it }
            if (entryType == "moment") {
                ChoiceRow(journalSuggestions, title, { it }) { title = it }
            }
            ChoiceRow(journalMoods, mood, { journalMoodLabel(it) ?: it }) { mood = if (mood == it) null else it }
        }
        Text("Bu kayıt tıbbi takip değildir. Hafta, gebelik tarihin varsa kayıt sırasında hesaplanır.", color = MutedInk, fontSize = 13.sp, lineHeight = 18.sp)
        error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
        if (loading) {
            CircularProgressIndicator(color = Clay)
        }
        PrimaryButton("Kaydet", enabled = !loading && body.isNotBlank(), onClick = { onSave(title, body, entryDate, mood, entryType) })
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
                color = if (chosen) FuchsiaWash else White,
                border = BorderStroke(1.dp, if (chosen) DeepFuchsia else Border),
            ) {
                Text(
                    label(value),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    color = if (chosen) DeepFuchsia else Ink,
                    fontSize = 14.sp,
                )
            }
        }
    }
}
