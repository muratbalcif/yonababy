import SwiftUI

struct JournalEditorView: View {
    @Bindable var editor: JournalEditorViewModel
    var babyName: String?
    var onSave: () -> Void
    var onClose: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(editor.existing == nil ? "Bugününü yaz" : "Anıyı düzenle")
                    .font(.title2.weight(.semibold))
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                typeRow
                Text("Bugün nasıl hissediyorsun?")
                    .font(.headline)
                    .foregroundStyle(YonababyColor.ink)
                feelingRow
                TextField("Başlık", text: $editor.title)
                    .textFieldStyle(.plain)
                    .padding(12)
                    .background(YonababyColor.warmSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    .accessibilityIdentifier("journal.title")
                TextField(editor.entryType == "letter" ? JournalCopy.letterHeading(babyName) : "Aklından geçenleri buraya yaz...", text: $editor.body, axis: .vertical)
                    .lineLimit(4...8)
                    .textFieldStyle(.plain)
                    .padding(12)
                    .background(YonababyColor.warmSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    .accessibilityIdentifier("journal.body")
                TextField("2026-01-15", text: $editor.entryDate)
                    .textInputAutocapitalization(.never)
                    .padding(12)
                    .background(YonababyColor.warmSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    .accessibilityIdentifier("journal.date")
                    .accessibilityLabel("Anı tarihi")
                Text(JournalCopy.disclaimer)
                    .font(.footnote)
                    .foregroundStyle(YonababyColor.muted)
                if let notice = editor.notice {
                    Text(notice).font(.body).foregroundStyle(YonababyColor.error)
                }
                if editor.busy {
                    ProgressView("Kaydediliyor")
                }
                PrimaryButton(title: "Kaydet", enabled: editor.canSave() && !editor.busy, action: onSave)
                SecondaryButton(title: "Vazgeç", enabled: !editor.busy, action: onClose)
            }
            .padding(20)
        }
        .background(YonababyColor.background)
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
            .font(.body.weight(selected ? .semibold : .regular))
            .padding(.horizontal, 14)
            .frame(minHeight: 44)
            .foregroundStyle(selected ? YonababyColor.accent : YonababyColor.ink)
            .background(selected ? YonababyColor.accentWash : YonababyColor.warmSurface)
            .clipShape(Capsule())
            .accessibilityAddTraits(selected ? .isSelected : [])
    }
}
