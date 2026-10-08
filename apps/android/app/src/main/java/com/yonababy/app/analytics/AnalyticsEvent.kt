package com.yonababy.app.analytics

sealed class AnalyticsEvent(
    val name: String,
    val params: Map<String, String> = emptyMap(),
) {
    data object OnboardingStarted : AnalyticsEvent("onboarding_started")
    data object OnboardingCompleted : AnalyticsEvent("onboarding_completed")
    data object GuestContinued : AnalyticsEvent("guest_continued")
    data object SignUpStarted : AnalyticsEvent("sign_up_started")
    data object LoginCompleted : AnalyticsEvent("login_completed")
    data object HomeViewed : AnalyticsEvent("home_viewed")
    data object DailyContentViewed : AnalyticsEvent("daily_content_viewed")
    data object SpiritualJourneyOpened : AnalyticsEvent("spiritual_journey_opened")
    data object DhikrSessionStarted : AnalyticsEvent("dhikr_session_started")
    data object DhikrSessionCompleted : AnalyticsEvent("dhikr_session_completed")
    data object CommunityOpened : AnalyticsEvent("community_opened")
    data object ForumCategorySelected : AnalyticsEvent("forum_category_selected")
    data object ForumTopicCreated : AnalyticsEvent("forum_topic_created")
    data object ForumReplyCreated : AnalyticsEvent("forum_reply_created")
    data object PregnancyWeekViewed : AnalyticsEvent("pregnancy_week_viewed")
    data object ContentFavorited : AnalyticsEvent("content_favorited", mapOf("feature" to "spirit"))

    data class SignUpCompleted(val method: String) : AnalyticsEvent(
        "sign_up_completed",
        mapOf("method" to method),
    )

    data class PregnancySetupCompleted(val source: String) : AnalyticsEvent(
        "pregnancy_setup_completed",
        mapOf("date_source" to source),
    )

    data class JournalEntryCreated(val entryType: String) : AnalyticsEvent(
        "journal_entry_created",
        journalTypeParam(entryType),
    )

    data class SearchPerformed(val source: String) : AnalyticsEvent(
        "search_performed",
        mapOf("source" to source),
    )

    data class NotificationOpened(val target: String) : AnalyticsEvent(
        "notification_opened",
        mapOf("target" to target),
    )

    data class FlowFailed(val flow: String, val reason: String) : AnalyticsEvent(
        "flow_failed",
        mapOf("flow" to flow, "reason" to reason),
    )

    data object PremiumScreenViewed : AnalyticsEvent("premium_screen_viewed")
    data object SubscriptionStarted : AnalyticsEvent("subscription_started")
    data object SubscriptionCompleted : AnalyticsEvent("subscription_completed")
}

fun journalTypeParam(entryType: String): Map<String, String> {
    return if (entryType == "note" || entryType == "letter" || entryType == "feeling") {
        mapOf("entry_type" to entryType)
    } else {
        emptyMap()
    }
}

fun pregnancyDateSource(kind: String): String? = when (kind) {
    "lastPeriod" -> "last_period"
    "due" -> "due"
    else -> null
}

fun analyticsReason(status: Int?): String = when (status) {
    null -> "offline"
    401 -> "unauthorized"
    403 -> "forbidden"
    404 -> "not_found"
    409 -> "conflict"
    429 -> "rate_limited"
    400, 422 -> "validation"
    in 500..599 -> "server"
    else -> "unknown"
}

fun accountKind(role: String): String? = when {
    role == "guest" -> "guest"
    role.isBlank() -> null
    else -> "member"
}
