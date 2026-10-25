package com.yonababy.app.feature.birth.page

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.BuildConfig
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.BadgeLabel

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.FileProvider
import com.yonababy.app.feature.birth.viewmodel.StoryPurchaseUi
import com.yonababy.app.feature.birth.viewmodel.StoryPurchaseViewModel
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalDateLabel
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.model.journalWeekLabel
import com.yonababy.app.feature.journal.model.storySections
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.birthDateBounds
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.pregnancy.model.istanbulToday
import com.yonababy.app.feature.pregnancy.pickerMillis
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
    val copyPregnancyStatusDoesNotChangeUntil = stringResource(R.string.pregnancy_status_does_not_change_until)
    val copyPregnancySummary1 = stringResource(R.string.pregnancy_summary)
    val copyBirthDate2 = stringResource(R.string.birth_date)
    val copyBabysName3 = stringResource(R.string.babys_name)
    val copyCommonContinueOn4 = stringResource(R.string.common_continue_on)
    val copyCommonCancel5 = stringResource(R.string.common_cancel)
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().background(Page, RoundedCornerShape(20.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (draft.correcting) localized("correct_birth_date") else localized("have_given_birth"), style = ScreenTitle,
                color = TextPrimary,
            )
            Text(copyPregnancyStatusDoesNotChangeUntil, style = Body, color = TextSecondary)
            Text(copyPregnancySummary1, style = CardTitle, color = TextPrimary)
            pregnancy?.startDate?.let { Text(stringResource(R.string.loc_birthscreens_baslangic, formatIsoDateTr(it)), style = Body, color = TextSecondary) }
            pregnancy?.dueDate?.let { Text(stringResource(R.string.loc_homesections_tahmini_dogum, formatIsoDateTr(it)), style = Body, color = TextSecondary) }
            if (pregnancy?.status != "born") {
                homeWeekLine(pregnancy?.week, pregnancy?.day)?.let { Text(it, style = Body, color = TextSecondary) }
            }
            Text(copyBirthDate2, style = ButtonLabel, color = TextPrimary)
            SecondaryButton(if (draft.date.isBlank()) localized("choose_date") else formatIsoDateTr(draft.date)) {
                val bounds = birthDateBounds(pregnancy?.startDate, istanbulToday())
                val initial = runCatching { java.time.LocalDate.parse(draft.date) }.getOrNull()?.let { parsed ->
                    if (parsed in bounds) parsed else bounds.endInclusive
                } ?: bounds.endInclusive
                val dialog = DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        onDate("%04d-%02d-%02d".format(year, month + 1, day))
                    },
                    initial.year,
                    initial.monthValue - 1,
                    initial.dayOfMonth,
                )
                dialog.datePicker.minDate = bounds.start.pickerMillis(endOfDay = false)
                dialog.datePicker.maxDate = bounds.endInclusive.pickerMillis(endOfDay = true)
                dialog.show()
            }
            OutlinedTextField(draft.name, onName, Modifier.fillMaxWidth(), label = { Text(copyBabysName3) }, singleLine = true)
            draft.error?.let { Text(it, style = Body, color = ErrorRed) }
            PrimaryButton(copyCommonContinueOn4, onClick = onSubmit)
            SecondaryButton(copyCommonCancel5, onClick = onDismiss)
        }
    }
}

@Composable
fun PostpartumHome(pregnancy: PregnancySnapshot, onStory: () -> Unit, onCorrect: () -> Unit, onUndo: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(FuchsiaWash, RoundedCornerShape(20.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.welcome), style = HeroTitle, color = TextPrimary)
        val name = pregnancy.babyName?.takeIf { it.isNotBlank() }
        Text(
            if (name == null) localized("loc_birthscreens_hamilelik_anilarin_duruyor_bebek_takibi_bu_ekranda_yok") else localized("loc_birthscreens_ile_bu_yolculuk_burada_duruyor_hamilelik_anilarin_duruyor", name), style = BodyLarge,
            color = TextSecondary,
        )
        pregnancy.birthDate?.let { Text(stringResource(R.string.loc_birthscreens_dogum_tarihi, formatIsoDateTr(it)), style = CardTitle, color = TextPrimary) }
        PrimaryButton(defaultStoryTitle, onClick = onStory)
        SecondaryButton(stringResource(R.string.correct_birth_date), onClick = onCorrect)
        QuietLink(stringResource(R.string.marked_by_mistake), onClick = onUndo)
    }
}

