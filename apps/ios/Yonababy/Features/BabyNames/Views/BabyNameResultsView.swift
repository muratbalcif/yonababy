import SwiftUI

struct BabyNameResultsView: View {
    @Bindable var names: BabyNameListViewModel
    var onChoose: (String) -> Void = { _ in }

    var body: some View {
        LazyVStack(spacing: 12) {
            HStack(spacing: 8) {
                tab(L10n.namesKesfet, favorites: false)
                tab(L10n.namesBegendiklerim, favorites: true)
            }
            if !names.favorites { filters }
            if let current = names.currentName {
                Label(L10n.babySecilenIsim(current), systemImage: "heart.fill")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.white)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(16)
                    .background(YonababyColor.homePrimary, in: RoundedRectangle(cornerRadius: 18))
            }
            if let own = names.ownName {
                row(own, note: L10n.namesListedeYok) { pick(own) }
            }
            ForEach(names.names) { card in nameCard(card) }
            listEnd
        }
    }

    private func tab(_ title: String, favorites: Bool) -> some View {
        let selected = names.favorites == favorites
        return Button { Task { await names.showFavorites(favorites) } } label: {
            Text(title)
                .font(YonababyFont.cardTitle)
                .foregroundStyle(selected ? YonababyColor.white : YonababyColor.homePrimary)
                .frame(maxWidth: .infinity, minHeight: 48)
                .background(selected ? YonababyColor.homePrimary : YonababyColor.white, in: RoundedRectangle(cornerRadius: 18))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private var filters: some View {
        VStack(spacing: 12) {
            CommunitySearchField(hint: L10n.namesAraVeyaYaz, text: Binding(
                get: { names.searchText },
                set: { value in
                    guard value != names.searchText else { return }
                    names.searchText = String(value.prefix(40))
                    Task { await names.applySearch() }
                }
            ))
            chips {
                ForEach(BabyNameRules.genders, id: \.self) { key in
                    chip(genderLabel(key), selected: names.gender == key) { await names.selectGender(key) }
                }
            }
            if !names.traits.isEmpty {
                chips {
                    ForEach(names.traits) { trait in
                        chip("\(BabyNameRules.emoji(trait.key)) \(trait.name)", selected: names.selected.contains(trait.key)) {
                            await names.toggle(trait.key)
                        }
                        .accessibilityLabel(trait.name)
                    }
                }
            }
        }
    }

    private func chips(@ViewBuilder _ content: () -> some View) -> some View {
        ScrollView(.horizontal, showsIndicators: false) { HStack(spacing: 8, content: content) }
            .scrollClipDisabled()
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func chip(_ title: String, selected: Bool, action: @escaping () async -> Void) -> some View {
        Button(title) { Task { await action() } }
            .buttonStyle(BabyNameChipStyle(selected: selected))
            .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func genderLabel(_ key: String) -> String {
        switch key {
        case "female": L10n.babynamemodelsKiz
        case "male": L10n.babynamemodelsErkek
        default: L10n.namesTumu
        }
    }

    private func nameCard(_ card: BabyNameCard) -> some View {
        row(card.name, note: card.meaning?.nilIfEmpty ?? card.traitNames.joined(separator: " · "), onOpen: { names.show(card) }) {
            if !names.favorites {
                Button { Task { await names.favorite(card.id) } } label: {
                    Image(systemName: card.favorited ? "heart.fill" : "heart")
                        .font(.title3)
                        .foregroundStyle(YonababyColor.homePrimary)
                        .frame(width: 48, height: 48)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("\(card.name), \(card.favorited ? L10n.namesBegendiklerimdenCikar : L10n.namesBegendiklerimeEkle)")
            } else if card.name == names.currentName {
                Image(systemName: "checkmark")
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(width: 48, height: 48)
                    .accessibilityLabel(L10n.namesBebegiminIsmi)
            } else {
                pick(card.name)
            }
        }
    }

    private func row(_ title: String, note: String, onOpen: (() -> Void)? = nil, @ViewBuilder trailing: () -> some View) -> some View {
        let text = VStack(alignment: .leading, spacing: 2) {
            Text(title).font(YonababyFont.sectionTitle).foregroundStyle(YonababyColor.homeText)
            if !note.isEmpty {
                Text(note).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeTextSecondary).lineLimit(1)
            }
        }
        .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
        .contentShape(Rectangle())
        return HStack(spacing: 8) {
            if let onOpen {
                Button(action: onOpen) { text }.buttonStyle(.plain)
            } else {
                text
            }
            trailing()
        }
        .padding(.leading, 16)
        .padding(.trailing, 8)
        .padding(.vertical, 10)
        .homeSurface(radius: 18)
    }

    private func pick(_ name: String) -> some View {
        Button { onChoose(name) } label: {
            Text(L10n.namesSec)
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.homePrimary)
                .padding(.horizontal, 18)
                .frame(minHeight: 44)
                .background(YonababyColor.homeSurfacePink, in: Capsule())
        }
        .buttonStyle(.plain)
        .disabled(names.saving)
        .accessibilityLabel("\(name), \(L10n.namesSec)")
    }

    @ViewBuilder
    private var listEnd: some View {
        if let error = names.error {
            Text(error).font(YonababyFont.body).foregroundStyle(YonababyColor.error).multilineTextAlignment(.center)
            SecondaryButton(title: L10n.journallistviewYenidenDene) { Task { await names.retry() } }
        } else if names.loading || names.loadingMore {
            ProgressView().padding(16)
        } else if names.hasMore {
            SecondaryButton(title: L10n.babynameresultsviewDahaFazlaIsim) { Task { await names.more() } }
        } else if names.names.isEmpty, names.favorites {
            empty(L10n.namesBegendiklerimBos)
            SecondaryButton(title: L10n.babyviewIsimKesfet) { Task { await names.showFavorites(false) } }
        } else if names.names.isEmpty, names.ownName == nil {
            empty(names.emptyCopy)
        }
    }

    private func empty(_ text: String) -> some View {
        Text(text).font(YonababyFont.body).foregroundStyle(YonababyColor.homeTextSecondary).multilineTextAlignment(.center)
    }
}
