package com.yonababy.app.feature.birth.page

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalDateLabel
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.model.journalWeekLabel
import com.yonababy.app.feature.journal.model.storySections
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.home.model.homeWeekLine
import com.yonababy.app.feature.pregnancy.viewmodel.BirthDraft
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel
import com.yonababy.app.session.defaultStoryTitle
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.Border
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.White
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Page
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.QuietLink
import com.yonababy.app.ui.SecondaryButton
import com.yonababy.app.ui.TextPrimary
import com.yonababy.app.ui.TextSecondary

@Composable
fun BirthDialog(
    draft: BirthDraft,
    pregnancy: PregnancySnapshot?,
    onDate: (String) -> Unit,
    onName: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().background(Page, RoundedCornerShape(20.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (draft.correcting) "Doğum tarihini düzelt" else "Doğum yaptım",
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text("Doğum tarihini kaydetmeden gebelik durumu değişmez.", color = TextSecondary, fontSize = 15.sp)
            Text("Gebelik özeti", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            pregnancy?.startDate?.let { Text("Başlangıç ${formatIsoDateTr(it)}", color = TextSecondary, fontSize = 15.sp) }
            pregnancy?.dueDate?.let { Text("Tahmini doğum ${formatIsoDateTr(it)}", color = TextSecondary, fontSize = 15.sp) }
            if (pregnancy?.status != "born") {
                homeWeekLine(pregnancy?.week, pregnancy?.day)?.let { Text(it, color = TextSecondary, fontSize = 15.sp) }
            }
            OutlinedTextField(draft.date, onDate, Modifier.fillMaxWidth(), label = { Text("Doğum tarihi") }, singleLine = true)
            OutlinedTextField(draft.name, onName, Modifier.fillMaxWidth(), label = { Text("Bebeğin adı") }, singleLine = true)
            draft.error?.let { Text(it, color = ErrorRed, fontSize = 15.sp) }
            PrimaryButton("Devam et", onClick = onSubmit)
            SecondaryButton("Vazgeç", onClick = onDismiss)
        }
    }
}

@Composable
fun PostpartumHome(pregnancy: PregnancySnapshot, onStory: () -> Unit, onCorrect: () -> Unit, onUndo: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(FuchsiaWash, RoundedCornerShape(20.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Hoş geldin", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        val name = pregnancy.babyName?.takeIf { it.isNotBlank() }
        Text(
            if (name == null) "Hamilelik anıların duruyor. Bebek takibi bu ekranda yok." else "$name ile bu yolculuk burada duruyor. Hamilelik anıların duruyor.",
            color = TextSecondary,
            fontSize = 16.sp,
        )
        pregnancy.birthDate?.let { Text("Doğum tarihi ${formatIsoDateTr(it)}", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        PrimaryButton(defaultStoryTitle, onClick = onStory)
        SecondaryButton("Doğum tarihini düzelt", onClick = onCorrect)
        QuietLink("Yanlışlıkla işaretledim", onClick = onUndo)
    }
}

@Composable
fun StoryRoute(state: UiState, onBack: () -> Unit, onOpen: (JournalEntry) -> Unit) {
    val journal: JournalViewModel = hiltViewModel()
    val pregnancy: PregnancyViewModel = hiltViewModel()
    val ui by journal.state.collectAsStateWithLifecycle()
    var title by remember(state.userId) { mutableStateOf(pregnancy.storyTitle()) }
    LaunchedEffect(state.userId) { journal.load() }
    StoryScreen(title, { title = it }, { pregnancy.saveStoryTitle(title) }, state.pregnancy, ui.items, ui.loading, ui.error, onBack, onOpen)
}

@Composable
private fun StoryScreen(
    title: String,
    onTitle: (String) -> Unit,
    onSaveTitle: () -> Unit,
    pregnancy: PregnancySnapshot?,
    items: List<JournalEntry>,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onOpen: (JournalEntry) -> Unit,
) {
    val sections = storySections(items)
    Column(Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        QuietLink("Kapat", onClick = {
            onSaveTitle()
            onBack()
        })
        Column(Modifier.fillMaxWidth().background(FuchsiaWash, RoundedCornerShape(20.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title, onTitle, Modifier.fillMaxWidth(), singleLine = true)
            pregnancy?.babyName?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Fuchsia, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            pregnancy?.birthDate?.let { Text("Doğum tarihi ${formatIsoDateTr(it)}", color = TextSecondary, fontSize = 15.sp) }
        }
        if (loading && items.isEmpty()) Text("Yükleniyor", color = TextSecondary, fontSize = 15.sp)
        if (error != null && items.isEmpty()) Text(error, color = ErrorRed, fontSize = 15.sp)
        if (!loading && items.isEmpty() && error == null) {
            Column(Modifier.fillMaxWidth().background(White, RoundedCornerShape(20.dp)).border(1.dp, Border, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Henüz bir anın yok.", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("Hamilelik hikâyen, yazdığın anılarla burada toplanacak.", color = TextSecondary, fontSize = 15.sp)
            }
        }
        sections.forEach { section ->
            Text(if (section.week == null) "Haftası yazılmamış" else "${section.week}. hafta", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            section.entries.forEach { entry ->
                Column(Modifier.fillMaxWidth().background(White, RoundedCornerShape(20.dp)).border(1.dp, Border, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(entry.displayTitle, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(journalDateLabel(entry.entryDate, true), color = TextSecondary, fontSize = 14.sp)
                    journalWeekLabel(entry.pregnancyWeek, entry.pregnancyDay, true)?.let {
                        Text(it, color = Fuchsia, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    journalMoodLabel(entry.mood)?.let { Text(it, color = TextSecondary, fontSize = 14.sp) }
                    Text(entry.body, color = TextPrimary, fontSize = 16.sp, lineHeight = 24.sp)
                    QuietLink("Anıyı aç", onClick = { onOpen(entry) })
                }
            }
        }
    }
}
