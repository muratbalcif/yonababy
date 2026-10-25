import SwiftUI

struct HospitalBagView: View {
    @Bindable var model: HospitalBagViewModel
    @Bindable var guide: GuideViewModel
    var onClose: () -> Void
    @State private var editor: HospitalBagItem?
    @State private var adding = false
    @State private var draftName = ""
    @State private var draftQuantity = "1"
    @State private var draftNote = ""
    @State private var draftCategory = ""
    @State private var guideOpen = false

    private var english: Bool {
        Locale.current.language.languageCode?.identifier == "en"
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Picker(L10n.hospitalbagviewBolum, selection: $model.page) {
                        Text(L10n.hospitalbagviewCantam).tag("mine")
                        Text(L10n.hospitalbagviewHazirListeler).tag("lists")
                        Text(L10n.hospitalbagviewOneriler).tag("guides")
                    }
                    .pickerStyle(.segmented)
                    Button(L10n.hospitalbagviewDogumaHazirlikYazilari) { guideOpen = true }
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.fuchsia)
                        .frame(minHeight: 48)
                    if model.page == "lists" {
                        HospitalBagListsSection(model: model, english: english)
                    } else if model.page == "guides" {
                        HospitalBagGuidesSection(model: model, english: english)
                    } else {
                    progress
                    if let error = model.error {
                        Text(error).font(YonababyFont.body).foregroundStyle(YonababyColor.error)
                    }
                    ForEach(model.bag?.categories ?? []) { category in
                        categoryBlock(category)
                    }
                    Button(L10n.hospitalbagviewUrunEkle) { adding = true }
                        .font(YonababyFont.button)
                        .frame(minHeight: 48)
                    Button(L10n.hospitalbagviewListeyiSifirla) { model.confirmReset = true }
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.muted)
                        .frame(minHeight: 48)
                    }
                }
                .padding(20)
            }
            .background(YonababyColor.background)
            .navigationTitle(L10n.hospitalbagviewDogumCantam)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.hospitalbaglibraryviewGeri, action: onClose)
                }
            }
        }
        .task { await model.load() }
        .fullScreenCover(isPresented: $guideOpen) {
            GuideView(model: guide, slug: "dogum-oncesi-hekim-gorusmesi", onClose: { guideOpen = false })
        }
        .alert(L10n.hospitalbagviewListeyiSifirla, isPresented: $model.confirmReset) {
            Button(L10n.yonababyappVazgec, role: .cancel) {}
            Button(L10n.hospitalbagviewListeyiSifirla, role: .destructive) { Task { await model.reset() } }
        } message: {
            Text(L10n.hospitalbagviewIsaretlerVeEklediginUrunlerSilinirHazirListeYeniden)
        }
        .alert(L10n.hospitalbagviewUrunEkle, isPresented: $adding) {
            TextField(L10n.hospitalbagviewUrunAdi, text: $draftName)
            TextField(L10n.hospitalbagviewMiktar, text: $draftQuantity)
            Button(L10n.yonababyappVazgec, role: .cancel) {}
            Button(L10n.hospitalbagviewKaydet) {
                let category = draftCategory.isEmpty ? model.bag?.categories.first?.id ?? "" : draftCategory
                Task { await model.addCustom(categoryId: category, name: draftName, quantity: Int(draftQuantity) ?? 1) }
            }
        }
        .sheet(item: $editor) { item in
            detail(item)
        }
    }

    private var progress: some View {
        let packed = model.bag?.packedCount ?? 0
        let total = model.bag?.totalCount ?? 0
        return VStack(alignment: .leading, spacing: 8) {
            Text(L10n.hospitalbagviewCantayaKondu(String(describing: packed), String(describing: total)))
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.fuchsia)
            ProgressView(value: total == 0 ? 0 : Double(packed) / Double(total))
                .tint(YonababyColor.fuchsia)
            Text(english ? (model.bag?.disclaimerEn ?? "") : (model.bag?.disclaimerTr ?? ""))
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255))
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .accessibilityElement(children: .combine)
    }

    private func categoryBlock(_ category: HospitalBagCategory) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(english ? category.nameEn : category.nameTr)
                .font(YonababyFont.cardTitle)
                .accessibilityAddTraits(.isHeader)
            if let note = english ? category.descriptionEn : category.descriptionTr, !note.isEmpty {
                Text(note).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            ForEach(category.items, id: \.rowKey) { item in
                itemCard(item)
            }
        }
    }

    private func itemCard(_ item: HospitalBagItem) -> some View {
        let packed = item.status == "PACKED"
        return VStack(alignment: .leading, spacing: 8) {
            Button {
                Task { await model.toggle(item) }
            } label: {
                HStack {
                    Image(systemName: packed ? "checkmark.square.fill" : "square")
                        .foregroundStyle(YonababyColor.fuchsia)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(HospitalBagText.name(item, english: english))
                            .font(YonababyFont.cardTitle)
                            .foregroundStyle(YonababyColor.ink)
                        Text(L10n.hospitalbaglibraryviewFormattedValue(String(describing: english ? item.quantityLabelEn : item.quantityLabelTr), String(describing: HospitalBagText.priority(item.priority, english: english))))
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    Spacer()
                }
            }
            .accessibilityLabel(HospitalBagText.name(item, english: english))
            .accessibilityValue(HospitalBagText.status(item.status, english: english))
            .frame(minHeight: 48)
            if let description = english ? item.descriptionEn : item.descriptionTr, !description.isEmpty {
                Text(description).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            Text(HospitalBagText.status(item.status, english: english))
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.fuchsia)
            HStack {
                ForEach(["TO_BUY", "READY", "PACKED"], id: \.self) { status in
                    Button(HospitalBagText.status(status, english: english)) {
                        Task { await model.setStatus(item, status: status) }
                    }
                    .font(YonababyFont.bodySmall)
                    .frame(minHeight: 44)
                }
            }
            HStack {
                Button(L10n.hospitalbagviewNotVeMiktar) {
                    draftQuantity = String(item.quantity)
                    draftNote = item.note ?? ""
                    editor = item
                }
                Button(L10n.hospitalbagviewListedenKaldir) { Task { await model.remove(item) } }
            }
            .font(YonababyFont.bodySmall)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(packed ? Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255) : YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 22))
    }

    private func detail(_ item: HospitalBagItem) -> some View {
        NavigationStack {
            Form {
                TextField(L10n.hospitalbagviewMiktar, text: $draftQuantity)
                    .keyboardType(.numberPad)
                TextField(L10n.hospitalbagviewNot, text: $draftNote, axis: .vertical)
            }
            .navigationTitle(HospitalBagText.name(item, english: english))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L10n.hospitalbaglibraryviewGeri) { editor = nil } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L10n.hospitalbagviewKaydet) {
                        Task { await model.saveDetails(item, quantity: Int(draftQuantity) ?? 0, note: draftNote) }
                        editor = nil
                    }
                }
            }
        }
    }
}

