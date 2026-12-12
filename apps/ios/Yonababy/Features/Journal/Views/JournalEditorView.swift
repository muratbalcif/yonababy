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
            VStack(alignment: .leading, spacing: 12) {
                ViewThatFits(in: .horizontal) {
                    HStack { dateControl; Spacer(minLength: 8); typeControl }
                    VStack(alignment: .leading) { dateControl; typeControl }
                }
                writingCard
                VStack(alignment: .leading, spacing: 8) {
                    Text(L10n.journalwritingMood).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText)
                    feelingRow
                }
                .journalCard()
                DisclosureGroup(isExpanded: $inspirationExpanded) {
                    JournalInspirationView(text: $editor.body, busy: editor.busy || photos.busy)
                } label: {
                    Text(L10n.journalinspirationviewYazmayaIlhamAl)
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.homeText)
                        .frame(minHeight: 44)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 6)
                .homeSurface(radius: 20)
                VStack(alignment: .leading, spacing: 8) { photoSection }.journalCard()
                if let notice = editor.notice {
                    Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                }
                if editor.busy {
                    ProgressView(L10n.journaldetailviewKaydediliyor)
                }
                Text(JournalCopy.disclaimer)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
            }
            .padding(16)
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
        .background(JournalBackdrop())
        .tint(YonababyColor.homePrimary)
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

    private var writingCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            TextField(L10n.journalwritingOptionalTitle, text: $editor.title, axis: .vertical)
                .font(YonababyFont.homeSection)
                .focused($writingFocused)
                .accessibilityIdentifier("journal.title")
            if editor.title.trimmingCharacters(in: .whitespacesAndNewlines).utf16.count > 120 {
                Text(L10n.communitycopyBaslikEnFazla120KarakterOlabilir)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.error)
            }
            YonababyColor.homeSurfacePink.frame(height: 1)
            TextField(editor.entryType == "letter" ? JournalCopy.letterHeading(babyName) : L10n.journaleditorviewAklindanGecenleriBurayaYaz, text: $editor.body, axis: .vertical)
                .lineLimit(8...30)
                .font(YonababyFont.bodyLarge)
                .lineSpacing(8)
                .focused($writingFocused)
                .accessibilityIdentifier("journal.body")
            HStack(spacing: 0) {
                tool("arrow.uturn.backward", L10n.journalwritingUndo, enabled: editor.canUndoText && !editor.busy) { editor.undoText() }
                tool("arrow.uturn.forward", L10n.journalwritingRedo, enabled: editor.canRedoText && !editor.busy) { editor.redoText() }
                tool("eye", L10n.journalwritingPreview) { writingFocused = false; previewPresented = true }
                Spacer()
                Text(L10n.journalwritingCount(String(editor.bodyCount)))
                    .font(YonababyFont.homeLabel)
                    .foregroundStyle(editor.bodyCount > 4000 ? YonababyColor.error : YonababyColor.homeTextSecondary)
            }
            .padding(.leading, -12)
            .padding(.bottom, -8)
        }
        .foregroundStyle(YonababyColor.homeText)
        .journalCard()
    }

    private func tool(_ icon: String, _ label: String, enabled: Bool = true, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Label(label, systemImage: icon).labelStyle(.iconOnly).frame(width: 44, height: 44)
        }
        .foregroundStyle(.tint)
        .disabled(!enabled)
        .opacity(enabled ? 1 : 0.35)
    }

    // Hak bilgisi yeni anıda fotoğraf seçilince okunur; bilinmeden reklam gerektiği söylenmez.
    private var rewardKnown: Bool { photos.allowance != nil && photos.pickerNeedsReward }

    @ViewBuilder
    private var photoSection: some View {
        Text(photos.allowance == nil ? JournalCopy.photoWithSave : photos.summary)
            .font(YonababyFont.bodySmall)
            .foregroundStyle(YonababyColor.homeText)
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
            Label(rewardKnown ? L10n.journaleditorviewReklamIzleFotografEkle : L10n.journaleditorviewFotografVeyaUltrasonSec, systemImage: "photo.badge.plus")
                .font(YonababyFont.button)
                .frame(maxWidth: .infinity, minHeight: 48)
                .background(YonababyColor.homeSurfacePink, in: RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(.plain)
        .foregroundStyle(.tint)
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
            JournalCircleButton(icon: "xmark", label: L10n.guideviewKapat, action: onClose).disabled(editor.busy)
            Text(editor.existing == nil ? L10n.journalwritingNew : L10n.journaleditorviewAniyiDuzenle)
                .font(YonababyFont.cardTitle).accessibilityAddTraits(.isHeader)
            Spacer(minLength: 0)
            Button(L10n.hospitalbagviewKaydet, action: onSave)
                .buttonStyle(.borderedProminent)
                .frame(minHeight: 44)
                .disabled(!editor.canSave() || editor.busy || photos.busy || photos.confirmPhotoReward || photos.pickerPresented)
        }
        .padding(.horizontal, 16)
        .background(YonababyColor.homeSurfacePink)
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
            .foregroundStyle(selected ? YonababyColor.white : YonababyColor.homeText)
            .background(selected ? YonababyColor.homePrimary : YonababyColor.homeSurfacePink, in: Capsule())
            .accessibilityAddTraits(selected ? .isSelected : [])
    }
}
