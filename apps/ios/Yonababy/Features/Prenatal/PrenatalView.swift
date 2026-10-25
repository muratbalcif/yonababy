import SwiftUI
import UniformTypeIdentifiers

struct PrenatalView: View {
    @Bindable var model: PrenatalViewModel
    @Bindable var guide: GuideViewModel
    var onClose: () -> Void
    @State private var selected: PrenatalItem?
    @State private var adding = false
    @State private var draftName = ""
    @State private var guideSlug: String?

    private var english: Bool {
        Locale.current.language.languageCode?.identifier == "en"
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    weekCard
                    if let error = model.error {
                        Text(error).font(YonababyFont.body).foregroundStyle(YonababyColor.fuchsia)
                    }
                    section("Yaklaşan kontroller", model.board?.upcoming ?? [])
                    section("Randevu verilenler", model.board?.scheduled ?? [])
                    section("Hekim önerileri", model.board?.doctorRecommended ?? [])
                    section("Sonuç bekleyenler", model.board?.resultPending ?? [])
                    section("Kontrol takvimi", model.board?.calendar ?? [])
                    section("Tamamlananlar", model.board?.completed ?? [])
                    Button("Yeni kontrol ekle") { adding = true }
                        .font(YonababyFont.button)
                        .frame(minHeight: 48)
                        .accessibilityLabel("Yeni kontrol ekle")
                }
                .padding(20)
            }
            .background(Color.white)
            .navigationTitle("Tahlil ve Kontrollerim")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Geri", action: onClose).accessibilityLabel("Geri")
                }
            }
            .sheet(item: $selected) { item in
                PrenatalDetail(
                    item: item,
                    english: english,
                    onSave: { body in Task { await model.save(item, body) } },
                    onGuide: { slug in
                        selected = nil
                        guideSlug = slug
                    },
                    onFile: { data, type in Task { await model.attach(item, bytes: data, contentType: type) } }
                )
            }
            .alert("Yeni kontrol ekle", isPresented: $adding) {
                TextField("Kontrol adı", text: $draftName)
                Button("Kaydet") {
                    let name = draftName
                    draftName = ""
                    Task { await model.addCustom(name) }
                }
                Button("Vazgeç", role: .cancel) { draftName = "" }
            }
            .fullScreenCover(isPresented: Binding(get: { guideSlug != nil }, set: { if !$0 { guideSlug = nil } })) {
                GuideView(model: guide, slug: guideSlug, onClose: { guideSlug = nil })
            }
        }
        .task { await model.load() }
    }

    private var weekCard: some View {
        VStack(alignment: .leading, spacing: 6) {
            if let week = model.board?.week {
                Text("\(week). hafta, \(model.board?.day ?? 0). gün")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.fuchsia)
            } else {
                Text("Gebelik günü henüz yok")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.fuchsia)
            }
            Text(english ? (model.board?.disclaimerEn ?? "") : (model.board?.disclaimerTr ?? ""))
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255))
        .clipShape(RoundedRectangle(cornerRadius: 22))
    }

    @ViewBuilder
    private func section(_ title: String, _ rows: [PrenatalItem]) -> some View {
        if !rows.isEmpty {
            Text(title).font(YonababyFont.cardTitle).accessibilityAddTraits(.isHeader)
            ForEach(rows) { item in
                Button { selected = item } label: {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(PrenatalText.title(item, english: english)).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                        Text(PrenatalText.status(item.status, english: english)).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.fuchsia)
                    }
                    .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
                    .padding(16)
                    .background(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255))
                    .clipShape(RoundedRectangle(cornerRadius: 22))
                }
                .accessibilityLabel(PrenatalText.title(item, english: english))
            }
        }
    }
}

private struct PrenatalDetail: View {
    var item: PrenatalItem
    var english: Bool
    var onSave: (PrenatalWrite) -> Void
    var onGuide: (String) -> Void
    var onFile: (Data, String) -> Void
    @State private var status: String
    @State private var appointment = ""
    @State private var doctor = ""
    @State private var hospital = ""
    @State private var notes = ""
    @State private var remind = false
    @State private var reminder = ""
    @State private var picking = false

    init(item: PrenatalItem, english: Bool, onSave: @escaping (PrenatalWrite) -> Void, onGuide: @escaping (String) -> Void, onFile: @escaping (Data, String) -> Void) {
        self.item = item
        self.english = english
        self.onSave = onSave
        self.onGuide = onGuide
        self.onFile = onFile
        _status = State(initialValue: item.status)
        _appointment = State(initialValue: item.appointmentAt ?? "")
        _doctor = State(initialValue: item.doctorName ?? "")
        _hospital = State(initialValue: item.hospitalName ?? "")
        _notes = State(initialValue: item.notes ?? "")
        _remind = State(initialValue: item.reminderEnabled)
        _reminder = State(initialValue: item.reminderAt ?? "")
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text(PrenatalText.purpose(item, english: english))
                    Text(PrenatalText.kind(item.testKind, english: english)).foregroundStyle(YonababyColor.fuchsia)
                    Text(PrenatalText.screening(item, english: english))
                    if let source = item.sourceName {
                        Text("Kaynak: \(source) \(item.guidelineVersion ?? "")")
                    }
                    if let slug = item.guideSlug {
                        Button("İlgili yazıyı oku") { onGuide(slug) }
                            .frame(minHeight: 48)
                    }
                }
                TextField("Durum", text: $status)
                TextField("Randevu", text: $appointment)
                TextField("Hekim", text: $doctor)
                TextField("Kurum", text: $hospital)
                TextField("Kişisel not", text: $notes, axis: .vertical)
                Toggle("Hatırlatma", isOn: $remind)
                if remind {
                    TextField("Hatırlatma zamanı", text: $reminder)
                }
                Text("Yüklenen belge: \(item.attachmentCount)")
                if item.recordId != nil {
                    Button("Sonuç belgesi yükle") { picking = true }
                }
            }
            .navigationTitle(PrenatalText.title(item, english: english))
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Kaydet") {
                        onSave(PrenatalWrite(
                            status: status,
                            appointmentAt: appointment.nilIfEmpty,
                            completedAt: item.completedAt,
                            doctorName: doctor.nilIfEmpty,
                            hospitalName: hospital.nilIfEmpty,
                            notes: notes.nilIfEmpty,
                            reminderEnabled: remind && !appointment.isEmpty,
                            reminderAt: remind ? reminder.nilIfEmpty : nil
                        ))
                    }
                }
            }
            .fileImporter(isPresented: $picking, allowedContentTypes: [.pdf, .jpeg, .png]) { result in
                guard case .success(let url) = result, url.startAccessingSecurityScopedResource() else { return }
                defer { url.stopAccessingSecurityScopedResource() }
                guard let data = try? Data(contentsOf: url) else { return }
                let type = UTType(filenameExtension: url.pathExtension)?.preferredMIMEType ?? "application/octet-stream"
                onFile(data, type)
            }
        }
    }
}
