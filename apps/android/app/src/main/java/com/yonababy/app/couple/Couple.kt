package com.yonababy.app.couple

import org.json.JSONObject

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

fun parseCoupleStatus(body: String): CoupleStatus {
    val json = JSONObject(body)
    val owned = json.optJSONObject("owned")
    val invitation = owned?.optJSONObject("invitation")
    val joined = json.optJSONObject("joined")
    return CoupleStatus(
        accountRequired = json.optBoolean("accountRequired"),
        ownedStatus = owned?.optString("status")?.ifBlank { null },
        invitedEmail = invitation?.optString("invitedEmail")?.ifBlank { null },
        invitationId = invitation?.optString("id")?.ifBlank { null },
        joined = joined != null,
        ownerName = joined?.optString("ownerName")?.ifBlank { null },
    )
}

fun parseCoupleInvite(body: String): CoupleInviteResult {
    val json = JSONObject(body)
    return CoupleInviteResult(
        invitationId = json.getString("invitationId"),
        token = json.getString("token"),
        delivery = json.optString("delivery"),
    )
}

fun parseCouplePreview(body: String): CouplePreview {
    val json = JSONObject(body)
    return CouplePreview(
        invitationId = json.getString("invitationId"),
        ownerName = json.optString("ownerName"),
        week = if (json.isNull("week")) null else json.optInt("week"),
        day = if (json.isNull("day")) null else json.optInt("day"),
        scope = json.optString("scope"),
    )
}

fun parseCoupleSpace(body: String): CoupleSpace {
    val json = JSONObject(body)
    val pregnancy = json.optJSONObject("pregnancy")
    val daily = json.optJSONObject("daily")
    return CoupleSpace(
        role = json.optString("role"),
        week = if (pregnancy == null || pregnancy.isNull("week")) null else pregnancy.optInt("week"),
        day = if (pregnancy == null || pregnancy.isNull("day")) null else pregnancy.optInt("day"),
        dueDate = pregnancy?.optString("dueDate")?.ifBlank { null },
        dailyTitle = daily?.optString("title")?.ifBlank { null },
        journal = notes(json.optJSONArray("journal"), "displayTitle", "body"),
        memories = notes(json.optJSONArray("memories"), "displayTitle", "body"),
        reminders = notes(json.optJSONArray("reminders"), "title", "description"),
    )
}

private fun notes(array: org.json.JSONArray?, titleKey: String, bodyKey: String): List<CoupleNote> {
    if (array == null) {
        return emptyList()
    }
    return List(array.length()) { index ->
        val row = array.getJSONObject(index)
        CoupleNote(
            id = row.optString("id"),
            title = row.optString(titleKey),
            body = row.optString(bodyKey),
            createdByUserId = row.optString("createdByUserId"),
        )
    }
}
