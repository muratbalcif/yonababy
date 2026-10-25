package com.yonababy.app.logging

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CrashLogger @Inject constructor(
    private val logger: AppLogger,
) {
    fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            logger.error(LogTags.CRASH, "uncaught thread=${thread.name}", error)
            previous?.uncaughtException(thread, error)
        }
    }
}
