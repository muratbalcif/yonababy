import Foundation
import Observation

@MainActor
@Observable
final class BabyNameDetailViewModel {
    private let names: any BabyNamesRepositoryProtocol

    var card: BabyNameCard
    var busy = false
    var notice: String?
    var onFavorite: ((String, Bool) -> Void)?

    init(card: BabyNameCard, names: any BabyNamesRepositoryProtocol) {
        self.card = card
        self.names = names
    }

    var marks: [String] {
        BabyNameRules.marks(keys: card.traitKeys, names: card.traitNames)
    }

    var genderText: String? {
        guard let gender = card.gender?.nilIfEmpty else { return nil }
        let label = BabyNameRules.genderLabel(gender)
        return label.isEmpty ? nil : label
    }

    func toggleFavorite() async {
        guard !busy else { return }
        busy = true
        notice = nil
        defer { busy = false }
        do {
            let saved = try await names.favorite(id: card.id, favorite: !card.favorited)
            card.favorited = saved
            onFavorite?(card.id, saved)
        } catch {
            notice = BabyNameCopy.message(error)
        }
    }
}
