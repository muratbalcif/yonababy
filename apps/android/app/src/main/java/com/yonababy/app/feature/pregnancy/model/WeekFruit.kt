package com.yonababy.app.feature.pregnancy.model

import com.yonababy.core.watchface.localization.localized

/** User-provided illustrative comparisons. Comparisons persist until the next provided mapping; no clinical measurements. */
data class WeekFruit(val name: String, val assetName: String) {
    companion object {
        fun forWeek(week: Int): WeekFruit? = when (week) {
            4 -> WeekFruit(localized("loc_weekfruit_hashas_tohumu"), "week_fruit_poppy_seed")
            5 -> WeekFruit(localized("loc_weekfruit_elma_cekirdegi"), "week_fruit_apple_seed")
            6 -> WeekFruit(localized("loc_weekfruit_mercimek"), "week_fruit_lentil")
            7 -> WeekFruit(localized("loc_weekfruit_yaban_mersini"), "week_fruit_blueberry")
            8 -> WeekFruit(localized("loc_weekfruit_barbunya"), "week_fruit_kidney_bean")
            9 -> WeekFruit(localized("loc_weekfruit_uzum"), "week_fruit_grape")
            10 -> WeekFruit(localized("loc_weekfruit_cilek"), "week_fruit_strawberry")
            11 -> WeekFruit(localized("loc_weekfruit_incir"), "week_fruit_fig")
            12 -> WeekFruit(localized("loc_weekfruit_misket_limonu"), "week_fruit_lime")
            13 -> WeekFruit(localized("loc_weekfruit_limon"), "week_fruit_lemon")
            14 -> WeekFruit(localized("loc_weekfruit_seftali"), "week_fruit_peach")
            15 -> WeekFruit(localized("loc_weekfruit_elma"), "week_fruit_apple")
            16 -> WeekFruit(localized("loc_weekfruit_avokado"), "week_fruit_avocado")
            in 17..18 -> WeekFruit(localized("loc_weekfruit_nar"), "week_fruit_pomegranate")
            19 -> WeekFruit(localized("loc_weekfruit_mango"), "week_fruit_mango")
            in 20..21 -> WeekFruit(localized("loc_weekfruit_muz"), "week_fruit_banana")
            22 -> WeekFruit(localized("loc_weekfruit_hindistan_cevizi"), "week_fruit_coconut")
            23 -> WeekFruit(localized("loc_weekfruit_greyfurt"), "week_fruit_grapefruit")
            in 24..34 -> WeekFruit(localized("loc_weekfruit_kavun"), "week_fruit_melon")
            35 -> WeekFruit(localized("loc_weekfruit_ananas"), "week_fruit_pineapple")
            in 36..39 -> WeekFruit(localized("loc_weekfruit_papaya"), "week_fruit_papaya")
            in 40..41 -> WeekFruit(localized("loc_weekfruit_karpuz"), "week_fruit_watermelon")
            else -> null
        }
    }
}