@Composable
fun StoryRoute(state: UiState, onBack: () -> Unit, onOpen: (JournalEntry) -> Unit) {
    val journal: JournalViewModel = hiltViewModel()
    val pregnancy: PregnancyViewModel = hiltViewModel()
    val purchaseModel: StoryPurchaseViewModel = hiltViewModel()
    val ui by journal.state.collectAsStateWithLifecycle()
    val purchase by purchaseModel.ui.collectAsStateWithLifecycle()
    val photos by purchaseModel.photos.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity
    var title by remember(state.userId) { mutableStateOf(pregnancy.storyTitle()) }
    LaunchedEffect(activity) { if (activity != null) purchaseModel.attach(activity) }
    LaunchedEffect(state.userId) {
        journal.load()
        purchaseModel.refresh()
    }
    LaunchedEffect(ui.items.map { it.id }) {
        purchaseModel.loadPhotos(ui.items.map { it.id })
    }
    StoryScreen(title, { title = it }, { pregnancy.saveStoryTitle(title) }, state.pregnancy, ui.items, ui.loading, ui.error, purchase, purchaseModel::buy, purchaseModel::restore, { purchaseModel.createPdf(title, BuildConfig.DEBUG) }, { purchaseModel.previewPdf(title) }, onBack, onOpen, photos)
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
    purchase: StoryPurchaseUi,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    onPdf: () -> Unit,
    onPreview: () -> Unit,
    onBack: () -> Unit,
    onOpen: (JournalEntry) -> Unit,
    photos: Map<String, List<ByteArray>> = emptyMap(),
) {
    val copyPhoto = stringResource(R.string.photo)
    val copyMemoryPhoto1 = stringResource(R.string.memory_photo)
    val copyOpenMemory2 = stringResource(R.string.open_memory)
    val sections = storySections(items)
    Column(Modifier.fillMaxSize().background(Page).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        QuietLink(stringResource(R.string.common_close), onClick = {
            onSaveTitle()
            onBack()
        })
        Column(Modifier.fillMaxWidth().background(FuchsiaWash, RoundedCornerShape(20.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title, onTitle, Modifier.fillMaxWidth(), singleLine = true)
            pregnancy?.babyName?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = SectionTitle, color = Fuchsia)
            }
            pregnancy?.birthDate?.let { Text(stringResource(R.string.loc_birthscreens_dogum_tarihi, formatIsoDateTr(it)), style = Body, color = TextSecondary) }
            Text(stringResource(R.string.loc_birthscreens_ani, items.size), style = BodySmall, color = TextSecondary)
            StoryPurchaseBar(purchase, onBuy, onRestore, onPdf, onPreview)
        }
        if (loading && items.isEmpty()) Text(stringResource(R.string.common_loading), style = Body, color = TextSecondary)
        if (error != null && items.isEmpty()) Text(error, style = Body, color = ErrorRed)
        if (!loading && items.isEmpty() && error == null) {
            Column(Modifier.fillMaxWidth().background(White, RoundedCornerShape(20.dp)).border(1.dp, Border, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.do_not_have_memory_yet), style = SectionTitle, color = TextPrimary)
                Text(stringResource(R.string.pregnancy_story_will_gather_here_memories), style = Body, color = TextSecondary)
            }
        }
        if (purchase.busy && !loading) Text(stringResource(R.string.getting_ready), style = Body, color = TextSecondary)
        sections.forEach { section ->
            Text(if (section.week == null) localized("loc_birthscreens_haftasi_yazilmamis") else localized("loc_screenchrome_hafta", section.week), style = SectionTitle, color = TextPrimary)
            section.entries.forEach { entry ->
                Column(Modifier.fillMaxWidth().background(White, RoundedCornerShape(20.dp)).border(1.dp, Border, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(entry.displayTitle, style = CardTitle, color = TextPrimary)
                    Text(journalDateLabel(entry.entryDate, true), style = BodySmall, color = TextSecondary)
                    journalWeekLabel(entry.pregnancyWeek, entry.pregnancyDay, true)?.let {
                        Text(it, style = ButtonLabel, color = Fuchsia)
                    }
                    journalMoodLabel(entry.mood)?.let { Text(it, style = BodySmall, color = TextSecondary) }
                    Text(entry.body, style = BodyLarge, color = TextPrimary)
                    photos[entry.id].orEmpty().forEach { bytes ->
                        val bitmap = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                        if (bitmap != null) {
                            Text(copyPhoto, style = BadgeLabel, color = Fuchsia)
                            Image(bitmap.asImageBitmap(), contentDescription = copyMemoryPhoto1, modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                        }
                    }
                    QuietLink(copyOpenMemory2, onClick = { onOpen(entry) })
                }
            }
        }
    }
}

@Composable
private fun StoryPurchaseBar(purchase: StoryPurchaseUi, onBuy: () -> Unit, onRestore: () -> Unit, onPdf: () -> Unit, onPreview: () -> Unit) {
    val copyShareSave = stringResource(R.string.share_save)
    val context = LocalContext.current
    LaunchedEffect(purchase.shareToken) {
        val file = purchase.pdf
        if (purchase.shareToken > 0 && file != null) shareStoryPdf(context, file)
    }
    val trialDownload = BuildConfig.DEBUG
    purchase.notice?.let { Text(it, style = BodySmall, color = ErrorRed) }
    if (trialDownload) {
        PrimaryButton(
            if (purchase.busy) stringResource(R.string.getting_ready) else stringResource(R.string.story_download_book),
            enabled = !purchase.busy,
            onClick = onPdf,
        )
    }
    if (purchase.entitled) {
        if (!trialDownload) {
            PrimaryButton(if (purchase.busy) stringResource(R.string.getting_ready) else localized("loc_birthscreens_pdf_olustur"), enabled = !purchase.busy, onClick = onPdf)
        }
        purchase.pdf?.let {
            SecondaryButton(copyShareSave, onClick = { shareStoryPdf(context, it) })
        }
    } else if (purchase.configured) {
        SecondaryButton(localized("loc_birthscreens_kitabimi_on_izle"), enabled = !purchase.busy, onClick = onPreview)
        PrimaryButton(localized("loc_birthscreens_kitabi_satin_al", purchase.priceLabel), enabled = !purchase.busy, onClick = onBuy)
        SecondaryButton(stringResource(R.string.restore_purchases), enabled = purchase.busy, onClick = onRestore)
    } else if (!trialDownload) {
        Text(stringResource(R.string.purchasing_not_set_up_yet), style = BodySmall, color = TextSecondary)
    }
}

private fun shareStoryPdf(context: android.content.Context, file: java.io.File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, localized("loc_birthscreens_kitabi_paylas")))
}
