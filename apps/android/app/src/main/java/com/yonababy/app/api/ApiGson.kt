package com.yonababy.app.api

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import java.lang.reflect.Type

val apiGson: Gson = GsonBuilder()
    .serializeNulls()
    .registerTypeAdapter(ForumReportBody::class.java, ForumReportSerializer())
    .create()

private class ForumReportSerializer : JsonSerializer<ForumReportBody> {
    override fun serialize(src: ForumReportBody, typeOfSrc: Type, context: JsonSerializationContext): JsonElement {
        val values = linkedMapOf<String, Any>(
            "targetType" to src.targetType,
            "targetId" to src.targetId,
            "reason" to src.reason,
        )
        val note = src.note
        if (!note.isNullOrBlank()) {
            values["note"] = note
        }
        return context.serialize(values)
    }
}
