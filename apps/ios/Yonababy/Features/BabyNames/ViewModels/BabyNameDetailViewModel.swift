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

    var genderText: String? {
        switch card.gender {
        case "female": L10n.namesKizIsmi
        case "male": L10n.namesErkekIsmi
        case "unisex": L10n.babynamemodelsUnisex
        default: nil
        }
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
