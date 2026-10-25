package com.yonababy.app.logging

interface CrashReporter {
    fun log(message: String)
    fun recordException(error: Throwable)
    fun setCustomKey(key: String, value: String)
    fun setUserId(id: String)
    fun clearUserId()
}

object NoopCrashReporter : CrashReporter {
    override fun log(message: String) = Unit
    override fun recordException(error: Throwable) = Unit
    override fun setCustomKey(key: String, value: String) = Unit
    override fun setUserId(id: String) = Unit
    override fun clearUserId() = Unit
}

object CrashReportPolicy {
    val keys = setOf(
        "app_version",
        "build_number",
        "platform",
        "environment",
        "current_screen",
        "network_status",
    )

    fun recordsHttp(status: Int): Boolean = status in 500..599

    fun acceptableUserId(id: String): Boolean {
        if (id.length !in 1..64) return false
        return id.all { it.isLetterOrDigit() || it == '-' || it == '_' }
    }

    fun logLine(message: String): String? {
        val line = message.trim().replace(Regex("\\s+"), " ").take(120)
        if (line.isEmpty()) return null
        if (line.contains('@') || line.contains("bearer", ignoreCase = true)) return null
        if (Regex("(?i)password|token|authorization").containsMatchIn(line)) return null
        return line
    }

    fun screen(name: String): String {
        val clean = name.trim().lowercase()
        if (clean.length !in 1..40) return "unknown"
        if (!clean.all { it.isLetterOrDigit() || it == '_' }) return "unknown"
        return clean
    }

    fun network(online: Boolean?): String = when (online) {
        true -> "online"
        false -> "offline"
        null -> "unknown"
    }
}

object CrashSignals {
    @Volatile
    var reporter: CrashReporter = NoopCrashReporter

    fun http(status: Int, method: String, path: String) {
        if (!CrashReportPolicy.recordsHttp(status)) return
        val verb = method.trim().uppercase().take(8).ifBlank { "HTTP" }
        val route = path.substringBefore('?').take(80)
        reporter.log("$verb $status $route")
        reporter.recordException(IllegalStateException("http_$status"))
    }

    fun parse() {
        reporter.recordException(IllegalStateException("json_parse"))
    }

    fun unexpected(code: String) {
        val name = code.trim().lowercase().take(40)
        if (name.isEmpty() || !name.all { it.isLetterOrDigit() || it == '_' }) return
        reporter.recordException(IllegalStateException(name))
    }

    fun startup(code: String) = unexpected("startup_$code")

    fun sync(code: String) = unexpected("sync_$code")

    fun bindUser(id: String) {
        if (CrashReportPolicy.acceptableUserId(id)) reporter.setUserId(id) else reporter.clearUserId()
    }
}
