package com.yonababy.app.logging

import android.util.Log

interface AppLogger {
    fun debug(tag: String, message: String, data: Any? = null)
    fun info(tag: String, message: String, data: Any? = null)
    fun warn(tag: String, message: String, throwable: Throwable? = null, data: Any? = null)
    fun error(tag: String, message: String, throwable: Throwable? = null, data: Any? = null)
}

class AndroidAppLogger(private val verbose: Boolean) : AppLogger {
    override fun debug(tag: String, message: String, data: Any?) {
        if (verbose) Log.d(tag, line(message, data))
    }

    override fun info(tag: String, message: String, data: Any?) {
        Log.i(tag, line(message, data))
    }

    override fun warn(tag: String, message: String, throwable: Throwable?, data: Any?) {
        Log.w(tag, line(message, data), throwable)
    }

    override fun error(tag: String, message: String, throwable: Throwable?, data: Any?) {
        Log.e(tag, line(message, data), throwable)
    }

    private fun line(message: String, data: Any?): String {
        if (data == null) return message
        return "$message ${GsonLogger.prettyJson(data)}"
    }
}

object AppLogs {
    @Volatile
    var current: AppLogger = AndroidAppLogger(verbose = false)
}
