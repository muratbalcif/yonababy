package com.yonababy.app.feature.daily.domain

import com.yonababy.app.feature.daily.model.DailyItem

interface DailyAlarm {
    fun sync(enabled: Boolean, time: String?, item: DailyItem?)
}
