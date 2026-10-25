package com.yonababy.app.feature.pregnancy.model

import com.yonababy.core.watchface.localization.localized

import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException

fun istanbulToday(): LocalDate = LocalDate.now(ZoneId.of("Europe/Istanbul"))

fun millisUntilNextIstanbulDay(now: ZonedDateTime = ZonedDateTime.now(ZoneId.of("Europe/Istanbul"))): Long {
    val next = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    return Duration.between(now, next).toMillis().coerceAtLeast(1_000L)
}

fun birthDateIssue(birthDate: String, startDate: String?, today: LocalDate = istanbulToday()): String? {
    if (birthDate.isBlank()) {
        return localized("loc_birthdate_dogum_tarihi_gerekli")
    }
    val birth = try {
        LocalDate.parse(birthDate.trim())
    } catch (_: DateTimeParseException) {
        return localized("loc_birthdate_bu_tarih_gecerli_degil")
    }
    if (birth.isAfter(today)) {
        return localized("loc_birthdate_dogum_tarihi_bugunden_sonra_olamaz")
    }
    val start = startDate?.trim()?.takeIf { it.isNotEmpty() }?.let {
        try {
            LocalDate.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }
    if (start != null && birth.isBefore(start)) {
        return localized("loc_birthdate_dogum_tarihi_gebelik_baslangicindan_once_olamaz")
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
