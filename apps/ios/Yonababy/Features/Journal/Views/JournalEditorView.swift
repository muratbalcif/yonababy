import PhotosUI
import SwiftUI
import UIKit

struct JournalEditorView: View {
    @Bindable var editor: JournalEditorViewModel
    @Bindable var photos: JournalPhotoModel
    var babyName: String?
    var onSave: () -> Void
    var onClose: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                ViewThatFits(in: .horizontal) {
                    HStack { dateControl; typeControl }
                    VStack(alignment: .leading) { dateControl; typeControl }
                }
                TextField(L10n.journalwritingOptionalTitle, text: $editor.title, axis: .vertical)
                    .font(YonababyFont.sectionTitle)
                    .focused($writingFocused)
                    .accessibilityIdentifier("journal.title")
                if editor.title.trimmingCharacters(in: .whitespacesAndNewlines).utf16.count > 120 {
                    Text(L10n.communitycopyBaslikEnFazla120KarakterOlabilir)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.error)
                }
                TextField(editor.entryType == "letter" ? JournalCopy.letterHeading(babyName) : L10n.journaleditorviewAklindanGecenleriBurayaYaz, text: $editor.body, axis: .vertical)
                    .lineLimit(12...30)
                    .font(YonababyFont.bodyLarge)
                    .lineSpacing(8)
                    .focused($writingFocused)
                    .accessibilityIdentifier("journal.body")
                HStack {
                    Button { editor.undoText() } label: {
                        Label(L10n.journalwritingUndo, systemImage: "arrow.uturn.backward").labelStyle(.iconOnly)
                    }.disabled(!editor.canUndoText || editor.busy)
                    Button { editor.redoText() } label: {
                        Label(L10n.journalwritingRedo, systemImage: "arrow.uturn.forward").labelStyle(.iconOnly)
                    }.disabled(!editor.canRedoText || editor.busy)
                    Spacer()
                    Text(L10n.journalwritingCount(String(editor.bodyCount)))
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(editor.bodyCount > 4000 ? YonababyColor.error : YonababyColor.muted)
                }
                .buttonStyle(.bordered)
                .controlSize(.large)
                Button(L10n.journalwritingPreview) { writingFocused = false; previewPresented = true }
                    .frame(minHeight: 44)
                DisclosureGroup(isExpanded: $moodExpanded) {
                    feelingRow
                } label: {
                    Text(editor.mood.flatMap { JournalCopy.moodLabel($0) } ?? L10n.journalwritingMood)
                        .frame(minHeight: 44)
                }
                DisclosureGroup(isExpanded: $inspirationExpanded) {
                    JournalInspirationView(text: $editor.body, busy: editor.busy || photos.busy)
                } label: {
                    Text(L10n.journalinspirationviewYazmayaIlhamAl).frame(minHeight: 44)
                }
                Text(JournalCopy.disclaimer)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                photoSection
                if let notice = editor.notice {
                    Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                }
                if editor.busy {
                    ProgressView(L10n.journaldetailviewKaydediliyor)
                }
            }
            .padding(20)
        }
        .safeAreaInset(edge: .top, spacing: 0) { editorBar }
        .toolbar {
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button(L10n.journalwritingDone) { writingFocused = false }
            }
        }
        .sheet(isPresented: $previewPresented) { preview }
        .scrollDismissesKeyboard(.interactively)
        .background(YonababyColor.white)
        .onChange(of: photoItems) { _, items in
            guard !items.isEmpty else { return }
            let ticket = photos.beginPreparingSelection()
            Task {
                defer { photos.finishPreparingSelection(ticket) }
                for item in items {
                    let data = try? await item.loadTransferable(type: Data.self)
                    guard ticket == photos.selectionGeneration else { return }
                    guard let data, let jpeg = UIImage(data: data)?.jpegData(compressionQuality: 0.9) else {
                        photos.notice = JournalCopy.photoKept
                        continue
                    }
                    photos.stage(jpeg, selection: ticket)
                }
                photoItems = []
            }
        }
        .task(id: editor.existing?.id) {
            if let id = editor.existing?.id {
                await photos.refresh(entryId: id)
            }
        }
    }

    @ViewBuilder
    private var photoSection: some View {
        Text(photos.summary.isEmpty ? JournalCopy.photoWithSave : photos.summary)
            .font(YonababyFont.bodySmall)
            .foregroundStyle(YonababyColor.ink)
        Text(L10n.journaleditorviewFotografVeUltrasonAyniHakkaGirerBirAnida)
            .font(YonababyFont.bodySmall)
            .foregroundStyle(YonababyColor.muted)
        let chosen = photos.sent + photos.queued
        if !chosen.isEmpty {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(Array(chosen.enumerated()), id: \.offset) { _, data in
                        if let image = UIImage(data: data) {
                            Image(uiImage: image)
                                .resizable()
                                .scaledToFill()
                                .frame(width: 72, height: 72)
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                                .accessibilityLabel(L10n.journaleditorviewSecilenFotograf)
                        }
                    }
                }
            }
        }
        Button {
            Task { await photos.requestPicker(entryId: editor.existing?.id) }
        } label: {
            Text(photos.pickerNeedsReward ? L10n.journaleditorviewReklamIzleFotografEkle : L10n.journaleditorviewFotografVeyaUltrasonSec)
                .frame(maxWidth: .infinity, minHeight: 44)
        }
        .buttonStyle(.bordered)
        .disabled(photoRoom == 0 || photos.busy || editor.busy)
        .photosPicker(isPresented: $photos.pickerPresented, selection: $photoItems, maxSelectionCount: 1, matching: .images)
        .alert(L10n.journaleditorviewBirFotografDahaEkle, isPresented: $photos.confirmPhotoReward) {
            Button(L10n.journaleditorviewReklamIzleFotografEkle) {
                Task { await photos.approvePhotoReward() }
            }
            Button(L10n.yonababyappVazgec, role: .cancel) { photos.cancelPhotoReward() }
        } message: {
            Text(L10n.journaleditorviewBuAniyaIkinciVeSonrakiFotograflariEklemekIcin)
        }
        if photos.pending != nil {
            Text(L10n.journaleditorviewSecilenGorsellerKaydetIleYuklenirKaydederkenYenidenReklam)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
        }
        if let notice = photos.notice {
            Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
        }
    }

    @State private var photoItems: [PhotosPickerItem] = []

    private var photoRoom: Int {
        let slots = photos.allowance?.entryPhotoRemaining ?? 3
        return max(0, slots - photos.queued.count)
    }

    @FocusState private var writingFocused: Bool
    @State private var moodExpanded = false
    @State private var inspirationExpanded = false
    @State private var previewPresented = false

    private var earliestDate: Date {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul")!
        return calendar.date(from: DateComponents(year: 1900, month: 1, day: 1))!
    }

    private var dateControl: some View {
        DatePicker(L10n.journaleditorviewAniTarihi,
                   selection: Binding(get: { editor.selectedDate }, set: { editor.selectedDate = $0 }),
                   in: earliestDate...Date(), displayedComponents: .date)
            .labelsHidden()
            .frame(minHeight: 44)
            .environment(\.timeZone, TimeZone(identifier: "Europe/Istanbul")!)
            .accessibilityLabel(L10n.journaleditorviewAniTarihi)
            .accessibilityIdentifier("journal.date")
    }

    private var typeControl: some View {
        Picker(L10n.journalwritingKind, selection: $editor.entryType) {
            ForEach(JournalCopy.composerTypes(current: editor.entryType), id: \.self) { type in
                Text(JournalCopy.typeLabel(type)).tag(type)
            }
        }
        .pickerStyle(.menu)
        .frame(minHeight: 44)
    }

    private var editorBar: some View {
        HStack(spacing: 12) {
            Button(action: onClose) {
                Label(L10n.guideviewKapat, systemImage: "xmark").labelStyle(.iconOnly)
                    .frame(minWidth: 44, minHeight: 44)
            }.disabled(editor.busy)
            Text(editor.existing == nil ? L10n.journalwritingNew : L10n.journaleditorviewAniyiDuzenle)
                .font(YonababyFont.cardTitle).accessibilityAddTraits(.isHeader)
            Spacer(minLength: 0)
            Button(L10n.hospitalbagviewKaydet, action: onSave)
                .buttonStyle(.borderedProminent)
                .frame(minHeight: 44)
                .disabled(!editor.canSave() || editor.busy || photos.busy || photos.confirmPhotoReward || photos.pickerPresented)
        }
        .tint(YonababyColor.fuchsia)
        .padding(.horizontal, 12)
        .background(YonababyColor.white)
    }

    private var preview: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    Text(JournalCopy.dateLabel(editor.entryDate)).font(YonababyFont.bodySmall)
                    if !editor.title.isEmpty {
                        Text(editor.title).font(YonababyFont.sectionTitle)
                    }
                    if let mood = JournalCopy.moodLabel(editor.mood) {
                        Text(mood).font(YonababyFont.badge)
                    }
                    Text(editor.body.isEmpty ? L10n.journalwritingPreviewEmpty : editor.body)
                        .font(YonababyFont.bodyLarge).lineSpacing(8).textSelection(.enabled)
                    ForEach(Array((photos.sent + photos.queued).enumerated()), id: \.offset) { _, data in
                        if let image = UIImage(data: data) {
                            Image(uiImage: image).resizable().scaledToFit()
                                .accessibilityLabel(L10n.journaleditorviewSecilenFotograf)
                        }
                    }
                }.frame(maxWidth: .infinity, alignment: .leading).padding(20)
            }
            .navigationTitle(L10n.journalwritingPreview)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button(L10n.journalwritingClosePreview) { previewPresented = false } }
        }
    }

    private var feelingRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(JournalCopy.feelings, id: \.self) { feeling in
                    choice(JournalCopy.moodLabel(feeling) ?? feeling, selected: editor.mood == feeling) {
                        editor.mood = editor.mood == feeling ? nil : feeling
                    }
                }
            }
        }
    }

    private func choice(_ title: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(title, action: action)
            .font(selected ? YonababyFont.button : YonababyFont.body)
            .padding(.horizontal, 14)
            .frame(minHeight: 44)
            .foregroundStyle(selected ? YonababyColor.fuchsia : YonababyColor.ink)
            .background(selected ? YonababyColor.fuchsiaWash : YonababyColor.white)
            .clipShape(RoundedRectangle(cornerRadius: 20))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(selected ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1))
            .accessibilityAddTraits(selected ? .isSelected : [])
    }
}
