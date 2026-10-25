import SwiftUI

struct BabyNameResultsView: View {
    @Bindable var names: BabyNameListViewModel

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Senin için seçtik 💗")
                .font(YonababyFont.screenTitle)
                .foregroundStyle(YonababyColor.ink)
                .accessibilityAddTraits(.isHeader)
            Text("Seçtiğin özelliklere uygun isimler.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            TextField("İsim ara", text: $names.searchText)
                .textInputAutocapitalization(.never)
                .yonababyField()
                .accessibilityLabel("İsim ara")
                .onSubmit { Task { await names.applySearch() } }
            SecondaryButton(title: "Ara", enabled: !names.loading) {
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
                SecondaryButton(title: "Daha fazla isim", enabled: !names.loading) {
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
                Button(card.favorited ? "Favoriden çıkar" : "Favoriye ekle") {
                    Task { await names.favorite(card.id) }
                }
                .font(YonababyFont.sectionTitle)
                .frame(minHeight: 44)
                .foregroundStyle(YonababyColor.accent)
                .accessibilityLabel(card.favorited ? "Favoriden çıkar" : "Favoriye ekle")
                SecondaryButton(title: "Ayrıntı") { names.show(card) }
                SecondaryButton(
                    title: names.currentName?.nilIfEmpty == nil ? "Bu ismi seç" : "Bu isimle değiştir"
                ) {
                    Task { _ = await names.choose(card.name) }
                }
            }
        }
        .accessibilityElement(children: .contain)
    }
}
