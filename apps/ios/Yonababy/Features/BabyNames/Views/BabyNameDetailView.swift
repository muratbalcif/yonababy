import SwiftUI

struct BabyNameDetailView: View {
    @Bindable var detail: BabyNameDetailViewModel
    var currentName: String?
    var saving = false
    var onChoose: () -> Void

    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                VStack(spacing: 8) {
                    Text(detail.card.name)
                        .font(YonababyFont.display)
                        .foregroundStyle(YonababyColor.homePrimary)
                        .multilineTextAlignment(.center)
                        .accessibilityAddTraits(.isHeader)
                    if let gender = detail.genderText {
                        Text(gender).font(YonababyFont.body).foregroundStyle(YonababyColor.homeTextSecondary)
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 40)
                .padding(.horizontal, 16)
                .homeSurface(radius: 26)
                if let meaning = detail.card.meaning?.nilIfEmpty {
                    labeled(L10n.babynamedetailviewAnlam, meaning)
                }
                if let origin = detail.card.origin?.nilIfEmpty {
                    labeled(L10n.babynamedetailviewKoken, origin)
                }
                if !detail.card.traitNames.isEmpty {
                    labeled(L10n.namesCagristirdiklari, detail.card.traitNames.joined(separator: " · "))
                }
            }
            .padding(16)
        }
        .safeAreaInset(edge: .bottom) { actions }
        .background(BabyNameFlowView.backdrop)
        .navigationTitle(detail.card.name)
        .navigationBarTitleDisplayMode(.inline)
    }

    private var actions: some View {
        let chosen = detail.card.name == currentName
        return VStack(spacing: 8) {
            if let notice = detail.notice {
                Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.error)
            }
            SecondaryButton(title: detail.card.favorited ? L10n.namesBegendiklerimdenCikar : L10n.namesBegendiklerimeEkle, enabled: !detail.busy) {
                Task { await detail.toggleFavorite() }
            }
            PrimaryButton(title: chosen ? L10n.namesBebegiminIsmi : L10n.namesBebegiminIsmiOlsun, enabled: !chosen && !saving, action: onChoose)
        }
        .padding(16)
        .background(YonababyColor.homeBackground)
    }

    private func labeled(_ title: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText)
            Text(value).font(YonababyFont.body).foregroundStyle(YonababyColor.homeTextSecondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
        .homeSurface(radius: 18)
        .accessibilityElement(children: .combine)
    }
}
