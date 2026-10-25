package com.yonababy.app.api

import com.google.gson.JsonSyntaxException

data class DeletionGlance(
    val status: String,
    val requestedAt: String,
)

data class UserGlance(
    val userId: String,
    val email: String?,
    val displayName: String?,
    val status: String,
    val emailVerified: Boolean?,
    val hasPassword: Boolean,
    val hasGoogle: Boolean,
    val deletion: DeletionGlance?,
)

data class AuthSession(
    val userId: String,
    val displayName: String?,
    val status: String,
    val accessToken: String,
    val refreshToken: String,
)

class ApiException(val status: Int?, message: String, val code: String? = null) : Exception(message)

fun parseError(body: String, fallback: String): Pair<String, String?> {
    if (body.isBlank()) {
        return fallback to null
    }
    val wire = try {
        apiGson.fromJson(body, ErrorWire::class.java)
    } catch (_: JsonSyntaxException) {
        null
    }
    val message = wire?.message?.ifBlank { null } ?: parseErrorMessage(body, fallback)
    return message to wire?.code
}

private data class ErrorWire(val message: String? = null, val code: String? = null)

fun parseErrorMessage(body: String, fallback: String): String {
    if (body.isBlank()) {
        return fallback
    }
    val text = try {
        apiGson.fromJson(body, MessageWire::class.java)?.message?.ifBlank { null }
    } catch (_: JsonSyntaxException) {
        null
    }
    if (text != null) {
        return text
    }
    val joined = try {
        apiGson.fromJson(body, MessageListWire::class.java)?.message?.joinToString(", ") { it }?.ifBlank { null }
    } catch (_: JsonSyntaxException) {
        null
    }
    return joined ?: fallback
}
