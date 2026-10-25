import SwiftUI

struct SpiritFavoritesSheet: View {
    @Bindable var spirit: SpiritualJourneyViewModel
    @State private var filter = ""
    @State private var path: [String] = []

    var body: some View {
        NavigationStack(path: $path) {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    header
                    filters
                    if let notice = spirit.favoritesNotice?.nilIfEmpty {
                        Text(notice)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.error)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    bodyContent
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 8)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .background(YonababyColor.white)
            .toolbar(.hidden, for: .navigationBar)
            .navigationDestination(for: String.self) { id in
                SpiritDetailView(contentId: id, spirit: spirit) { next in
                    guard path.last != next else { return }
                    path.append(next)
                }
            }
        }
    }

    private var header: some View {
        HStack(alignment: .center, spacing: 4) {
            Button {
                spirit.favoritesOpen = false
            } label: {
                Image(systemName: "chevron.left")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.watchInk)
                    .frame(width: 44, height: 44)
            }
            .accessibilityLabel(L10n.hospitalbaglibraryviewGeri)
            VStack(alignment: .leading, spacing: 2) {
                Text(L10n.spiritfavoritessheetKaydettiklerim)
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.watchInk)
                    .lineLimit(2)
                    .minimumScaleFactor(0.85)
                    .accessibilityAddTraits(.isHeader)
                Text(L10n.spiritfavoritessheetKalbineDokunanIceriklerHepYaninda)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.watchMuted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(minWidth: 0, maxWidth: .infinity, alignment: .leading)
        }
    }

    private var filters: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(SpiritFavoritesCopy.filters, id: \.key) { chip in
                    let chosen = SpiritFavoritesCopy.filterKey(filter) == chip.key
                    Button {
                        filter = chip.key
                    } label: {
                        Text(chip.label)
                            .font(YonababyFont.button)
                            .lineLimit(1)
                            .foregroundStyle(chosen ? YonababyColor.white : YonababyColor.watchInk)
                            .padding(.horizontal, 14)
                            .frame(minHeight: 44)
                            .background(chosen ? YonababyColor.fuchsia : YonababyColor.white)
                            .clipShape(Capsule())
                            .overlay {
                                Capsule().stroke(chosen ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1)
                            }
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(chip.label)
                    .accessibilityAddTraits(chosen ? .isSelected : [])
                }
            }
        }
    }

    @ViewBuilder
    private var bodyContent: some View {
        let visible = SpiritFavoritesCopy.visible(spirit.favorites, filter: filter)
        if spirit.favoritesBusy && spirit.favorites.isEmpty {
            ProgressView(L10n.homeviewYukleniyor)
                .frame(maxWidth: .infinity, alignment: .center)
                .padding(.vertical, 24)
        } else if visible.isEmpty && spirit.favorites.isEmpty && spirit.favoritesNotice != nil {
            Button(L10n.homeviewTekrarDene) {
                Task { await spirit.reloadFavorites() }
            }
            .font(YonababyFont.button)
            .foregroundStyle(YonababyColor.fuchsia)
            .frame(minHeight: 48)
        } else if visible.isEmpty && !spirit.favoritesBusy {
            empty(filter)
        } else {
            ForEach(visible, id: \.id) { item in
                card(item)
            }
        }
    }

    private func card(_ item: SpiritCard) -> some View {
        HStack(alignment: .center, spacing: 0) {
            Button {
                guard path.last != item.id else { return }
                path.append(item.id)
            } label: {
                HStack(alignment: .center, spacing: 12) {
                    Image(icon(item.type))
                        .resizable()
                        .scaledToFit()
                        .frame(width: 18, height: 18)
                        .frame(width: 40, height: 40)
                        .background(YonababyColor.discovery)
                        .clipShape(Circle())
                    VStack(alignment: .leading, spacing: 2) {
                        Text(SpiritFavoritesCopy.kind(item.type))
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.watchMuted)
                            .lineLimit(1)
                        Text(item.title.isEmpty ? L10n.spiritfavoritescopyIcerik : item.title)
                            .font(YonababyFont.cardTitle)
                            .foregroundStyle(YonababyColor.watchInk)
                            .lineLimit(2)
                            .multilineTextAlignment(.leading)
                        let preview = SpiritFavoritesCopy.preview(item)
                        if !preview.isEmpty, preview != item.title {
                            Text(preview)
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.watchMuted)
                                .lineLimit(3)
                                .multilineTextAlignment(.leading)
                        }
                    }
                    .frame(minWidth: 0, maxWidth: .infinity, alignment: .leading)
                }
            }
            .buttonStyle(.plain)
            .accessibilityLabel(L10n.homeviewmodelFormattedValue(String(describing: SpiritFavoritesCopy.kind(item.type)), String(describing: item.title)))
            Button {
                Task { await spirit.toggleFavorite(item.id) }
            } label: {
                Image(systemName: "heart.fill")
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.fuchsia)
                    .frame(width: 48, height: 48)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(L10n.spiritfavoritessheetKaydettiklerindenCikar)
        }
        .padding(.leading, 14)
        .padding(.vertical, 8)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay {
            RoundedRectangle(cornerRadius: 16)
                .stroke(YonababyColor.border, lineWidth: 1)
                .allowsHitTesting(false)
        }
        .accessibilityElement(children: .contain)
    }

    private func empty(_ filter: String) -> some View {
        VStack(spacing: 12) {
            Image(systemName: "heart.fill")
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.fuchsia)
                .frame(width: 72, height: 72)
                .background(YonababyColor.discovery)
                .clipShape(Circle())
                .accessibilityHidden(true)
            Text(SpiritFavoritesCopy.emptyTitle(filter))
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.watchInk)
                .multilineTextAlignment(.center)
            Text(SpiritFavoritesCopy.emptyBody(filter))
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.watchMuted)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
            PrimaryButton(title: L10n.spiritfavoritessheetIcerikleriKesfet) {
                spirit.favoritesOpen = false
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.top, 28)
    }

    private func icon(_ type: String?) -> String {
        switch type {
        case "dua": "ic_hands"
        case "ayet": "ic_book"
        case "editorial": "ic_filiz"
        case "zikir": "ic_beads"
        default: "ic_heart"
        }
    }
}
