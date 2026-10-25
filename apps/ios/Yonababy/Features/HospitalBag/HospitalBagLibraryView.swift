import SwiftUI

struct HospitalBagListsSection: View {
    @Bindable var model: HospitalBagViewModel
    var english: Bool
    @State private var selected: Set<String> = []

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            if let notice = model.notice {
                Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.fuchsia)
            }
            if let error = model.listsError {
                Text(error).font(YonababyFont.body).foregroundStyle(YonababyColor.error)
            }
            if let detail = model.openList {
                detailView(detail)
            } else if model.busy && model.lists.isEmpty {
                Text(L10n.hospitalbaglibraryviewYukleniyor).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
            } else if model.lists.isEmpty && model.listsError == nil {
                Text(L10n.hospitalbaglibraryviewHazirListeYok).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
            } else {
                ForEach(model.lists) { list in
                    listCard(list)
                }
            }
        }
    }

    private func listCard(_ list: HospitalBagList) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(english ? list.titleEn : list.titleTr).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
            if let note = english ? list.descriptionEn : list.descriptionTr, !note.isEmpty {
                Text(note).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            Text(L10n.hospitalbaglibraryviewUrun(String(describing: list.itemCount))).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            HStack {
                Button(L10n.hospitalbaglibraryviewOnizleme) { Task { await model.openList(code: list.code) } }
                Button(L10n.hospitalbaglibraryviewCantamaEkle) { Task { await model.applyList(code: list.code, itemIds: nil) } }
            }
            .font(YonababyFont.button)
            .foregroundStyle(YonababyColor.fuchsia)
            .frame(minHeight: 48)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255))
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private func detailView(_ detail: HospitalBagListDetail) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Button(L10n.hospitalbaglibraryviewGeri) { model.openList = nil }
                .frame(minHeight: 48)
            Text(english ? detail.titleEn : detail.titleTr).font(YonababyFont.cardTitle)
            ForEach(detail.items) { item in
                Button {
                    if selected.contains(item.id) { selected.remove(item.id) } else { selected.insert(item.id) }
                } label: {
                    HStack(alignment: .top) {
                        Image(systemName: selected.contains(item.id) ? "checkmark.square.fill" : "square")
                            .foregroundStyle(YonababyColor.fuchsia)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(english ? item.nameEn : item.nameTr).font(YonababyFont.body).foregroundStyle(YonababyColor.ink)
                            Text(L10n.hospitalbaglibraryviewFormattedValue(String(describing: english ? item.quantityLabelEn : item.quantityLabelTr), String(describing: HospitalBagText.priority(item.priority, english: english))))
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                }
                .frame(minHeight: 48)
            }
            Button(L10n.hospitalbaglibraryviewSecilenleriEkle) {
                Task { await model.applyList(code: detail.code, itemIds: Array(selected)) }
            }
            .disabled(selected.isEmpty)
            .font(YonababyFont.button)
            .foregroundStyle(YonababyColor.fuchsia)
            .frame(minHeight: 48)
        }
        .task(id: detail.code) { selected = Set(detail.items.map(\.id)) }
    }
}

struct HospitalBagGuidesSection: View {
    var model: HospitalBagViewModel
    var english: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            if let error = model.guidesError {
                Text(error).font(YonababyFont.body).foregroundStyle(YonababyColor.error)
            }
            if model.busy && model.guides.isEmpty {
                Text(L10n.hospitalbaglibraryviewYukleniyor).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
            } else if model.guides.isEmpty && model.guidesError == nil {
                Text(L10n.hospitalbaglibraryviewOneriYok).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
            } else {
                ForEach(model.guides) { guide in
                    VStack(alignment: .leading, spacing: 6) {
                        Text(english ? guide.titleEn : guide.titleTr).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                        Text(english ? guide.bodyEn : guide.bodyTr).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255))
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                }
            }
        }
    }
}
