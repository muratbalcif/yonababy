import Foundation

/// User-provided illustrative comparisons; does not supply clinical measurements.
struct WeekFruit: Equatable {
    let name: String
    let assetName: String

    static func forWeek(_ week: Int) -> WeekFruit? {
        switch week {
        case 4: return WeekFruit(name: L10n.weekfruitHashasTohumu, assetName: "week_fruit_poppy_seed")
        case 5: return WeekFruit(name: L10n.weekfruitElmaCekirdegi, assetName: "week_fruit_apple_seed")
        case 6: return WeekFruit(name: L10n.weekfruitMercimek, assetName: "week_fruit_lentil")
        case 7: return WeekFruit(name: L10n.weekfruitYabanMersini, assetName: "week_fruit_blueberry")
        case 8: return WeekFruit(name: L10n.weekfruitBarbunya, assetName: "week_fruit_kidney_bean")
        case 9: return WeekFruit(name: L10n.weekfruitUzum, assetName: "week_fruit_grape")
        case 10: return WeekFruit(name: L10n.weekfruitCilek, assetName: "week_fruit_strawberry")
        case 11: return WeekFruit(name: L10n.weekfruitIncir, assetName: "week_fruit_fig")
        case 12: return WeekFruit(name: L10n.weekfruitMisketLimonu, assetName: "week_fruit_lime")
        case 13: return WeekFruit(name: L10n.weekfruitLimon, assetName: "week_fruit_lemon")
        case 14: return WeekFruit(name: L10n.weekfruitSeftali, assetName: "week_fruit_peach")
        case 15: return WeekFruit(name: L10n.weekfruitElma, assetName: "week_fruit_apple")
        case 16: return WeekFruit(name: L10n.weekfruitAvokado, assetName: "week_fruit_avocado")
        case 17...18: return WeekFruit(name: L10n.weekfruitNar, assetName: "week_fruit_pomegranate")
        case 19: return WeekFruit(name: L10n.weekfruitMango, assetName: "week_fruit_mango")
        case 20...21: return WeekFruit(name: L10n.weekfruitMuz, assetName: "week_fruit_banana")
        case 22: return WeekFruit(name: L10n.weekfruitHindistanCevizi, assetName: "week_fruit_coconut")
        case 23: return WeekFruit(name: L10n.weekfruitGreyfurt, assetName: "week_fruit_grapefruit")
        case 24...34: return WeekFruit(name: L10n.weekfruitKavun, assetName: "week_fruit_melon")
        case 35: return WeekFruit(name: L10n.weekfruitAnanas, assetName: "week_fruit_pineapple")
        case 36...39: return WeekFruit(name: L10n.weekfruitPapaya, assetName: "week_fruit_papaya")
        case 40...41: return WeekFruit(name: L10n.weekfruitKarpuz, assetName: "week_fruit_watermelon")
        default: return nil
        }
    }
}
