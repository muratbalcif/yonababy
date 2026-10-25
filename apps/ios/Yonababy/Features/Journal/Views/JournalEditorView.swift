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
                Text(editor.existing == nil ? "Bugününü yaz" : "Anıyı düzenle")
                    .font(YonababyFont.heroTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                typeRow
                Text("Bugün nasıl hissediyorsun?")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                feelingRow
                TextField("Başlık", text: $editor.title)
                    .yonababyField()
                    .accessibilityIdentifier("journal.title")
                TextField(editor.entryType == "letter" ? JournalCopy.letterHeading(babyName) : "Aklından geçenleri buraya yaz...", text: $editor.body, axis: .vertical)
                    .lineLimit(4...8)
                    .yonababyField()
                    .accessibilityIdentifier("journal.body")
                JournalInspirationView(text: $editor.body, busy: editor.busy || photos.busy)
                TextField("2026-01-15", text: $editor.entryDate)
                    .textInputAutocapitalization(.never)
                    .yonababyField()
                    .accessibilityIdentifier("journal.date")
                    .accessibilityLabel("Anı tarihi")
                Text(JournalCopy.disclaimer)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                photoSection
                if let notice = editor.notice {
                    Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                }
                if editor.busy {
                    ProgressView("Kaydediliyor")
                }
                PrimaryButton(title: "Kaydet", enabled: editor.canSave() && !editor.busy && !photos.busy && !photos.confirmPhotoReward && !photos.pickerPresented, action: onSave)
                SecondaryButton(title: "Vazgeç", enabled: !editor.busy, action: onClose)
            }
            .padding(20)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(YonababyColor.background)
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
        Text("Fotoğraf ve ultrason aynı hakka girer. Bir anıda en fazla 3 görsel durur.")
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
                                .accessibilityLabel("Seçilen fotoğraf")
                        }
                    }
                }
            }
        }
        Button {
            Task { await photos.requestPicker(entryId: editor.existing?.id) }
        } label: {
            Text(photos.pickerNeedsReward ? "Reklam izle, fotoğraf ekle" : "Fotoğraf veya ultrason seç")
                .frame(maxWidth: .infinity, minHeight: 44)
        }
        .buttonStyle(.bordered)
        .disabled(photoRoom == 0 || photos.busy || editor.busy)
        .photosPicker(isPresented: $photos.pickerPresented, selection: $photoItems, maxSelectionCount: 1, matching: .images)
        .alert("Bir fotoğraf daha ekle", isPresented: $photos.confirmPhotoReward) {
            Button("Reklam izle, fotoğraf ekle") {
                Task { await photos.approvePhotoReward() }
            }
            Button("Vazgeç", role: .cancel) { photos.cancelPhotoReward() }
        } message: {
            Text("Bu anıya ikinci ve sonraki fotoğrafları eklemek için bir ödüllü reklam izlemen gerekir. Reklamı tamamladıktan sonra bir fotoğraf seçebilirsin. Devam etmek ister misin?")
        }
        if photos.pending != nil {
            Text("Seçilen görseller Kaydet ile yüklenir. Kaydederken yeniden reklam açılmaz.")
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

    private var typeRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(JournalCopy.composerTypes(current: editor.entryType), id: \.self) { type in
                    choice(JournalCopy.typeLabel(type), selected: editor.entryType == type) {
                        editor.entryType = type
                    }
                }
            }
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
