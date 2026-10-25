package com.yonababy.app.feature.prenatal.model

import com.yonababy.core.watchface.localization.localized

data class PrenatalBoard(
    val pregnancyId: String? = null,
    val gestationalDay: Int? = null,
    val week: Int? = null,
    val day: Int? = null,
    val disclaimerTr: String = "",
    val disclaimerEn: String = "",
    val upcoming: List<PrenatalItem> = emptyList(),
    val scheduled: List<PrenatalItem> = emptyList(),
    val completed: List<PrenatalItem> = emptyList(),
    val resultPending: List<PrenatalItem> = emptyList(),
    val doctorRecommended: List<PrenatalItem> = emptyList(),
    val calendar: List<PrenatalItem> = emptyList(),
)

data class PrenatalItem(
    val id: String? = null,
    val definitionId: String? = null,
    val custom: Boolean = false,
    val titleTr: String = "",
    val titleEn: String = "",
    val descriptionTr: String? = null,
    val descriptionEn: String? = null,
    val category: String = "",
    val testKind: String = "",
    val recommendationType: String = "",
    val screeningGroup: String? = null,
    val alternative: Boolean = false,
    val mandatory: Boolean = false,
    val sourceName: String? = null,
    val sourceUrl: String? = null,
    val guideSlug: String? = null,
    val guidelineVersion: String? = null,
    val windowStart: String? = null,
    val windowEnd: String? = null,
    val pastWindow: Boolean = false,
    val status: String = "NOT_PLANNED",
    val appointmentAt: String? = null,
    val completedAt: String? = null,
    val doctorName: String? = null,
    val hospitalName: String? = null,
    val notes: String? = null,
    val reminderEnabled: Boolean = false,
    val reminderAt: String? = null,
    val attachmentCount: Int = 0,
    val bucket: String? = null,
)

data class PrenatalWrite(
    val definitionId: String? = null,
    val customTitle: String? = null,
    val status: String? = null,
    val appointmentAt: String? = null,
    val completedAt: String? = null,
    val doctorName: String? = null,
    val hospitalName: String? = null,
    val notes: String? = null,
    val reminderEnabled: Boolean? = null,
    val reminderAt: String? = null,
)

data class PrenatalUpload(
    val id: String = "",
    val url: String = "",
)

fun PrenatalItem.key(): String = id ?: definitionId ?: titleTr

fun prenatalTitle(item: PrenatalItem, english: Boolean): String = if (english) item.titleEn else item.titleTr

fun prenatalPurpose(item: PrenatalItem, english: Boolean): String =
    (if (english) item.descriptionEn else item.descriptionTr).orEmpty()

fun prenatalKindLabel(kind: String, english: Boolean): String = when (kind) {
    "SCREENING" -> if (english) localized("loc_prenatal_screening_option") else localized("loc_prenatal_tarama_secenegi")
    "LABORATORY" -> if (english) localized("loc_prenatal_laboratory") else localized("loc_prenatal_laboratuvar")
    "IMAGING" -> if (english) localized("loc_prenatal_imaging") else localized("loc_prenatal_goruntuleme")
    "VISIT" -> if (english) localized("loc_prenatal_visit") else localized("loc_prenatal_muayene")
    "MONITORING" -> if (english) localized("loc_prenatal_monitoring") else localized("loc_prenatal_izlem")
    else -> if (english) localized("loc_prenatal_clinician_plan") else localized("loc_prenatal_hekim_plani")
}

fun prenatalStatusLabel(status: String, english: Boolean): String = when (status) {
    "DOCTOR_RECOMMENDED" -> if (english) localized("loc_prenatal_clinician_suggested") else localized("loc_prenatal_hekim_onerdi")
    "SCHEDULED" -> if (english) localized("loc_prenatal_scheduled") else localized("loc_prenatal_randevu_var")
    "COMPLETED" -> if (english) localized("loc_prenatal_completed") else localized("loc_prenatal_tamamlandi")
    "RESULT_PENDING" -> if (english) localized("loc_prenatal_result_pending") else localized("loc_prenatal_sonuc_bekleniyor")
    "NOT_APPLICABLE" -> if (english) localized("loc_prenatal_not_for_this_plan") else localized("loc_prenatal_bu_planda_yok")
    "DECLINED" -> if (english) localized("loc_prenatal_declined") else localized("loc_prenatal_yapilmayacak")
    else -> if (english) localized("loc_prenatal_not_planned") else localized("loc_prenatal_planlanmadi")
}

fun prenatalScreeningNote(item: PrenatalItem, english: Boolean): String = when {
    item.alternative -> if (english) {
        localized("loc_prenatal_this_is_one_screening_option_another_option_can_take_its_place_it")
    } else {
        localized("loc_prenatal_bu_bir_tarama_secenegidir_baska_bir_secenek_onun_yerine_gecebilir")
    }
    item.testKind == "SCREENING" -> if (english) localized("loc_prenatal_this_is_a_screening_option_not_a_diagnosis") else localized("loc_prenatal_bu_bir_tarama_secenegidir_tani_degildir")
    else -> if (english) localized("loc_prenatal_the_timing_is_a_general_window_your_clinician_decides_the_plan") else localized("loc_prenatal_zaman_araligi_genel_bir_penceredir_plani_hekimin_belirler")
}
