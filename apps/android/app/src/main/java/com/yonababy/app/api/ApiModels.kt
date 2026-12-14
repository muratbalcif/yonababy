package com.yonababy.app.api

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.babyname.model.BabyNameCard
import com.yonababy.app.feature.babyname.model.BabyNamePage
import com.yonababy.app.feature.babyname.model.BabyTrait
import com.yonababy.app.feature.couple.model.CoupleInviteResult
import com.yonababy.app.feature.couple.model.CoupleNote
import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.DailyNotificationPref
import com.yonababy.app.feature.daily.model.DailyPage
import com.yonababy.app.feature.daily.model.DailySource
import com.yonababy.app.feature.daily.model.dailyItemOrNull
import com.yonababy.app.feature.forum.model.ForumCatalog
import com.yonababy.app.feature.forum.model.ForumPrompt
import com.yonababy.app.feature.forum.model.ForumCategory
import com.yonababy.app.feature.forum.model.ForumLikeResult
import com.yonababy.app.feature.forum.model.ForumReply
import com.yonababy.app.feature.forum.model.ForumReplyPage
import com.yonababy.app.feature.forum.model.ForumSelf
import com.yonababy.app.feature.forum.model.ForumTopic
import com.yonababy.app.feature.forum.model.ForumTopicDetail
import com.yonababy.app.feature.forum.model.ForumTopicPage
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.JournalPage
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.spirit.model.QuranVerse
import com.yonababy.app.feature.spirit.model.RelatedHadith
import com.yonababy.app.feature.spirit.model.SpiritCatalog
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritSource
import com.yonababy.app.feature.spirit.model.SpiritTheme
import com.yonababy.app.feature.spirit.model.spiritItemOrNull
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.feature.pregnancy.model.WeekSizeView
import com.yonababy.app.feature.pregnancy.model.WeekSource
import com.yonababy.app.feature.pregnancy.model.optionalWeightGrams
import com.yonababy.app.feature.pregnancy.model.sourcedNote

data class AuthUserWire(val id: String? = null, val displayName: String? = null, val status: String? = null)
data class AuthTokensWire(val accessToken: String? = null, val refreshToken: String? = null)
data class AuthWire(val user: AuthUserWire? = null, val tokens: AuthTokensWire? = null)

data class DeletionWire(val status: String? = null, val requestedAt: String? = null)

data class UserWire(
    val id: String? = null,
    val email: String? = null,
    val displayName: String? = null,
    val status: String? = null,
    val emailVerified: Boolean? = null,
    val hasPassword: Boolean? = null,
    val hasGoogle: Boolean? = null,
    val deletionRequest: DeletionWire? = null,
)

data class PreferencesWire(
    val growth: Boolean? = null,
    val spirit: Boolean? = null,
    val care: Boolean? = null,
    val journal: Boolean? = null,
    val spiritTheme: String? = null,
)

data class PregnancyWire(
    val startDate: String? = null,
    val dueDate: String? = null,
    val week: Int? = null,
    val day: Int? = null,
    val message: String? = null,
    val totalDays: Int? = null,
    val daysRemaining: Int? = null,
    val trimester: Int? = null,
    val babyName: String? = null,
    val status: String? = null,
    val birthDate: String? = null,
)

data class BabyTraitWire(val key: String? = null, val name: String? = null)
data class BabyTraitListWire(val items: List<BabyTraitWire>? = null)
data class BabyNameItemWire(
    val id: String? = null,
    val name: String? = null,
    val gender: String? = null,
    val origin: String? = null,
    val meaning: String? = null,
    val traitNames: List<String>? = null,
    val favorited: Boolean? = null,
)
data class BabyNamePageWire(
    val items: List<BabyNameItemWire>? = null,
    val nextCursor: String? = null,
    val hasMore: Boolean? = null,
)

data class SourceWire(val title: String? = null, val url: String? = null, val organization: String? = null)
data class MeasureWire(val value: Double? = null, val unit: String? = null, val measurementType: String? = null)
data class NamedWire(val name: String? = null)

