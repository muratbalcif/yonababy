import Foundation

protocol BabyNamesRepositoryProtocol: Sendable {
    func traits() async throws -> [BabyTrait]
    func names(_ query: BabyNameQuery) async throws -> BabyNamePage
    func favorite(id: String, favorite: Bool) async throws -> Bool
    func save(name: String) async throws -> PregnancyProfile
}

struct BabyNamesRepository: BabyNamesRepositoryProtocol {
    var api: APIClient

    func traits() async throws -> [BabyTrait] {
        let page: BabyTraitList = try await api.get(Endpoint.babyNameTraits)
        return page.items.filter { !$0.key.isEmpty && !$0.name.isEmpty }
    }

    func names(_ query: BabyNameQuery) async throws -> BabyNamePage {
        let page: BabyNamePage = try await api.get(Endpoint.babyNames(query))
        return BabyNamePage(
            items: page.items.filter { !$0.id.isEmpty && !$0.name.isEmpty },
            nextCursor: page.nextCursor?.nilIfEmpty,
            hasMore: page.hasMore
        )
    }

    func favorite(id: String, favorite: Bool) async throws -> Bool {
        let saved: FavoriteBabyNameResult = try await api.put(
            Endpoint.babyNameFavorite(id),
            body: FavoriteBabyNameBody(favorite: favorite)
        )
        return saved.favorited
    }

    func save(name: String) async throws -> PregnancyProfile {
        try await api.patch(Endpoint.babyNameSave, body: SaveBabyNameBody(babyName: name))
    }
}
