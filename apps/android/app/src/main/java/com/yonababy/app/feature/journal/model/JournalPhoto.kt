package com.yonababy.app.feature.journal.model

import com.yonababy.core.watchface.localization.localized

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
    val free get() = localized("loc_journalphoto_bugunun_ucretsiz_fotograf_hakki_kullanilabilir")
    val used get() = localized("loc_journalphoto_gunluk_ucretsiz_fotograf_hakkini_kullandin")
    val needsAd get() = localized("loc_journalphoto_bu_fotografi_eklemek_icin_bir_odullu_reklam_izle")
    val watch get() = localized("loc_journalphoto_reklami_tamamla_1_fotograf_ekleme_hakki_kazan")
    val limit get() = localized("loc_journalphoto_bu_aniya_en_fazla_3_fotograf_ekleyebilirsin")
    val adUnavailable get() = localized("loc_journalphoto_reklam_su_anda_kullanilamiyor_fotografin_secili_olarak_kaldi")
    val kept get() = localized("loc_journalviewmodel_fotograf_eklenemedi_fotograf_hakkin_korunuyor")
    val storageUnavailable get() = localized("loc_journalphoto_fotograf_yukleme_hizmeti_henuz_hazir_degil_lutfen_daha_sonra_tekr")
    val withSave get() = localized("loc_journalphoto_sectigin_fotograf_kaydet_ile_yuklenir")
    val laterNeedsAd get() = localized("loc_journalphoto_ucretsiz_haktan_sonraki_her_gorsel_reklam_ister")
    val photoLabel get() = localized("memory_photo")
    val chosen get() = localized("loc_journalphoto_secilen_fotograf")
    val saveFirst get() = localized("loc_journalphoto_fotograf_eklemek_icin_once_aniyi_kaydet")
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
