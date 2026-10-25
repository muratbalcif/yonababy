package com.yonababy.app.feature.home.components

import com.yonababy.core.watchface.localization.localized

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.HeroTitle
import com.yonababy.core.designsystem.theme.ScreenTitle
import com.yonababy.core.designsystem.theme.SectionTitle
import com.yonababy.core.designsystem.theme.CardTitle
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.Body
import com.yonababy.core.designsystem.theme.BodySmall
import com.yonababy.core.designsystem.theme.ButtonLabel
import com.yonababy.core.designsystem.theme.Caption
import com.yonababy.core.designsystem.theme.BadgeLabel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.pregnancy.weekBabyDrawable
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyCategoryLabel
import com.yonababy.app.feature.home.model.HomeVisit
import com.yonababy.app.feature.home.state.HomeDash
import com.yonababy.app.feature.journal.model.journalMoodLabel
import com.yonababy.app.feature.journal.model.journalMoods
import com.yonababy.app.feature.home.model.daysUntil
import com.yonababy.app.feature.home.model.homeMonth
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.reminderTypeLabel
import com.yonababy.app.ui.aboveKeyboard
import com.yonababy.app.ui.DeepFuchsia
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.Fuchsia
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.SurfaceWhite
import com.yonababy.app.ui.TextPrimary
import java.time.LocalDate
import java.time.ZoneId

private val CardShape = RoundedCornerShape(24.dp)

@Composable
fun HomeHeader(name: String, greeting: String, onNotifications: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.loc_homesections_, greeting), style = BodySmall, color = MutedInk)
            Text(
                localized("loc_homesections_nasilsin", name),
                style = HeroTitle,
                color = TextPrimary,
            )
        }
        IconButton(onClick = onNotifications) {
            Icon(
                Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.notifications),
                tint = DeepFuchsia
            )
        }
    }
}

