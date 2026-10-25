package com.yonababy.app.logging

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException

object GsonLogger {
    const val REDACTED = "***REDACTED***"

    private val secretKeys = setOf(
        "password",
        "currentpassword",
        "newpassword",
        "accesstoken",
        "refreshtoken",
        "authorization",
        "cookie",
        "setcookie",
        "xapikey",
        "xauthtoken",
        "fcmtoken",
        "secret",
        "apikey",
        "token",
        "idtoken",
        "devicetoken",
        "installationtoken",
        "email",
        "displayname",
        "userid",
        "startdate",
        "duedate",
        "babyname",
        "receipt",
        "transactionid",
        "purchasetoken",
    )

    private val personalPaths = listOf(
        "/api/v1/auth",
        "/api/v1/me",
        "/api/v1/users",
        "/api/v1/pregnancy",
        "/api/v1/journal",
        "/api/v1/notifications",
        "/api/v1/account-deletion-requests",
        "/api/v1/couple-sharing",
        "/api/v1/reminders",
        "/api/v1/preferences",
        "/api/v1/story-book",
        "/api/v1/forum",
    )

    fun omitsHttpBody(path: String): Boolean {
        val normalized = path.substringBefore('?')
        return personalPaths.any { normalized == it || normalized.startsWith("$it/") }
    }

    private val pretty = GsonBuilder().setPrettyPrinting().create()

    fun prettyJson(value: Any?): String {
        if (value == null) return ""
        val raw = if (value is String) value else pretty.toJson(value)
        return redact(raw)
    }

    fun redact(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return raw
        val element = try {
            JsonParser.parseString(trimmed)
        } catch (_: JsonSyntaxException) {
            return redactPlain(raw)
        }
        if (!element.isJsonObject && !element.isJsonArray) {
            return redactPlain(raw)
        }
        return pretty.toJson(redactElement(element))
    }

    fun isSecretKey(name: String): Boolean = normalize(name) in secretKeys

    private fun redactElement(element: JsonElement): JsonElement = when {
        element.isJsonObject -> redactObject(element.asJsonObject)
        element.isJsonArray -> JsonArray().apply {
            element.asJsonArray.forEach { add(redactElement(it)) }
        }
        else -> element
    }

    private fun redactObject(source: JsonObject): JsonObject {
        val copy = JsonObject()
        for ((key, value) in source.entrySet()) {
            copy.add(key, if (isSecretKey(key)) pretty.toJsonTree(REDACTED) else redactElement(value))
        }
        return copy
    }

    private fun redactPlain(raw: String): String {
        var text = raw
        for (key in secretKeys) {
            text = text.replace(Regex("(?i)(\"$key\"\\s*:\\s*\")[^\"]*(\")")) { "${it.groupValues[1]}$REDACTED${it.groupValues[2]}" }
            text = text.replace(Regex("(?i)(^|[\\s,;])$key\\s*[:=]\\s*\\S+")) { "${it.groupValues[1]}$key=$REDACTED" }
        }
        return text
    }

    private fun normalize(name: String): String = name.lowercase().replace("_", "").replace("-", "")
}
