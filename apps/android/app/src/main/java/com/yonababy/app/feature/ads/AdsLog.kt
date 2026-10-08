package com.yonababy.app.feature.ads

import com.yonababy.app.logging.AppLogs
import com.yonababy.app.logging.LogTags

fun adsLog(event: String) {
    AppLogs.current.debug(LogTags.ADS, event)
}
