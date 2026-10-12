package com.yonababy.app.feature.couple.model

fun coupleSurface(accountRequired: Boolean, ownedStatus: String?, joined: Boolean): String = when {
    accountRequired -> "account"
    ownedStatus == "pending" -> "pending"
    ownedStatus == "active" || joined -> "linked"
    else -> "invite"
}

data class CoupleStatus(
    val accountRequired: Boolean,
    val ownedStatus: String?,
    val invitedEmail: String?,
    val invitationId: String?,
    val joined: Boolean,
    val ownerName: String?,
)

data class CouplePreview(
    val invitationId: String,
    val ownerName: String,
    val week: Int?,
    val day: Int?,
    val scope: String,
)

data class CoupleSpace(
    val role: String,
    val week: Int?,
    val day: Int?,
    val dueDate: String?,
    val dailyTitle: String?,
    val journal: List<CoupleNote>,
    val memories: List<CoupleNote>,
    val reminders: List<CoupleNote>,
)

data class CoupleNote(
    val id: String,
    val title: String,
    val body: String,
    val createdByUserId: String,
)

data class CoupleInviteResult(
    val invitationId: String,
    val token: String,
    val delivery: String,
)

data class CoupleReminderWrite(
    val title: String,
    val time: String,
    val recurrenceType: String,
    val onceDate: String,
    val type: String,
    val localNow: String,
)

