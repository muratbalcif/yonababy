package com.yonababy.app.feature.hospitalbag.model

import com.yonababy.core.watchface.localization.localized

data class HospitalBag(
    val pregnancyId: String? = null,
    val disclaimerTr: String = "",
    val disclaimerEn: String = "",
    val packedCount: Int = 0,
    val totalCount: Int = 0,
    val categories: List<HospitalBagCategory> = emptyList(),
)

data class HospitalBagCategory(
    val id: String = "",
    val code: String = "",
    val nameTr: String = "",
    val nameEn: String = "",
    val descriptionTr: String? = null,
    val descriptionEn: String? = null,
    val items: List<HospitalBagItem> = emptyList(),
)

data class HospitalBagItem(
    val id: String? = null,
    val templateItemId: String? = null,
    val categoryId: String = "",
    val custom: Boolean = false,
    val nameTr: String = "",
    val nameEn: String = "",
    val descriptionTr: String? = null,
    val descriptionEn: String? = null,
    val quantity: Int = 0,
    val quantityLabelTr: String = "",
    val quantityLabelEn: String = "",
    val priority: String = "",
    val status: String = "NOT_STARTED",
    val note: String? = null,
)

data class HospitalBagList(
    val code: String = "",
    val titleTr: String = "",
    val titleEn: String = "",
    val descriptionTr: String? = null,
    val descriptionEn: String? = null,
    val itemCount: Int = 0,
)

data class HospitalBagListItem(
    val id: String = "",
    val nameTr: String = "",
    val nameEn: String = "",
    val descriptionTr: String? = null,
    val descriptionEn: String? = null,
    val quantity: Int = 0,
    val quantityLabelTr: String = "",
    val quantityLabelEn: String = "",
    val priority: String = "",
)

data class HospitalBagListDetail(
    val code: String = "",
    val titleTr: String = "",
    val titleEn: String = "",
    val descriptionTr: String? = null,
    val descriptionEn: String? = null,
    val itemCount: Int = 0,
    val items: List<HospitalBagListItem> = emptyList(),
)

data class HospitalBagLists(val items: List<HospitalBagList> = emptyList())

data class HospitalBagApply(val added: Int = 0, val alreadyPresent: Int = 0, val bag: HospitalBag = HospitalBag())

data class HospitalBagApplyBody(val itemIds: List<String>? = null)

data class HospitalBagGuide(
    val code: String = "",
    val titleTr: String = "",
    val titleEn: String = "",
    val bodyTr: String = "",
    val bodyEn: String = "",
)

data class HospitalBagGuides(val items: List<HospitalBagGuide> = emptyList())

data class HospitalBagWrite(
    val templateItemId: String? = null,
    val categoryId: String? = null,
    val customName: String? = null,
    val status: String? = null,
    val quantity: Int? = null,
    val note: String? = null,
    val removed: Boolean? = null,
)

fun HospitalBagItem.key(): String = id ?: templateItemId ?: nameTr

fun hospitalBagPriorityLabel(priority: String, english: Boolean): String = when (priority) {
    "ESSENTIAL" -> if (english) localized("loc_hospitalbag_often_packed") else localized("loc_hospitalbag_oncelikli")
    "RECOMMENDED" -> if (english) localized("loc_hospitalbag_suggested") else localized("loc_hospitalbag_onerilen")
    else -> if (english) localized("loc_hospitalbag_optional") else localized("loc_hospitalbag_istege_bagli")
}

fun hospitalBagStatusLabel(status: String, english: Boolean): String = when (status) {
    "TO_BUY" -> if (english) localized("loc_hospitalbag_to_buy") else localized("loc_hospitalbag_alinacak")
    "READY" -> if (english) localized("loc_hospitalbag_ready") else localized("loc_hospitalbag_hazir")
    "PACKED" -> if (english) localized("loc_hospitalbag_packed") else localized("loc_hospitalbag_cantaya_kondu")
    else -> if (english) localized("loc_hospitalbag_not_started") else localized("loc_hospitalbag_baslamadi")
}
