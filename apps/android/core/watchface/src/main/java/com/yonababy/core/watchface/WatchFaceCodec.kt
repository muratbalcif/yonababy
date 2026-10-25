package com.yonababy.core.watchface

import org.json.JSONObject

object WatchFaceCodec {
    fun encode(envelope: WatchEnvelope): String {
        val json = JSONObject()
        json.put("clear", envelope.clear)
        json.put("failed", envelope.failed)
        json.put("userId", envelope.userId)
        envelope.face?.let { json.put("face", faceJson(it)) }
        return json.toString()
    }

    fun decode(raw: String): WatchEnvelope? {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val face = json.optJSONObject("face")?.let { face(it) }
        return WatchEnvelope(
            clear = json.optBoolean("clear"),
            failed = json.optBoolean("failed"),
            userId = json.optString("userId"),
            face = face,
        )
    }

    fun encodeDisk(disk: WatchDisk): String {
        val json = JSONObject()
        json.put("failed", disk.failed)
        disk.face?.let { json.put("face", faceJson(it)) }
        return json.toString()
    }

    fun decodeDisk(raw: String): WatchDisk? {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        return WatchDisk(json.optJSONObject("face")?.let { face(it) }, json.optBoolean("failed"))
    }

    private fun faceJson(face: WatchFace): JSONObject {
        val json = JSONObject()
        json.put("userId", face.userId)
        json.put("accountStatus", face.accountStatus)
        face.week?.let { json.put("week", it) }
        face.day?.let { json.put("day", it) }
        face.weekLine?.let { json.put("weekLine", it) }
        face.dueLine?.let { json.put("dueLine", it) }
        face.daysRemaining?.let { json.put("daysRemaining", it) }
        json.put("development", face.development)
        json.put("developmentMissing", face.developmentMissing)
        json.put("dailyTitle", face.dailyTitle)
        json.put("dailySummary", face.dailySummary)
        json.put("dailyMissing", face.dailyMissing)
        json.put("syncedAt", face.syncedAt)
        json.put("syncedLabel", face.syncedLabel)
        if (face.pregnancyStatus.isNotBlank()) json.put("pregnancyStatus", face.pregnancyStatus)
        if (face.intention.isNotBlank()) json.put("intention", face.intention)
        if (face.prayer.isNotBlank()) json.put("prayer", face.prayer)
        if (face.verse.isNotBlank()) json.put("verse", face.verse)
        if (face.thought.isNotBlank()) json.put("thought", face.thought)
        if (face.spiritDay.isNotBlank()) json.put("spiritDay", face.spiritDay)
        if (face.length.isNotBlank()) json.put("length", face.length)
        if (face.weight.isNotBlank()) json.put("weight", face.weight)
        return json
    }

    private fun face(json: JSONObject): WatchFace = WatchFace(
        userId = json.optString("userId"),
        accountStatus = json.optString("accountStatus"),
        week = json.optionalInt("week"),
        day = json.optionalInt("day"),
        weekLine = json.optionalString("weekLine"),
        dueLine = json.optionalString("dueLine"),
        daysRemaining = json.optionalInt("daysRemaining"),
        development = json.optString("development"),
        developmentMissing = json.optBoolean("developmentMissing"),
        dailyTitle = json.optString("dailyTitle"),
        dailySummary = json.optString("dailySummary"),
        dailyMissing = json.optBoolean("dailyMissing"),
        syncedAt = json.optString("syncedAt"),
        syncedLabel = json.optString("syncedLabel"),
        pregnancyStatus = json.optString("pregnancyStatus"),
        intention = json.optString("intention"),
        prayer = json.optString("prayer"),
        verse = json.optString("verse"),
        thought = json.optString("thought"),
        spiritDay = json.optString("spiritDay"),
        length = json.optString("length"),
        weight = json.optString("weight"),
    )

    private fun JSONObject.optionalInt(key: String): Int? = if (has(key) && !isNull(key)) optInt(key) else null

    private fun JSONObject.optionalString(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).ifBlank { null } else null
}
