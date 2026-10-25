package com.yonababy.app.analytics

private val eventName = Regex("^[a-zA-Z][a-zA-Z0-9_]{0,39}$")
private val paramName = Regex("^[a-zA-Z][a-zA-Z0-9_]{0,39}$")
private val bannedParams = setOf(
    "email",
    "phone",
    "name",
    "token",
    "password",
    "body",
    "message",
    "date",
    "userid",
    "user_id",
    "content",
    "title",
    "query",
    "authorization",
)

fun analyticsEventName(name: String): String? = name.takeIf { eventName.matches(it) }

fun analyticsParams(params: Map<String, String>): Map<String, String> {
    return params.entries
        .mapNotNull { (key, value) ->
            val cleanKey = key.lowercase()
            if (cleanKey in bannedParams || !paramName.matches(key)) {
                return@mapNotNull null
            }
            val clean = value.trim().take(100)
            if (clean.isEmpty() || clean.contains("@")) {
                return@mapNotNull null
            }
            key to clean
        }
        .take(25)
        .toMap()
}
