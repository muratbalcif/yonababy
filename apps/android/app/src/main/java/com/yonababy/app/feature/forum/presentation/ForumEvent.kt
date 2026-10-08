package com.yonababy.app.feature.forum.presentation

sealed interface ForumEvent {
    data object Refresh : ForumEvent
    data class OpenTopic(val id: String) : ForumEvent
    data class CreateTopic(val categoryId: String?, val title: String, val body: String) : ForumEvent
    data class CreateReply(val body: String, val guest: Boolean) : ForumEvent
    data class DeleteReply(val id: String) : ForumEvent
    data object DeleteTopic : ForumEvent
    data class Like(val type: String, val id: String, val guest: Boolean) : ForumEvent
    data class Report(val type: String, val id: String, val reason: String, val note: String, val guest: Boolean) : ForumEvent
}
