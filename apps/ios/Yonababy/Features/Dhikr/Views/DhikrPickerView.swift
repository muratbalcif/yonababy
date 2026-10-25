import SwiftUI

struct DhikrPickerView: View {
    @Bindable var dhikr: DhikrViewModel
    @Environment(\.dismiss) private var dismiss
    @State private var creating = false
    @State private var editing: CustomDhikr?
    @State private var notice = ""
    @State private var pendingDelete: CustomDhikr?

    var body: some View {
        NavigationStack {
            if creating || editing != nil {
                DhikrCustomForm(editing: editing) { name, target in
                    let error = dhikr.saveCustom(name: name, target: target, id: editing?.id)
                    if let error {
                        notice = error
                        return error
                    }
                    notice = editing == nil ? L10n.dhikrpickerviewZikirEklendi : L10n.dhikrpickerviewZikirGuncellendi
                    creating = false
                    editing = nil
                    return nil
                } onCancel: {
                    creating = false
                    editing = nil
                }
            } else {
                List {
                    if !notice.isEmpty {
                        Text(notice).foregroundStyle(YonababyColor.accent)
                    }
                    Section(L10n.dhikrpickerviewOnerilenler) {
                        ForEach(DhikrCatalog.names, id: \.self) { name in
                            Button(DhikrClockRules.displayName(name)) {
                                dhikr.choose(name)
                                dismiss()
                            }
                            .foregroundStyle(YonababyColor.ink)
                            .accessibilityLabel(DhikrClockRules.displayName(name))
                        }
                    }
                    Section(L10n.dhikrpickerviewBenimZikirlerim) {
                        if dhikr.saved.customs.isEmpty {
                            Text(L10n.dhikrpickerviewHenuzKendiZikriniEklemedin)
                                .foregroundStyle(YonababyColor.muted)
                        }
                        ForEach(dhikr.saved.customs) { item in
                            HStack {
                                Button {
                                    dhikr.useCustom(item.id)
                                    dismiss()
                                } label: {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(item.name).foregroundStyle(YonababyColor.ink)
                                        Text(L10n.dhikrpickerviewHedef(String(describing: item.defaultTarget)))
                                            .font(YonababyFont.bodySmall)
                                            .foregroundStyle(YonababyColor.muted)
                                    }
                                }
                                .accessibilityLabel(L10n.dhikrpickerviewHedef1a66c7(String(describing: item.name), String(describing: item.defaultTarget)))
                                Spacer()
                                Menu {
                                    Button(L10n.dhikrpickerviewZikriKullan) {
                                        dhikr.useCustom(item.id)
                                        dismiss()
                                    }
                                    Button(L10n.babyworldviewDuzenle) { editing = item }
                                    Button(L10n.journalflowviewSil, role: .destructive) { pendingDelete = item }
                                } label: {
                                    Image(systemName: "ellipsis")
                                        .frame(width: 44, height: 44)
                                }
                                .accessibilityLabel(L10n.dhikrpickerviewZikirIslemleri)
                            }
                        }
                    }
                }
                .navigationTitle(L10n.dhikrpickerviewZikriSec)
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(L10n.guideviewKapat) { dismiss() }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        Button(L10n.dhikrpickerviewEkle) { creating = true }
                            .accessibilityLabel(L10n.dhikrpickerviewKendiZikrimiEkle)
                    }
                }
                .alert(L10n.dhikrpickerviewBuZikriSilmekIstiyorMusun, isPresented: Binding(
                    get: { pendingDelete != nil },
                    set: { if !$0 { pendingDelete = nil } }
                )) {
                    Button(L10n.yonababyappVazgec, role: .cancel) { pendingDelete = nil }
                    Button(L10n.journalflowviewSil, role: .destructive) {
                        if let pendingDelete { dhikr.deleteCustom(pendingDelete.id) }
                        pendingDelete = nil
                    }
                } message: {
                    Text(L10n.dhikrpickerviewBuIslemZikirListesindenKaldirirGecmisZikirKayitlarin)
                }
            }
        }
    }
}

private struct DhikrCustomForm: View {
    var editing: CustomDhikr?
    var onSave: (String, Int) -> String?
    var onCancel: () -> Void
    @State private var name = ""
    @State private var target = 33
    @State private var notice: String?

    var body: some View {
        Form {
            TextField(L10n.dhikrpickerviewZikirAdi, text: $name)
                .accessibilityLabel(L10n.dhikrpickerviewZikirAdi)
            Picker(L10n.dhikrpickerviewHedefdfb4bb, selection: $target) {
                ForEach(DhikrCatalog.targets, id: \.self) { Text(L10n.commonNumber(String(describing: $0))).tag($0) }
            }
            if let notice {
                Text(notice).foregroundStyle(YonababyColor.ink)
            }
        }
        .navigationTitle(editing == nil ? L10n.dhikrpickerviewYeniZikir : L10n.dhikrpickerviewZikriDuzenle)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button(L10n.yonababyappVazgec, action: onCancel)
            }
            ToolbarItem(placement: .confirmationAction) {
                Button(L10n.hospitalbagviewKaydet) {
                    notice = onSave(name, target)
                }
            }
        }
        .onAppear {
            name = editing?.name ?? ""
            target = editing?.defaultTarget ?? 33
        }
    }
}

struct DhikrHistoryView: View {
    var saved: DhikrSaved
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                Section(L10n.inboxviewBugun) {
                    Text(L10n.dhikrpickerviewFormattedValue(String(describing: DhikrPolicy.today(saved, day: IstanbulDay.key(for: Date())))))
                        .font(YonababyFont.heroTitle)
                }
                Section(L10n.dhikrpickerviewSon7Gun) {
                    ForEach(DhikrPolicy.weekBars(saved.days, today: Date())) { bar in
                        HStack {
                            Text(bar.label).foregroundStyle(YonababyColor.muted)
                            Spacer()
                            Text(L10n.commonNumber(String(describing: bar.total))).foregroundStyle(YonababyColor.ink)
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
                if !saved.history.isEmpty {
                    Section(L10n.dhikrpickerviewGecmis) {
                        ForEach(saved.history.suffix(8).reversed()) { record in
                            Text(L10n.dhikrpickerviewFormattedValue27a59a(String(describing: DhikrClockRules.displayName(record.dhikrName)), String(describing: record.count), String(describing: record.target)))
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                }
            }
            .navigationTitle(L10n.dhikrpickerviewGecmis)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.guideviewKapat) { dismiss() }
                }
            }
        }
    }
}
