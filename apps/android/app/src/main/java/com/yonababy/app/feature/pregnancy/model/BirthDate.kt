package com.yonababy.app.feature.pregnancy.model

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException

fun istanbulToday(): LocalDate = LocalDate.now(ZoneId.of("Europe/Istanbul"))

fun birthDateIssue(birthDate: String, startDate: String?, today: LocalDate = istanbulToday()): String? {
    if (birthDate.isBlank()) {
        return "Doğum tarihi gerekli."
    }
    val birth = try {
        LocalDate.parse(birthDate.trim())
    } catch (_: DateTimeParseException) {
        return "Bu tarih geçerli değil."
    }
    if (birth.isAfter(today)) {
        return "Doğum tarihi bugünden sonra olamaz."
    }
    val start = startDate?.trim()?.takeIf { it.isNotEmpty() }?.let {
        try {
            LocalDate.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }
    if (start != null && birth.isBefore(start)) {
        return "Doğum tarihi gebelik başlangıcından önce olamaz."
    }
    return null
}

fun birthDateBounds(startDate: String?, today: LocalDate = istanbulToday()): ClosedRange<LocalDate> {
    val start = startDate?.trim()?.takeIf { it.isNotEmpty() }?.let {
        try {
            LocalDate.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }
    val lower = if (start != null && !start.isAfter(today)) start else today.minusYears(1)
    return lower..today
}
