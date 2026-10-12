package com.yonababy.app.feature.prenatal.model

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
    "SCREENING" -> if (english) "Screening option" else "Tarama seçeneği"
    "LABORATORY" -> if (english) "Laboratory" else "Laboratuvar"
    "IMAGING" -> if (english) "Imaging" else "Görüntüleme"
    "VISIT" -> if (english) "Visit" else "Muayene"
    "MONITORING" -> if (english) "Monitoring" else "İzlem"
    else -> if (english) "Clinician plan" else "Hekim planı"
}

fun prenatalStatusLabel(status: String, english: Boolean): String = when (status) {
    "DOCTOR_RECOMMENDED" -> if (english) "Clinician suggested" else "Hekim önerdi"
    "SCHEDULED" -> if (english) "Scheduled" else "Randevu var"
    "COMPLETED" -> if (english) "Completed" else "Tamamlandı"
    "RESULT_PENDING" -> if (english) "Result pending" else "Sonuç bekleniyor"
    "NOT_APPLICABLE" -> if (english) "Not for this plan" else "Bu planda yok"
    "DECLINED" -> if (english) "Declined" else "Yapılmayacak"
    else -> if (english) "Not planned" else "Planlanmadı"
}

fun prenatalScreeningNote(item: PrenatalItem, english: Boolean): String = when {
    item.alternative -> if (english) {
        "This is one screening option. Another option can take its place. It is not a diagnostic test."
    } else {
        "Bu bir tarama seçeneğidir. Başka bir seçenek onun yerine geçebilir. Tanı testi değildir."
    }
    item.testKind == "SCREENING" -> if (english) "This is a screening option, not a diagnosis." else "Bu bir tarama seçeneğidir, tanı değildir."
    else -> if (english) "The timing is a general window. Your clinician decides the plan." else "Zaman aralığı genel bir penceredir. Planı hekimin belirler."
}
