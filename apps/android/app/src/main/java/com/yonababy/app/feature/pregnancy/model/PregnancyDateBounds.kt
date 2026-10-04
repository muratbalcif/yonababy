package com.yonababy.app.feature.pregnancy.model

import java.time.LocalDate

private const val GESTATION_DAYS = 280L
private const val MAX_GESTATIONAL_DAYS = 293L

fun pregnancyDateBounds(kind: String, today: LocalDate): ClosedRange<LocalDate> {
    return if (kind == "due") {
        today.minusDays(MAX_GESTATIONAL_DAYS - GESTATION_DAYS)..today.plusDays(GESTATION_DAYS)
    } else {
        today.minusDays(MAX_GESTATIONAL_DAYS)..today
    }
}

fun dateInsideBounds(kind: String, date: String, today: LocalDate): Boolean {
    val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return false
    return parsed in pregnancyDateBounds(kind, today)
}
