package com.yonababy.app.feature.journal.model

import com.yonababy.core.watchface.localization.localized

enum class JournalInspirationCategory { LETTER, FEELINGS, PHOTO }

object JournalInspiration {
    fun suggestion(category: JournalInspirationCategory, index: Int): String {
        val starters = suggestions(category)
        return starters[index.coerceAtLeast(0) % starters.size]
    }

    // Keep every character in the draft. String.length matches the API UTF-16 limit.
    fun append(body: String, suggestion: String): String? {
        if (suggestion.isBlank()) return null
        val combined = if (body.isEmpty()) suggestion else body + "\n\n" + suggestion
        return combined.takeIf { it.length <= 4000 }
    }

    private fun suggestions(category: JournalInspirationCategory): List<String> = when (category) {
        JournalInspirationCategory.LETTER -> listOf(
            localized("loc_journalinspiration_bugun_sana_anlatmak_istedigim"),
            localized("loc_journalinspiration_seni_dusununce_aklima_gelen_ilk_sey"),
            localized("loc_journalinspiration_bir_gun_bu_satirlari_okudugunda_bilmeni_istedigim"),
            localized("loc_journalinspiration_seninle_paylasmayi_hayal_ettigim_kucuk_bir_an"),
            localized("loc_journalinspiration_sana_kendimle_ilgili_anlatmak_istedigim"),
            localized("loc_journalinspiration_birlikte_kesfetmek_istedigim_yer"),
            localized("loc_journalinspiration_sana_soylemek_istedigim_birkac_kelime"),
            localized("loc_journalinspiration_bugunden_gelecege_sana_birakmak_istedigim_not"),
            localized("loc_journalinspiration_sana_tanitmak_istedigim_bir_insan"),
            localized("loc_journalinspiration_bir_gun_birlikte_dinlemek_istedigim_sarki"),
            localized("loc_journalinspiration_sana_aktarmak_istedigim_bir_aile_hikayesi"),
            localized("loc_journalinspiration_senin_icin_saklamak_istedigim_kucuk_bir_hatira"),
            localized("loc_journalinspiration_sana_anlatmak_istedigim_bir_cocukluk_anim"),
            localized("loc_journalinspiration_seni_beklerken_kendimle_ilgili_fark_ettigim"),
            localized("loc_journalinspiration_bu_mektuba_bugun_eklemek_istedigim_son_cumle"),
        )
        JournalInspirationCategory.FEELINGS -> listOf(
            localized("loc_journalinspiration_bugun_kendimi_hissediyorum_bunun_hakkinda_yazmak_istedigim"),
            localized("loc_journalinspiration_bugun_aklimda_en_cok_yer_eden_dusunce"),
            localized("loc_journalinspiration_su_anda_ihtiyac_duydugum_sey"),
            localized("loc_journalinspiration_bugunu_tek_kelimeyle_anlatacak_olsam"),
            localized("loc_journalinspiration_kendime_bugun_soylemek_istedigim"),
            localized("loc_journalinspiration_icimden_gecenleri_yargilamadan_yazacak_olsam"),
            localized("loc_journalinspiration_bugun_bana_iyi_gelen_ya_da_gelmesini_istedigim_sey"),
            localized("loc_journalinspiration_bugunun_en_cok_hatirlamak_istedigim_ayrintisi"),
            localized("loc_journalinspiration_su_siralar_beni_dusunduren_konu"),
            localized("loc_journalinspiration_bugun_kendime_ayirmak_istedigim_kucuk_alan"),
            localized("loc_journalinspiration_birinden_duymaya_ihtiyac_duydugum_cumle"),
            localized("loc_journalinspiration_bugun_icimde_bir_arada_duran_duygular"),
            localized("loc_journalinspiration_kendime_karsi_daha_anlayisli_olabilmek_icin"),
            localized("loc_journalinspiration_bugunden_geriye_bir_dusunce_birakacak_olsam"),
            localized("loc_journalinspiration_su_an_anlatmakta_zorlandigim_ama_yazmak_istedigim"),
        )
        JournalInspirationCategory.PHOTO -> listOf(
            localized("loc_journalinspiration_bu_fotografi_anilarima_eklemek_istememin_nedeni"),
            localized("loc_journalinspiration_bu_kareye_baktigimda_aklima_gelen"),
            localized("loc_journalinspiration_fotografta_gorunmeyen_ama_hatirlamak_istedigim_ayrinti"),
            localized("loc_journalinspiration_bu_fotografa_bir_baslik_koyacak_olsam"),
            localized("loc_journalinspiration_bu_karenin_bende_uyandirdigi_duygu"),
            localized("loc_journalinspiration_yillar_sonra_bu_fotografa_bakinca_hatirlamak_istedigim"),
            localized("loc_journalinspiration_bu_fotografin_hikayesine_nereden_baslasam"),
            localized("loc_journalinspiration_bu_kareyle_birlikte_saklamak_istedigim_birkac_kelime"),
            localized("loc_journalinspiration_bu_goruntunun_benim_icin_anlami"),
            localized("loc_journalinspiration_bu_fotografta_dikkatimi_en_cok_ceken_ayrinti"),
            localized("loc_journalinspiration_bu_kareyi_bebegime_anlatacak_olsam"),
            localized("loc_journalinspiration_bu_fotografin_yanina_not_dusmek_istedigim"),
            localized("loc_journalinspiration_bu_ani_hatirlatacak_bir_renk_ses_ya_da_koku"),
            localized("loc_journalinspiration_bu_kare_bana_dusunduruyor"),
            localized("loc_journalinspiration_bu_fotografin_hikayesini_kendi_kelimelerimle_anlatirsam"),
        )
    }
}
