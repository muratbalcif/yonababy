import SwiftUI

struct BabyNameDetailView: View {
    @Bindable var detail: BabyNameDetailViewModel
    var currentName: String?
    var onChoose: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(detail.card.name)
                    .font(YonababyFont.display)
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                if let gender = detail.genderText {
                    Text(gender).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
                }
                if let meaning = detail.card.meaning?.nilIfEmpty {
                    labeled(L10n.babynamedetailviewAnlam, meaning)
                }
                if let origin = detail.card.origin?.nilIfEmpty {
                    labeled(L10n.babynamedetailviewKoken, origin)
                }
                if !detail.marks.isEmpty {
                    Text(detail.marks.joined(separator: "  "))
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityLabel(detail.card.traitNames.joined(separator: ", "))
                }
                if let callout = detail.card.callout?.nilIfEmpty {
                    Text(callout).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.ink)
                }
                Button(detail.card.favorited ? L10n.babynameresultsviewFavoridenCikar : L10n.babynameresultsviewFavoriyeEkle) {
                    Task { await detail.toggleFavorite() }
                }
                .font(YonababyFont.cardTitle)
                .frame(minHeight: 44)
                .foregroundStyle(YonababyColor.accent)
                .disabled(detail.busy)
                if let notice = detail.notice {
                    Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                }
                SecondaryButton(
                    title: currentName?.nilIfEmpty == nil ? L10n.babynameresultsviewBuIsmiSec : L10n.babynameresultsviewBuIsimleDegistir,
                    enabled: !detail.busy,
                    action: onChoose
                )
            }
            .padding(20)
        }
        .background(YonababyColor.background)
        .navigationTitle(detail.card.name)
        .navigationBarTitleDisplayMode(.inline)
    }

    private func labeled(_ title: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(YonababyFont.badge).foregroundStyle(YonababyColor.muted)
            Text(value).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.ink)
        }
        .accessibilityElement(children: .combine)
    }
}
