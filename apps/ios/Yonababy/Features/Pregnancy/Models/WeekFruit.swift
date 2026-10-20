import Foundation

/// User-provided illustrative comparisons; does not supply clinical measurements.
struct WeekFruit: Equatable {
    let name: String
    let assetName: String

    static func forWeek(_ week: Int) -> WeekFruit? {
        switch week {
        case 4: return WeekFruit(name: "Haşhaş tohumu", assetName: "week_fruit_poppy_seed")
        case 5: return WeekFruit(name: "Elma çekirdeği", assetName: "week_fruit_apple_seed")
        case 6: return WeekFruit(name: "Mercimek", assetName: "week_fruit_lentil")
        case 7: return WeekFruit(name: "Yaban mersini", assetName: "week_fruit_blueberry")
        case 8: return WeekFruit(name: "Barbunya", assetName: "week_fruit_kidney_bean")
        case 9: return WeekFruit(name: "Üzüm", assetName: "week_fruit_grape")
        case 10: return WeekFruit(name: "Çilek", assetName: "week_fruit_strawberry")
        case 11: return WeekFruit(name: "İncir", assetName: "week_fruit_fig")
        case 12: return WeekFruit(name: "Misket limonu", assetName: "week_fruit_lime")
        case 13: return WeekFruit(name: "Limon", assetName: "week_fruit_lemon")
        case 14: return WeekFruit(name: "Şeftali", assetName: "week_fruit_peach")
        case 15: return WeekFruit(name: "Elma", assetName: "week_fruit_apple")
        case 16: return WeekFruit(name: "Avokado", assetName: "week_fruit_avocado")
        case 17...18: return WeekFruit(name: "Nar", assetName: "week_fruit_pomegranate")
        case 19: return WeekFruit(name: "Mango", assetName: "week_fruit_mango")
        case 20...21: return WeekFruit(name: "Muz", assetName: "week_fruit_banana")
        case 22: return WeekFruit(name: "Hindistan cevizi", assetName: "week_fruit_coconut")
        case 23: return WeekFruit(name: "Greyfurt", assetName: "week_fruit_grapefruit")
        case 24...34: return WeekFruit(name: "Kavun", assetName: "week_fruit_melon")
        case 35: return WeekFruit(name: "Ananas", assetName: "week_fruit_pineapple")
        case 36...39: return WeekFruit(name: "Papaya", assetName: "week_fruit_papaya")
        case 40...41: return WeekFruit(name: "Karpuz", assetName: "week_fruit_watermelon")
        default: return nil
        }
    }
}
