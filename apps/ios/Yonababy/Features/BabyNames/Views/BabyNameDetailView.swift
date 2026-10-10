import SwiftUI

struct BabyNameDetailView: View {
    @Bindable var detail: BabyNameDetailViewModel
    var currentName: String?
    var onChoose: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(detail.card.name)
                    .font(.largeTitle.weight(.semibold))
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                if let gender = detail.genderText {
                    Text(gender).font(.body).foregroundStyle(YonababyColor.muted)
                }
                if let meaning = detail.card.meaning?.nilIfEmpty {
                    labeled("Anlam", meaning)
                }
                if let origin = detail.card.origin?.nilIfEmpty {
                    labeled("Köken", origin)
                }
                if !detail.marks.isEmpty {
                    Text(detail.marks.joined(separator: "  "))
                        .font(.body)
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityLabel(detail.card.traitNames.joined(separator: ", "))
                }
                if let callout = detail.card.callout?.nilIfEmpty {
                    Text(callout).font(.body).foregroundStyle(YonababyColor.ink)
                }
                Button(detail.card.favorited ? "Favoriden çıkar" : "Favoriye ekle") {
                    Task { await detail.toggleFavorite() }
                }
                .font(.body.weight(.semibold))
                .frame(minHeight: 44)
                .foregroundStyle(YonababyColor.accent)
                .disabled(detail.busy)
                if let notice = detail.notice {
                    Text(notice).font(.body).foregroundStyle(YonababyColor.error)
                }
                SecondaryButton(
                    title: currentName?.nilIfEmpty == nil ? "Bu ismi seç" : "Bu isimle değiştir",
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
            Text(title).font(.caption.weight(.semibold)).foregroundStyle(YonababyColor.muted)
            Text(value).font(.body).foregroundStyle(YonababyColor.ink)
        }
        .accessibilityElement(children: .combine)
    }
}
