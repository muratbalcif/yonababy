package com.yonababy.app.feature.dhikr.model

import com.yonababy.core.watchface.localization.localized

import java.util.Locale

val DHIKR_NAME_EMPTY get() = localized("loc_dhikrcustom_zikir_adini_girin")
val DHIKR_NAME_SHORT get() = localized("loc_dhikrcustom_zikir_adi_en_az_2_karakter_olmali")
val DHIKR_NAME_LONG get() = localized("loc_dhikrcustom_zikir_adi_en_fazla_60_karakter_olabilir")
val DHIKR_NAME_DUPLICATE get() = localized("loc_dhikrcustom_bu_zikir_zaten_eklenmis")
val DHIKR_CUSTOM_LIMIT get() = localized("loc_dhikrcustom_en_fazla_40_zikir_ekleyebilirsin")

private const val CUSTOM_LIMIT = 40

data class CustomDhikr(
    val id: String,
    val name: String,
    val defaultTarget: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

fun cleanDhikrName(name: String): String = name.replace('\n', ' ').replace('\r', ' ').trim()

fun dhikrNameKey(name: String): String = cleanDhikrName(name).lowercase(Locale.forLanguageTag("tr"))

fun dhikrNameError(name: String, customs: List<CustomDhikr>, ignoreId: String? = null): String? {
    val clean = cleanDhikrName(name)
    if (clean.isEmpty()) {
        return DHIKR_NAME_EMPTY
    }
    if (clean.length < 2) {
        return DHIKR_NAME_SHORT
    }
    if (clean.length > 60) {
        return DHIKR_NAME_LONG
    }
    val key = dhikrNameKey(clean)
    val taken = dhikrNames.any { dhikrNameKey(it) == key } ||
        customs.any { it.id != ignoreId && dhikrNameKey(it.name) == key }
    if (taken) {
        return DHIKR_NAME_DUPLICATE
    }
    return null
}

fun createCustomDhikr(saved: DhikrSaved, name: String, target: Int, now: Long, id: String): Pair<DhikrSaved, String?> {
    if (target !in dhikrTargets || id.isBlank()) {
        return saved to null
    }
    val error = dhikrNameError(name, saved.customs)
    if (error != null) {
        return saved to error
    }
    if (saved.customs.size >= CUSTOM_LIMIT) {
        return saved to DHIKR_CUSTOM_LIMIT
    }
    val item = CustomDhikr(id, cleanDhikrName(name), target, now, now)
    return saved.copy(customs = listOf(item) + saved.customs) to null
}

fun updateCustomDhikr(saved: DhikrSaved, id: String, name: String, target: Int, now: Long): Pair<DhikrSaved, String?> {
    val current = saved.customs.firstOrNull { it.id == id } ?: return saved to null
    if (target !in dhikrTargets) {
        return saved to null
    }
    val error = dhikrNameError(name, saved.customs, ignoreId = id)
    if (error != null) {
        return saved to error
    }
    val next = saved.customs.map { item ->
        if (item.id == current.id) {
            item.copy(name = cleanDhikrName(name), defaultTarget = target, updatedAt = now)
        } else {
            item
        }
    }
    return saved.copy(customs = next) to null
}

fun deleteCustomDhikr(saved: DhikrSaved, id: String): DhikrSaved {
    return saved.copy(customs = saved.customs.filter { it.id != id })
}

fun useCustomDhikr(saved: DhikrSaved, id: String, now: Long): DhikrSaved {
    val custom = saved.customs.firstOrNull { it.id == id } ?: return saved
    return chooseDhikr(saved, custom.name, now, custom.defaultTarget, custom.id)
}

internal fun customFromParts(
    id: String?,
    name: String?,
    target: Int,
    createdAt: Long,
    updatedAt: Long,
    index: Int,
): CustomDhikr? {
    val clean = acceptedName(name.orEmpty()) ?: return null
    if (clean.length < 2 || dhikrNames.any { dhikrNameKey(it) == dhikrNameKey(clean) }) {
        return null
    }
    val nextTarget = if (target in dhikrTargets) target else 33
    val stamp = createdAt.takeIf { it > 0 } ?: index.toLong()
    return CustomDhikr(
        id = id?.takeIf { it.isNotBlank() } ?: "legacy:${dhikrNameKey(clean)}",
        name = clean,
        defaultTarget = nextTarget,
        createdAt = stamp,
        updatedAt = updatedAt.takeIf { it > 0 } ?: stamp,
    )
}
