package com.yonababy.app.feature.journal.model

data class PhotoAllowance(
    val date: String,
    val resetsOn: String,
    val freeAvailable: Boolean,
    val freeUsed: Boolean,
    val rewardAvailable: Int,
    val rewardRequired: Boolean,
    val entryPhotoCount: Int,
    val entryPhotoRemaining: Int,
    val entryPhotoLimit: Int,
    val rewardVerification: Boolean,
    val userTotalPhotoCount: Int = 0,
    val freePhotoRemaining: Int = 3,
)

data class PhotoChallenge(
    val challengeId: String,
    val customData: String,
)

object JournalPhotoCopy {
    const val free = "Toplam 3 ücretsiz fotoğraf hakkın var."
    const val used = "3 ücretsiz fotoğraf hakkını kullandın."
    const val needsAd = "Bu fotoğrafı eklemek için bir ödüllü reklam izle."
    const val watch = "Reklamı tamamla, 1 fotoğraf ekleme hakkı kazan."
    const val limit = "Bu anıya en fazla 3 fotoğraf ekleyebilirsin."
    const val adUnavailable = "Reklam şu anda kullanılamıyor. Fotoğrafın seçili olarak kaldı."
    const val kept = "Fotoğraf eklenemedi. Fotoğraf hakkın korunuyor."
    const val storageUnavailable = "Fotoğraf yükleme hizmeti henüz hazır değil. Lütfen daha sonra tekrar deneyin."
    const val withSave = "Seçtiğin fotoğraf Kaydet ile yüklenir."
    const val laterNeedsAd = "İlk 3 fotoğraf ücretsiz. Sonraki her fotoğraf için reklam gerekir."
    const val photoLabel = "Anı fotoğrafı"
    const val chosen = "Seçilen fotoğraf"
    const val saveFirst = "Fotoğraf eklemek için önce anıyı kaydet."
}

fun photoSummary(allowance: PhotoAllowance?): String {
    val slot = allowance ?: return ""
    if (slot.entryPhotoRemaining == 0) return JournalPhotoCopy.limit
    if (slot.freeAvailable) return JournalPhotoCopy.free
    if (slot.rewardRequired) return JournalPhotoCopy.needsAd
    return JournalPhotoCopy.used
}

fun journalMediaReadsStop(status: Int?): Boolean = status == 404

fun journalSampleSize(width: Int, height: Int, maxEdge: Int = 1280): Int {
    if (width <= 0 || height <= 0 || maxEdge <= 0) {
        return 1
    }
    var sample = 1
    while (width / (sample * 2) >= maxEdge || height / (sample * 2) >= maxEdge) {
        sample *= 2
    }
    return sample
}

fun photoFailure(code: String?): String = when (code) {
    "storage_not_configured", "journal_not_found" -> JournalPhotoCopy.storageUnavailable
    "diary_photo_limit" -> JournalPhotoCopy.limit
    "diary_photo_reward_required" -> JournalPhotoCopy.needsAd
    else -> JournalPhotoCopy.kept
}