@Composable
fun HomeHero(
    pregnancy: PregnancySnapshot?,
    comparison: String?,
    length: String?,
    weight: String?,
    onEditDate: () -> Unit,
) {
    val week = pregnancy?.week
    val day = pregnancy?.day
    val month = homeMonth(pregnancy?.totalDays)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(DeepFuchsia, Fuchsia)))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (week == null || day == null) {
            Text(
                if (pregnancy == null) localized("loc_homesections_gebelik_tarihin_eklendiginde_haftan_burada_gorunur") else (pregnancy.message
                    ?: localized("loc_homesections_bu_tarih_araligin_disinda")), style = BodyLarge,
                color = Color.White,
            )
            Text(
                stringResource(R.string.add_pregnancy_date),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Fuchsia)
                    .clickable(onClick = onEditDate)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .semantics { role = Role.Button },
            )
            return
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        localized("loc_hometoday__2", week), style = HeroTitle,
                        color = Color.White
                    )
                    Text(stringResource(R.string.home_week_unit), style = BodySmall, color = Color.White.copy(alpha = 0.85f))
                    Text(stringResource(R.string.loc_homesections_gun, day), style = Caption, color = FuchsiaWash)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                pregnancy.trimester?.let {
                    Text(
                        localized("loc_homesections_trimester", it), style = BadgeLabel,
                        color = DeepFuchsia,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    if (comparison != null) localized("loc_homesections_bebegin_kadar_buyudu", comparison) else localized("loc_homesections_bu_haftanin_olcusu_henuz_yok"), style = SectionTitle,
                    color = Color.White,
                )
                Text(
                    localized("loc_homesections_tahmini_dogum", formatIsoDateTr(pregnancy.dueDate)), style = BodySmall,
                    color = Color.White.copy(alpha = 0.86f)
                )
                pregnancy.daysRemaining?.let { days ->
                    Text(
                        if (days >= 0) localized("loc_homesections_gun_kaldi", days) else localized("loc_homesections_tahmini_dogum_tarihi_gecti"), style = BodySmall,
                        color = FuchsiaWash,
                    )
                }
            }
        }
        if (length != null || weight != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                length?.let { Text(it, style = BodySmall, color = Color.White) }
                weight?.let { Text(it, style = BodySmall, color = Color.White) }
            }
            Text(
                stringResource(R.string.average_likeness_not_medical_measurement), style = Caption,
                color = Color.White.copy(alpha = 0.75f),
            )
        }
        if (month != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                (1..9).forEach { index ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(if (index == month) 10.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == month) Color.White else Color.White.copy(
                                        alpha = 0.35f
                                    )
                                ),
                        )
                        if (index == month || index == month - 1 || index == month + 1) {
                            Text(
                                localized("loc_homesections_ay", index), style = Caption,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeDevelopment(
    week: Int?,
    growthOpen: Boolean,
    comparison: String?,
    note: String?,
    article: WeekContent?,
    onOpenWeek: () -> Unit,
) {
    val copyBabysDevelopment = stringResource(R.string.babys_development)
    val copyWeekByWeek1 = stringResource(R.string.week_by_week)
    val copyPregnancyDevelopmentTurnedOff2 = stringResource(R.string.pregnancy_development_turned_off)
    val copyCommonWeek3 = stringResource(R.string.common_week)
    val copyWeek4 = stringResource(R.string.week)
    val copyThereNoPublishedDevelopmentNote5 = stringResource(R.string.there_no_published_development_note)
    val copyDevelopmentDiffersPersonPersonNoteNot6 = stringResource(R.string.development_differs_person_person_note_not)
    val copyReadDevelopmentNote7 = stringResource(R.string.read_development_note)
    SectionCard {
        SectionTitle(copyBabysDevelopment, copyWeekByWeek1, onOpenWeek)
        if (!growthOpen) {
            Text(copyPregnancyDevelopmentTurnedOff2, style = Body, color = MutedInk)
            return@SectionCard
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val art = week?.let { weekBabyDrawable(it) }
            if (art != null) {
                Image(
                    painterResource(art),
                    contentDescription = localized("loc_homelayout_hafta_gelisim_cizimi", week),
                    modifier = Modifier.size(72.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(FuchsiaWash),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        comparison ?: copyCommonWeek3, style = BadgeLabel,
                        color = DeepFuchsia
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    copyWeek4, style = BadgeLabel,
                    color = Fuchsia
                )
                Text(
                    article?.babyDevelopment?.ifBlank { null } ?: note
                    ?: copyThereNoPublishedDevelopmentNote5, style = Body,
                    color = Ink,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            copyDevelopmentDiffersPersonPersonNoteNot6, style = Caption,
            color = MutedInk,
        )
        if (!article?.notes.isNullOrBlank()) {
            Text(article?.notes.orEmpty(), style = BodySmall, color = MutedInk)
        }
        Text(
            copyReadDevelopmentNote7,
            color = DeepFuchsia,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clickable(onClick = onOpenWeek)
                .semantics { role = Role.Button },
        )
    }
}

@Composable
fun HomeTodaySpirit(
    onOpen: () -> Unit,
    onDaily: () -> Unit,
    onPrayers: () -> Unit,
    onWeek: () -> Unit,
) {
    SpiritualJourneyCard(
        onClick = onOpen,
        onDailyReadingsClick = onDaily,
        onPrayersClick = onPrayers,
        onPersonalContentClick = onWeek,
    )
}

@Composable
fun HomeRituals(rituals: List<ReminderPlan>, onOpen: () -> Unit) {
    val copyRitualsToday = stringResource(R.string.rituals_today)
    val copyCommonEdit1 = stringResource(R.string.common_edit)
    val copyThereNoReminderWaterWalkCare2 = stringResource(R.string.there_no_reminder_water_walk_care)
    val copyCommonAdd3 = stringResource(R.string.common_add)
    SectionCard {
        SectionTitle(copyRitualsToday, copyCommonEdit1, onOpen)
        if (rituals.isEmpty()) {
            Text(copyThereNoReminderWaterWalkCare2, style = Body, color = MutedInk)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rituals.take(3).forEach { plan ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(FuchsiaWash)
                            .clickable(onClick = onOpen)
                            .padding(12.dp)
                            .semantics { role = Role.Button },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            plan.title, style = CardTitle,
                            color = Ink,
                            maxLines = 2
                        )
                        Text(reminderTypeLabel(plan.type), style = Caption, color = MutedInk)
                        Text(plan.time, style = Caption, color = DeepFuchsia)
                    }
                }
            }
        }
        Text(
            copyCommonAdd3,
            color = DeepFuchsia,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clickable(onClick = onOpen)
                .semantics { role = Role.Button },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeFeeling(
    dash: HomeDash,
    onMood: (String) -> Unit,
    onNote: (String) -> Unit,
    onSave: () -> Unit,
    onJournal: () -> Unit
) {
    val copyHowFeeling = stringResource(R.string.how_feeling)
    val copyMemoryBook1 = stringResource(R.string.memory_book)
    val copyTodaysNoteWrittenMemoryBook2 = stringResource(R.string.todays_note_written_memory_book)
    val copyCommonSave3 = stringResource(R.string.common_save)
    SectionCard {
        SectionTitle(copyHowFeeling, copyMemoryBook1, onJournal)
        Text(copyTodaysNoteWrittenMemoryBook2, style = BodySmall, color = MutedInk)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            journalMoods.forEach { mood ->
                val selected = dash.mood == mood
                Text(
                    journalMoodLabel(mood) ?: mood, style = BadgeLabel,
                    color = if (selected) DeepFuchsia else MutedInk,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) FuchsiaWash else SurfaceWhite)
                        .clickable { onMood(mood) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .semantics { role = Role.Button },
                )
            }
        }
        OutlinedTextField(
            dash.note,
            onNote,
            Modifier.fillMaxWidth().aboveKeyboard(),
            label = { Text(stringResource(R.string.hospital_bag_note)) },
            minLines = 2,
        )
        dash.saved?.let { Text(it, style = BodySmall, color = Ink) }
        PrimaryButton(copyCommonSave3, enabled = !dash.saving, onClick = onSave)
    }
}

@Composable
fun HomeVisitCard(
    title: String,
    action: String,
    visit: HomeVisit?,
    empty: String,
    onOpen: () -> Unit
) {
    val today = LocalDate.now(ZoneId.of("Europe/Istanbul"))
    SectionCard {
        SectionTitle(title, action, onOpen)
        if (visit == null) {
            Text(empty, style = Body, color = MutedInk)
        } else {
            val remaining = daysUntil(today, visit.slot.date)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(FuchsiaWash)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        formatIsoDateTr(visit.slot.date), style = BadgeLabel,
                        color = DeepFuchsia
                    )
                    Text(visit.slot.time, style = BodySmall, color = Ink)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        visit.plan.title, style = CardTitle,
                        color = Ink
                    )
                    Text(reminderTypeLabel(visit.plan.type), style = BodySmall, color = MutedInk)
                    visit.plan.description?.let {
                        Text(
                            it, style = BodySmall,
                            color = MutedInk,
                            maxLines = 2
                        )
                    }
                    remaining?.let {
                        Text(
                            if (it == 0) localized("common_today") else localized("loc_homesections_gun_kaldi", it), style = BodySmall,
                            color = Fuchsia
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeTasks(tasks: List<HomeVisit>, onOpen: () -> Unit) {
    val copyWeeksTasks = stringResource(R.string.weeks_tasks)
    val copyCommonAll1 = stringResource(R.string.common_all)
    val copyNoTasksNextSevenDays2 = stringResource(R.string.no_tasks_next_seven_days)
    val copyAddNewTask3 = stringResource(R.string.add_new_task)
    SectionCard {
        SectionTitle(copyWeeksTasks, copyCommonAll1, onOpen)
        if (tasks.isEmpty()) {
            Text(copyNoTasksNextSevenDays2, style = Body, color = MutedInk)
        } else {
            tasks.forEach { task ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpen)
                        .padding(vertical = 6.dp)
                        .semantics { role = Role.Button },
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        task.plan.title, style = Body,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(task.slot.date, style = BodySmall, color = MutedInk)
                }
            }
        }
        Text(
            copyAddNewTask3,
            color = DeepFuchsia,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clickable(onClick = onOpen)
                .semantics { role = Role.Button },
        )
    }
}

@Composable
fun HomeArticles(
    readings: List<DailyItem>,
    item: DailyItem?,
    date: String?,
    spiritOpen: Boolean,
    onOpen: (String) -> Unit,
    onDaily: () -> Unit,
    onSpirit: () -> Unit,
) {
    val copyWritingsChosen = stringResource(R.string.writings_chosen)
    val copyCommonAll1 = stringResource(R.string.common_all)
    val copyThereNoPublishedWritingToday2 = stringResource(R.string.there_no_published_writing_today)
    val writings = readings.ifEmpty { listOfNotNull(item) }
    SectionCard {
        SectionTitle(copyWritingsChosen, copyCommonAll1, onDaily)
        if (writings.isEmpty()) {
            Text(copyThereNoPublishedWritingToday2, style = Body, color = MutedInk)
        } else {
            writings.forEach { writing ->
                ArticleRow(
                    dailyCategoryLabel(writing.category),
                    writing.title,
                    writing.summary.ifBlank { writing.body },
                    { onOpen(writing.id) },
                )
            }
        }
        if (spiritOpen) {
            ArticleRow(
                localized("spiritual_journey_label"),
                localized("loc_homesections_istege_bagli_okuma"),
                localized("loc_homesections_kutuphane_hafta_onerisiyle_acilir"),
                onSpirit
            )
        }
        date?.let { Text(formatIsoDateTr(it), style = Caption, color = MutedInk) }
    }
}

@Composable
private fun ArticleRow(kicker: String, title: String, body: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FuchsiaWash)
            .clickable(onClick = onClick)
            .padding(12.dp)
            .semantics { role = Role.Button },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(kicker, style = BadgeLabel, color = Fuchsia)
        Text(title, style = CardTitle, color = Ink)
        Text(
            body, style = BodySmall,
            color = MutedInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HomeCommunity(onForum: () -> Unit) {
    val copyCommunity = stringResource(R.string.community)
    val copyOpen1 = stringResource(R.string.open)
    val copyForumNicknamesReadingOpensGuestSession2 = stringResource(R.string.forum_nicknames_reading_opens_guest_session)
    SectionCard {
        SectionTitle(copyCommunity, copyOpen1, onForum)
        Text(
            copyForumNicknamesReadingOpensGuestSession2, style = Body,
            color = MutedInk
        )
    }
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SurfaceWhite)
            .border(1.dp, FuchsiaWash, CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = { content() },
    )
}

@Composable
private fun SectionTitle(title: String, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = SectionTitle, color = TextPrimary)
        Text(
            action, style = ButtonLabel,
            color = Fuchsia,
            modifier = Modifier
                .clickable(onClick = onAction)
                .semantics {
                    role = Role.Button
                    contentDescription = localized("loc_homesections__2", title, action)
                },
        )
    }
}