data class WeekNoteWire(
    val week: Int? = null,
    val title: String? = null,
    val summary: String? = null,
    val babyDevelopment: String? = null,
    val motherChanges: String? = null,
    val notes: String? = null,
    val sources: List<SourceWire>? = null,
)

data class WeekSizeWire(
    val comparisonName: String? = null,
    val length: MeasureWire? = null,
    val weight: MeasureWire? = null,
    val imageKey: String? = null,
    val source: NamedWire? = null,
)

data class WeekWire(
    val week: Int? = null,
    val currentWeek: Int? = null,
    val timing: String? = null,
    val content: WeekNoteWire? = null,
    val size: WeekSizeWire? = null,
)

data class DailyItemWire(
    val id: String? = null,
    val title: String? = null,
    val summary: String? = null,
    val body: String? = null,
    val category: String? = null,
    val date: String? = null,
    val sources: List<SourceWire>? = null,
)

data class DailyPageWire(
    val date: String? = null,
    val item: DailyItemWire? = null,
    val readings: List<DailyItemWire>? = null,
)
data class NotificationWire(
    val enabled: Boolean? = null,
    val time: String? = null,
    val pushEnabled: Boolean? = null,
    val types: Map<String, Boolean>? = null,
)

data class InboxItemWire(
    val id: String? = null,
    val type: String? = null,
    val title: String? = null,
    val body: String? = null,
    val deepLink: String? = null,
    val isRead: Boolean? = null,
    val createdAt: String? = null,
)

data class InboxWire(val items: List<InboxItemWire>? = null)

data class UnreadWire(val count: Int? = null)
data class DeviceWire(val id: String? = null)

data class ReadAllWire(val count: Int? = null)
data class CategoriesWire(val categories: Map<String, Any?>? = null)

data class QuranVerseWire(
    val verseKey: String? = null,
    val chapterNumber: Int? = null,
    val verseNumber: Int? = null,
    val chapterName: String? = null,
    val arabicText: String? = null,
    val translationText: String? = null,
    val translationName: String? = null,
    val source: String? = null,
)

data class RelatedHadithWire(
    val id: String? = null,
    val title: String? = null,
    val collection: String? = null,
    val hadithNumber: String? = null,
)

data class SpiritItemWire(
    val id: String? = null,
    val type: String? = null,
    val title: String? = null,
    val summary: String? = null,
    val body: String? = null,
    val sources: List<SourceWire>? = null,
    val arabicText: String? = null,
    val transliteration: String? = null,
    val mealSource: String? = null,
    val surahName: String? = null,
    val surahNumber: Int? = null,
    val ayahNumber: Int? = null,
    val theme: String? = null,
    val weekStart: Int? = null,
    val weekEnd: Int? = null,
    val quranVerse: QuranVerseWire? = null,
    val relatedHadiths: List<RelatedHadithWire>? = null,
    val purpose: String? = null,
)

data class SpiritThemeWire(
    val slug: String? = null,
    val label: String? = null,
    val kind: String? = null,
)

data class SpiritThemesWire(val items: List<SpiritThemeWire>? = null)

data class SpiritCatalogWire(val items: List<SpiritItemWire>? = null, val daily: SpiritItemWire? = null)

data class SpiritRefreshWire(val item: SpiritItemWire? = null)

data class SpiritJourneyWire(
    val date: String? = null,
    val week: Int? = null,
    val intention: SpiritItemWire? = null,
    val prayer: SpiritItemWire? = null,
    val reading: SpiritItemWire? = null,
    val reflection: SpiritItemWire? = null,
    val dhikr: SpiritItemWire? = null,
    val babyPrompt: SpiritItemWire? = null,
    val babyNote: String? = null,
)
data class SpiritListWire(val items: List<SpiritItemWire>? = null)

