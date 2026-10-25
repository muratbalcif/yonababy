import SwiftUI

struct BabyNameResultsView: View {
    @Bindable var names: BabyNameListViewModel

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.babynameresultsviewSeninIcinSectik)
                .font(YonababyFont.screenTitle)
                .foregroundStyle(YonababyColor.ink)
                .accessibilityAddTraits(.isHeader)
            Text(L10n.babynameresultsviewSectiginOzelliklereUygunIsimler)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            TextField(L10n.babynameresultsviewIsimAra, text: $names.searchText)
                .textInputAutocapitalization(.never)
                .yonababyField()
                .accessibilityLabel(L10n.babynameresultsviewIsimAra)
                .onSubmit { Task { await names.applySearch() } }
            SecondaryButton(title: L10n.guideviewAra, enabled: !names.loading) {
                Task { await names.applySearch() }
            }
            BabyNameChipFlow(spacing: 8) {
                ForEach(BabyNameRules.genders, id: \.self) { key in
                    Button(BabyNameRules.genderLabel(key)) {
                        Task { await names.selectGender(key) }
                    }
                    .buttonStyle(BabyNameChipStyle(selected: names.gender == key))
                    .accessibilityAddTraits(names.gender == key ? .isSelected : [])
                }
            }
            if names.loading && names.names.isEmpty {
                ProgressView(BabyNameCopy.loading)
            }
            ForEach(names.names) { card in
                nameCard(card)
            }
            if names.loadingMore {
                Text(BabyNameCopy.loading).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
            } else if names.hasMore {
                SecondaryButton(title: L10n.babynameresultsviewDahaFazlaIsim, enabled: !names.loading) {
                    Task { await names.more() }
                }
            } else if !names.names.isEmpty {
                Text(BabyNameCopy.end).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
            } else if !names.loading && names.error == nil {
                Text(names.emptyCopy).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
            }
        }
    }

    private func nameCard(_ card: BabyNameCard) -> some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 6) {
                Text(card.name)
                    .font(YonababyFont.screenTitle)
                    .foregroundStyle(YonababyColor.ink)
                if !card.traitNames.isEmpty {
                    Text(card.traitNames.joined(separator: " · "))
                        .font(YonababyFont.body)
                        .foregroundStyle(YonababyColor.muted)
                }
                if let callout = card.callout?.nilIfEmpty {
                    Text(callout).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.ink)
                }
                Button(card.favorited ? L10n.babynameresultsviewFavoridenCikar : L10n.babynameresultsviewFavoriyeEkle) {
                    Task { await names.favorite(card.id) }
                }
                .font(YonababyFont.sectionTitle)
                .frame(minHeight: 44)
                .foregroundStyle(YonababyColor.accent)
                .accessibilityLabel(card.favorited ? L10n.babynameresultsviewFavoridenCikar : L10n.babynameresultsviewFavoriyeEkle)
                SecondaryButton(title: L10n.babynameresultsviewAyrinti) { names.show(card) }
                SecondaryButton(
                    title: names.currentName?.nilIfEmpty == nil ? L10n.babynameresultsviewBuIsmiSec : L10n.babynameresultsviewBuIsimleDegistir
                ) {
                    Task { _ = await names.choose(card.name) }
                }
            }
        }
        .accessibilityElement(children: .contain)
    }
}
