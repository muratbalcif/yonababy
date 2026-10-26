package com.yonababy.app.state

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.feature.auth.model.FieldErrors
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.ui.Route

data class UiState(
    val route: Route = Route.Loading,
    val busy: Boolean = false,
    val error: String? = null,
    val fields: FieldErrors = FieldErrors(),
    val userId: String = "",
    val role: String = "guest",
    val email: String? = null,
    val name: String = localized("loc_uistate_misafir"),
    val displayName: String? = null,
    val emailVerified: Boolean? = null,
    val hasPassword: Boolean = false,
    val hasGoogle: Boolean = false,
    val pregnancy: PregnancySnapshot? = null,
    val preferences: ContentPreferences = ContentPreferences(),
    val deletion: DeletionGlance? = null,
    val notice: String? = null,
    val draftEmail: String = "",
    val googlePending: Boolean = false,
    val homeNote: String? = null,
    val homeArticle: WeekContent? = null,
    val homeSizeLine: String? = null,
    val homeLength: String? = null,
    val homeWeight: String? = null,
    val homeComparison: String? = null,
    val week: WeekUi? = null,
    val dailyItem: DailyItem? = null,
    val dailyReadings: List<DailyItem> = emptyList(),
    val dailyFocus: DailyItem? = null,
    val dailyOrigin: Route? = null,
    val journalOrigin: Route? = null,
    val bagOrigin: Route? = null,
    val prenatalOrigin: Route? = null,
    val guideOrigin: Route? = null,
    val guideSlug: String? = null,
    val bagReturn: String? = null,
    val dailyMissing: Boolean = false,
    val dailyDate: String? = null,
    val dailyNotice: String? = null,
    val dailyNotify: Boolean = true,
    val dailyCategories: Map<String, Boolean> = emptyMap(),
    val dailyTime: String = "09:00",
    val confirmRelease: Boolean = false,
    val confirmClose: Boolean = false,
    val awaitingHome: Boolean = false,
    val setupComplete: Boolean = false,
    val weekEpoch: Int = 0,
)
