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
                    notice = editing == nil ? "Zikir eklendi." : "Zikir güncellendi."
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
                    Section("Önerilenler") {
                        ForEach(DhikrCatalog.names, id: \.self) { name in
                            Button(name) {
                                dhikr.choose(name)
                                dismiss()
                            }
                            .foregroundStyle(YonababyColor.ink)
                            .accessibilityLabel(name)
                        }
                    }
                    Section("Benim Zikirlerim") {
                        if dhikr.saved.customs.isEmpty {
                            Text("Henüz kendi zikrini eklemedin.")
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
                                        Text("\(item.defaultTarget) hedef")
                                            .font(YonababyFont.bodySmall)
                                            .foregroundStyle(YonababyColor.muted)
                                    }
                                }
                                .accessibilityLabel("\(item.name), \(item.defaultTarget) hedef")
                                Spacer()
                                Menu {
                                    Button("Zikri kullan") {
                                        dhikr.useCustom(item.id)
                                        dismiss()
                                    }
                                    Button("Düzenle") { editing = item }
                                    Button("Sil", role: .destructive) { pendingDelete = item }
                                } label: {
                                    Image(systemName: "ellipsis")
                                        .frame(width: 44, height: 44)
                                }
                                .accessibilityLabel("Zikir işlemleri")
                            }
                        }
                    }
                }
                .navigationTitle("Zikri seç")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Kapat") { dismiss() }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Ekle") { creating = true }
                            .accessibilityLabel("Kendi zikrimi ekle")
                    }
                }
                .alert("Bu zikri silmek istiyor musun?", isPresented: Binding(
                    get: { pendingDelete != nil },
                    set: { if !$0 { pendingDelete = nil } }
                )) {
                    Button("Vazgeç", role: .cancel) { pendingDelete = nil }
                    Button("Sil", role: .destructive) {
                        if let pendingDelete { dhikr.deleteCustom(pendingDelete.id) }
                        pendingDelete = nil
                    }
                } message: {
                    Text("Bu işlem zikir listesinden kaldırır. Geçmiş zikir kayıtların silinmez.")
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
            TextField("Zikir adı", text: $name)
                .accessibilityLabel("Zikir adı")
            Picker("Hedef", selection: $target) {
                ForEach(DhikrCatalog.targets, id: \.self) { Text("\($0)").tag($0) }
            }
            if let notice {
                Text(notice).foregroundStyle(YonababyColor.ink)
            }
        }
        .navigationTitle(editing == nil ? "Yeni zikir" : "Zikri düzenle")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button("Vazgeç", action: onCancel)
            }
            ToolbarItem(placement: .confirmationAction) {
                Button("Kaydet") {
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
                Section("Bugün") {
                    Text("\(DhikrPolicy.today(saved, day: IstanbulDay.key(for: Date())))")
                        .font(YonababyFont.heroTitle)
                }
                Section("Son 7 gün") {
                    ForEach(DhikrPolicy.weekBars(saved.days, today: Date())) { bar in
                        HStack {
                            Text(bar.label).foregroundStyle(YonababyColor.muted)
                            Spacer()
                            Text("\(bar.total)").foregroundStyle(YonababyColor.ink)
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
                if !saved.history.isEmpty {
                    Section("Geçmiş") {
                        ForEach(saved.history.suffix(8).reversed()) { record in
                            Text("\(record.dhikrName)  \(record.count) / \(record.target)")
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                }
            }
            .navigationTitle("Geçmiş")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Kapat") { dismiss() }
                }
            }
        }
    }
}