data class JournalEntryWire(
    val id: String? = null,
    val title: String? = null,
    val displayTitle: String? = null,
    val body: String? = null,
    val preview: String? = null,
    val entryDate: String? = null,
    val pregnancyWeek: Int? = null,
    val pregnancyDay: Int? = null,
    val mood: String? = null,
    val entryType: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

data class JournalPageWire(val items: List<JournalEntryWire>? = null, val page: Int? = null, val hasMore: Boolean? = null)

data class ReminderWire(
    val id: String? = null,
    val title: String? = null,
    val description: String? = null,
    val type: String? = null,
    val time: String? = null,
    val recurrenceType: String? = null,
    val recurrenceDays: List<Int>? = null,
    val onceDate: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val isEnabled: Boolean? = null,
)

data class ReminderListWire(val items: List<ReminderWire>? = null)

data class CoupleInvitationWire(val id: String? = null, val invitedEmail: String? = null)
data class CoupleOwnedWire(val status: String? = null, val invitation: CoupleInvitationWire? = null)
data class CoupleJoinedWire(val ownerName: String? = null)

data class CoupleStatusWire(
    val accountRequired: Boolean? = null,
    val owned: CoupleOwnedWire? = null,
    val joined: CoupleJoinedWire? = null,
)

data class CoupleInviteWire(val invitationId: String? = null, val token: String? = null, val delivery: String? = null)

data class CouplePreviewWire(
    val invitationId: String? = null,
    val ownerName: String? = null,
    val week: Int? = null,
    val day: Int? = null,
    val scope: String? = null,
)

data class CouplePregnancyWire(val week: Int? = null, val day: Int? = null, val dueDate: String? = null)
data class CoupleDailyWire(val title: String? = null)

data class CoupleNoteWire(
    val id: String? = null,
    val displayTitle: String? = null,
    val body: String? = null,
    val title: String? = null,
    val description: String? = null,
    val createdByUserId: String? = null,
)

data class CoupleSpaceWire(
    val role: String? = null,
    val pregnancy: CouplePregnancyWire? = null,
    val daily: CoupleDailyWire? = null,
    val journal: List<CoupleNoteWire>? = null,
    val memories: List<CoupleNoteWire>? = null,
    val reminders: List<CoupleNoteWire>? = null,
)

data class ForumRefWire(val id: String? = null, val name: String? = null, val nickname: String? = null, val editorial: Boolean? = null)

data class ForumCategoryWire(
    val id: String? = null,
    val name: String? = null,
    val description: String? = null,
    val topicCount: Int? = null,
)

data class ForumCatalogWire(val notice: String? = null, val categories: List<ForumCategoryWire>? = null)

data class ForumQuestionWire(
    val id: String? = null,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val question: String? = null,
    val description: String? = null,
    val sortOrder: Int? = null,
    val isFeatured: Boolean? = null,
)

data class ForumQuestionListWire(val items: List<ForumQuestionWire>? = null)

data class ForumDailyQuestionWire(
    val date: String? = null,
    val assigned: Boolean? = null,
    val item: ForumQuestionWire? = null,
)

data class ForumTopicWire(
    val id: String? = null,
    val title: String? = null,
    val preview: String? = null,
    val body: String? = null,
    val status: String? = null,
    val category: ForumRefWire? = null,
    val author: ForumRefWire? = null,
    val replyCount: Int? = null,
    val likeCount: Int? = null,
    val liked: Boolean? = null,
    val pinned: Boolean? = null,
    val resolved: Boolean? = null,
    val followed: Boolean? = null,
    val unread: Boolean? = null,
    val lastActivityAt: String? = null,
    val createdAt: String? = null,
)

data class ForumReplyWire(
    val id: String? = null,
    val topicId: String? = null,
    val parentReplyId: String? = null,
    val targetNickname: String? = null,
    val body: String? = null,
    val status: String? = null,
    val author: ForumRefWire? = null,
    val likeCount: Int? = null,
    val liked: Boolean? = null,
    val replyCount: Int? = null,
    val topicTitle: String? = null,
    val read: Boolean? = null,
    val createdAt: String? = null,
)

data class ForumTopicPageWire(val items: List<ForumTopicWire>? = null, val page: Int? = null, val hasMore: Boolean? = null)

data class ForumTopicDetailWire(
    val notice: String? = null,
    val topic: ForumTopicWire? = null,
    val replies: List<ForumReplyWire>? = null,
    val page: Int? = null,
    val hasMore: Boolean? = null,
    val focus: ForumReplyWire? = null,
)

data class ForumReplyPageWire(val items: List<ForumReplyWire>? = null, val page: Int? = null, val hasMore: Boolean? = null)
data class ForumLikeWire(val liked: Boolean? = null, val likeCount: Int? = null)
data class ForumFollowWire(val following: Boolean? = null)

data class ForumActivitySummaryWire(
    val nickname: String? = null,
    val topicCount: Int? = null,
    val replyCount: Int? = null,
    val unreadReplyCount: Int? = null,
)

data class ForumSelfWire(
    val nickname: String? = null,
    val topics: List<ForumTopicWire>? = null,
    val replies: List<ForumReplyWire>? = null,
)

data class MessageWire(val message: String? = null)
data class MessageListWire(val message: List<String>? = null)

private fun missing(): Nothing = throw ApiException(null, localized("loc_networkcall_islem_tamamlanamadi"))

private fun String?.blankToNull(): String? = this?.ifBlank { null }

fun AuthWire.toSession(): AuthSession {
    val account = user ?: missing()
    val pair = tokens ?: missing()
    return AuthSession(
        userId = account.id ?: missing(),
        displayName = account.displayName.blankToNull(),
        status = account.status ?: missing(),
        accessToken = pair.accessToken ?: missing(),
        refreshToken = pair.refreshToken ?: missing(),
    )
}

fun UserWire.toGlance(): UserGlance {
    return UserGlance(
        userId = id.orEmpty(),
        email = email.blankToNull(),
        displayName = displayName.blankToNull(),
        status = status.orEmpty(),
        emailVerified = emailVerified,
        hasPassword = hasPassword == true,
        hasGoogle = hasGoogle == true,
        deletion = deletionRequest?.let { DeletionGlance(it.status.orEmpty(), it.requestedAt.orEmpty()) },
    )
}

fun DeletionWire.toGlance() = DeletionGlance(status.orEmpty(), requestedAt.orEmpty())

fun PreferencesWire.toPreferences() = ContentPreferences(
    growth = growth ?: true,
    spirit = spirit ?: true,
    care = care ?: true,
    journal = journal ?: false,
    spiritTheme = spiritTheme.blankToNull(),
)

fun PregnancyWire.toSnapshot(): PregnancySnapshot {
    val born = status == "born"
    return PregnancySnapshot(
        startDate = startDate ?: missing(),
        dueDate = dueDate ?: missing(),
        week = if (born) null else week,
        day = if (born) null else day,
        message = message.blankToNull(),
        totalDays = if (born) null else totalDays,
        daysRemaining = if (born) null else daysRemaining,
        trimester = if (born) null else trimester,
        babyName = babyName.blankToNull(),
        status = if (born) "born" else "active",
        birthDate = birthDate.blankToNull(),
    )
}

fun WeekWire.toPayload(requestedWeek: Int): WeekPayload {
    val number = week ?: missing()
    if (number != requestedWeek) {
        throw ApiException(null, localized("loc_apimodels_gelisim_notu_alinamadi"))
    }
    val note = content?.let { item ->
        val noteWeek = item.week ?: requestedWeek
        if (noteWeek != requestedWeek) {
            throw ApiException(200, localized("loc_apimodels_gelisim_notu_alinamadi"))
        }
        sourcedNote(
            title = item.title.orEmpty(),
            summary = item.summary.orEmpty(),
            babyDevelopment = item.babyDevelopment.orEmpty(),
            motherChanges = item.motherChanges.orEmpty(),
            notes = item.notes.orEmpty(),
            sources = item.sources.orEmpty().map { it.toWeekSource() },
        )
    }
    return WeekPayload(
        week = number,
        currentWeek = currentWeek,
        timing = timing.blankToNull() ?: "unknown",
        content = note,
        size = size?.toView(),
    )
}

private fun WeekSizeWire.toView(): WeekSizeView? {
    val name = comparisonName?.trim().orEmpty()
    val measure = length ?: return null
    val value = measure.value ?: Double.NaN
    val measurement = measure.measurementType.orEmpty()
    if (name.isEmpty() || measure.unit != "cm" || value.isNaN() || value <= 0.0) {
        return null
    }
    if (measurement != "crown_rump" && measurement != "crown_heel") {
        return null
    }
    val sourceName = source?.name?.trim().orEmpty()
    if (sourceName.isEmpty()) {
        return null
    }
    return WeekSizeView(
        comparisonName = name,
        lengthCm = value,
        measurementType = measurement,
        weightGrams = optionalWeightGrams(weight?.unit.orEmpty(), weight?.value ?: Double.NaN),
        imageKey = imageKey.blankToNull(),
        sourceName = sourceName,
    )
}

fun DailyPageWire.toPage() = DailyPage(
    date.orEmpty(),
    item?.toItem(),
    readings.orEmpty().mapNotNull { it.toItem() },
)

fun DailyItemWire.toItem(): DailyItem? = dailyItemOrNull(
    id.orEmpty(),
    title.orEmpty(),
    summary.orEmpty(),
    body.orEmpty(),
    category.orEmpty(),
    date.orEmpty(),
    sources.orEmpty().map { DailySource(it.title.orEmpty(), it.url.blankToNull(), it.organization.blankToNull()) },
)

fun NotificationWire.toPref() = DailyNotificationPref(enabled != false, time.blankToNull())

fun CategoriesWire.toMap(): Map<String, Boolean> {
    return linkedMapOf<String, Boolean>().apply {
        categories.orEmpty().forEach { (key, value) -> put(key, value as? Boolean ?: true) }
    }
}

fun SpiritCatalogWire.toCatalog() = SpiritCatalog(items.orEmpty().mapNotNull { it.toItem() }, daily?.toItem())

fun SpiritRefreshWire.toRefreshedItem(): SpiritItem? = item?.toItem()

fun SpiritJourneyWire.toJourney(): SpiritJourney {
    val prompt = babyPrompt?.toItem()?.body?.ifBlank { null } ?: localized("what_want_tell_today")
    return SpiritJourney(
        date.orEmpty(),
        week,
        intention?.toItem(),
        prayer?.toItem(),
        reading?.toItem(),
        reflection?.toItem(),
        dhikr?.toItem(),
        prompt,
        babyNote.blankToNull(),
    )
}

fun SpiritListWire.toItems() = items.orEmpty().mapNotNull { it.toItem() }

fun SpiritItemWire.toSpiritItem(): SpiritItem? = toItem()

private fun SpiritItemWire.toItem(): SpiritItem? = spiritItemOrNull(
    id.orEmpty(),
    type.orEmpty(),
    title.orEmpty(),
    summary.orEmpty(),
    body.orEmpty(),
    sources.orEmpty().map { SpiritSource(it.title.orEmpty(), it.url.blankToNull(), it.organization.blankToNull()) },
    arabicText.orEmpty(),
    transliteration.orEmpty(),
    mealSource.orEmpty(),
    surahName.orEmpty(),
    surahNumber,
    ayahNumber,
    theme.orEmpty(),
    weekStart,
    weekEnd,
    quranVerse.toVerse(),
    relatedHadiths.orEmpty().mapNotNull { wire ->
        val id = wire.id?.trim().orEmpty()
        val title = wire.title?.trim().orEmpty()
        if (id.isEmpty() || title.isEmpty()) null else RelatedHadith(id, title, wire.collection.orEmpty(), wire.hadithNumber.orEmpty())
    },
    purpose.orEmpty(),
)

private fun QuranVerseWire?.toVerse(): QuranVerse? {
    val verse = this ?: return null
    val key = verse.verseKey?.trim().orEmpty()
    val arabic = verse.arabicText?.trim().orEmpty()
    val translation = verse.translationText?.trim().orEmpty()
    val chapter = verse.chapterNumber
    val number = verse.verseNumber
    if (key.isEmpty() || arabic.isEmpty() || translation.isEmpty() || chapter == null || number == null || chapter < 1 || number < 1) {
        return null
    }
    return QuranVerse(
        key,
        chapter,
        number,
        verse.chapterName?.trim().orEmpty(),
        arabic,
        translation,
        verse.translationName?.trim().orEmpty(),
        verse.source?.trim().orEmpty().ifEmpty { "quran-foundation" },
    )
}

fun SpiritThemesWire.toThemes() = items.orEmpty().mapNotNull { wire ->
    val slug = wire.slug?.trim().orEmpty()
    val label = wire.label?.trim().orEmpty()
    if (slug.isEmpty() || label.isEmpty()) null else SpiritTheme(slug, label, wire.kind?.trim().orEmpty())
}

fun JournalPageWire.toPage() = JournalPage(items.orEmpty().map { it.toEntry() }, page ?: 1, hasMore == true)

fun JournalEntryWire.toEntry(): JournalEntry {
    return JournalEntry(
        id = id ?: missing(),
        title = title.blankToNull(),
        displayTitle = displayTitle.orEmpty(),
        body = body.orEmpty(),
        preview = preview.orEmpty(),
        entryDate = entryDate.orEmpty(),
        pregnancyWeek = pregnancyWeek,
        pregnancyDay = pregnancyDay,
        mood = mood.blankToNull(),
        entryType = entryType.blankToNull() ?: "note",
        createdAt = createdAt.orEmpty(),
        updatedAt = updatedAt.orEmpty(),
    )
}

fun ReminderListWire.toPlans() = items.orEmpty().map { it.toPlan() }

fun ReminderWire.toPlan(): ReminderPlan {
    return ReminderPlan(
        id = id ?: missing(),
        title = title.orEmpty(),
        description = description.blankToNull(),
        type = type.blankToNull() ?: "custom",
        time = time.orEmpty(),
        recurrenceType = recurrenceType.blankToNull() ?: "once",
        recurrenceDays = recurrenceDays.orEmpty(),
        onceDate = onceDate.blankToNull(),
        startDate = startDate.blankToNull(),
        endDate = endDate.blankToNull(),
        isEnabled = isEnabled ?: true,
    )
}

fun CoupleStatusWire.toStatus(): CoupleStatus {
    return CoupleStatus(
        accountRequired = accountRequired == true,
        ownedStatus = owned?.status.blankToNull(),
        invitedEmail = owned?.invitation?.invitedEmail.blankToNull(),
        invitationId = owned?.invitation?.id.blankToNull(),
        joined = joined != null,
        ownerName = joined?.ownerName.blankToNull(),
    )
}

fun CoupleInviteWire.toResult(): CoupleInviteResult {
    return CoupleInviteResult(invitationId ?: missing(), token.orEmpty(), delivery.orEmpty())
}

fun CouplePreviewWire.toPreview(): CouplePreview {
    return CouplePreview(invitationId ?: missing(), ownerName.orEmpty(), week, day, scope.orEmpty())
}

fun CoupleSpaceWire.toSpace(): CoupleSpace {
    return CoupleSpace(
        role = role.orEmpty(),
        week = pregnancy?.week,
        day = pregnancy?.day,
        dueDate = pregnancy?.dueDate.blankToNull(),
        dailyTitle = daily?.title.blankToNull(),
        journal = journal.orEmpty().map { it.toNote(it.displayTitle, it.body) },
        memories = memories.orEmpty().map { it.toNote(it.displayTitle, it.body) },
        reminders = reminders.orEmpty().map { it.toNote(it.title, it.description) },
    )
}

private fun CoupleNoteWire.toNote(title: String?, body: String?) = CoupleNote(
    id.orEmpty(),
    title.orEmpty(),
    body.orEmpty(),
    createdByUserId.orEmpty(),
)

fun ForumQuestionWire.toPrompt(): ForumPrompt? {
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    val question = question?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return ForumPrompt(
        id = id,
        categoryId = categoryId.orEmpty(),
        categoryName = categoryName.orEmpty(),
        question = question,
        description = description.blankToNull(),
        sortOrder = sortOrder ?: 0,
    )
}

fun ForumCatalogWire.toCatalog() = ForumCatalog(
    notice.blankToNull(),
    categories.orEmpty().map {
        ForumCategory(it.id.orEmpty(), it.name.orEmpty(), it.description.blankToNull(), it.topicCount ?: 0)
    },
)

fun ForumTopicPageWire.toPage() = ForumTopicPage(items.orEmpty().map { it.toTopic() }, page ?: 1, hasMore == true)

fun ForumTopicDetailWire.toDetail(): ForumTopicDetail {
    return ForumTopicDetail(
        notice = notice.blankToNull(),
        topic = topic?.toTopic() ?: missing(),
        replies = replies.orEmpty().map { it.toReply() },
        page = page ?: 1,
        hasMore = hasMore == true,
        focus = focus?.toReply(),
    )
}

fun ForumReplyPageWire.toPage() = ForumReplyPage(items.orEmpty().map { it.toReply() }, page ?: 1, hasMore == true)

fun ForumTopicWire.toTopic() = ForumTopic(
    id = id.orEmpty(),
    title = title.orEmpty(),
    body = body.blankToNull(),
    preview = preview.blankToNull(),
    status = status.blankToNull() ?: "visible",
    categoryId = category?.id.orEmpty(),
    categoryName = category?.name.orEmpty(),
    nickname = author?.nickname.blankToNull() ?: localized("loc_apimodels_uye"),
    replyCount = replyCount ?: 0,
    likeCount = likeCount ?: 0,
    liked = liked == true,
    lastActivityAt = lastActivityAt.orEmpty(),
    createdAt = createdAt.orEmpty(),
    pinned = pinned == true,
    resolved = resolved == true,
    followed = followed == true,
    unread = unread == true,
    editorial = author?.editorial == true,
)

fun ForumReplyWire.toReply() = ForumReply(
    id = id.orEmpty(),
    topicId = topicId.orEmpty(),
    body = body.orEmpty(),
    status = status.blankToNull() ?: "visible",
    nickname = author?.nickname.blankToNull() ?: localized("loc_apimodels_uye"),
    likeCount = likeCount ?: 0,
    liked = liked == true,
    createdAt = createdAt.orEmpty(),
    parentReplyId = parentReplyId.blankToNull(),
    targetNickname = targetNickname.blankToNull(),
    replyCount = replyCount ?: 0,
    topicTitle = topicTitle.blankToNull(),
    read = read != false,
    editorial = author?.editorial == true,
)

fun ForumLikeWire.toResult() = ForumLikeResult(liked == true, likeCount ?: 0)

fun ForumActivitySummaryWire.toSummary() = com.yonababy.app.feature.forum.model.ForumActivitySummary(
    nickname.blankToNull(),
    topicCount ?: 0,
    replyCount ?: 0,
    unreadReplyCount ?: 0,
)

fun ForumSelfWire.toSelf() = ForumSelf(
    nickname.blankToNull(),
    topics.orEmpty().map { it.toTopic() },
    replies.orEmpty().map { it.toReply() },
)

private fun SourceWire.toWeekSource() = WeekSource(title.orEmpty(), url.blankToNull(), organization.blankToNull())

fun BabyTraitListWire.toTraits(): List<BabyTrait> =
    items.orEmpty().mapNotNull { row ->
        val key = row.key.blankToNull() ?: return@mapNotNull null
        val name = row.name.blankToNull() ?: return@mapNotNull null
        BabyTrait(key, name)
    }

fun BabyNamePageWire.toPage(): BabyNamePage = BabyNamePage(
    items.orEmpty().mapNotNull { row ->
        val id = row.id.blankToNull() ?: return@mapNotNull null
        val name = row.name.blankToNull() ?: return@mapNotNull null
        BabyNameCard(
            id = id,
            name = name,
            gender = row.gender.blankToNull(),
            origin = row.origin.blankToNull(),
            meaning = row.meaning.blankToNull(),
            traitNames = row.traitNames.orEmpty(),
            favorited = row.favorited == true,
        )
    },
    nextCursor.blankToNull(),
    hasMore == true,
)
