package com.yonababy.app.feature.pregnancy.model

/** User-provided illustrative comparisons. Missing weeks retain the last comparison; no clinical measurements. */
data class WeekFruit(val name: String, val assetName: String) {
    companion object {
        fun forWeek(week: Int): WeekFruit? = when (week) {
            4 -> WeekFruit("Haşhaş tohumu", "week_fruit_poppy_seed")
            5 -> WeekFruit("Elma çekirdeği", "week_fruit_apple_seed")
            6 -> WeekFruit("Mercimek", "week_fruit_lentil")
            7 -> WeekFruit("Yaban mersini", "week_fruit_blueberry")
            8 -> WeekFruit("Barbunya", "week_fruit_kidney_bean")
            9 -> WeekFruit("Üzüm", "week_fruit_grape")
            10 -> WeekFruit("Çilek", "week_fruit_strawberry")
            11 -> WeekFruit("İncir", "week_fruit_fig")
            12 -> WeekFruit("Misket limonu", "week_fruit_lime")
            13 -> WeekFruit("Limon", "week_fruit_lemon")
            14 -> WeekFruit("Şeftali", "week_fruit_peach")
            15 -> WeekFruit("Elma", "week_fruit_apple")
            16 -> WeekFruit("Avokado", "week_fruit_avocado")
            in 17..18 -> WeekFruit("Nar", "week_fruit_pomegranate")
            19 -> WeekFruit("Mango", "week_fruit_mango")
            in 20..21 -> WeekFruit("Muz", "week_fruit_banana")
            22 -> WeekFruit("Hindistan cevizi", "week_fruit_coconut")
            23 -> WeekFruit("Greyfurt", "week_fruit_grapefruit")
            in 24..34 -> WeekFruit("Kavun", "week_fruit_melon")
            35 -> WeekFruit("Ananas", "week_fruit_pineapple")
            in 36..39 -> WeekFruit("Papaya", "week_fruit_papaya")
            in 40..41 -> WeekFruit("Karpuz", "week_fruit_watermelon")
            else -> null
        }
    }
}
