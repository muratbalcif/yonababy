import SwiftUI

struct JournalInspirationView: View {
    @Binding var text: String
    var busy: Bool
    @State private var category: JournalInspirationCategory = .letter
    @State private var index = 0
    @State private var notice: String?

    private var suggestion: String {
        JournalInspiration.suggestion(category, index: index)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.journalinspirationviewYazmayaIlhamAl)
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.ink)
                .accessibilityAddTraits(.isHeader)
            Text(L10n.journalinspirationviewBirBaslangicSecKendiKelimelerinleDevamEt)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(JournalInspirationCategory.allCases) { option in
                        Button {
                            category = option
                            index = 0
                            notice = nil
                        } label: {
                            Text(option.title)
                                .font(YonababyFont.body)
                                .padding(.horizontal, 12)
                                .frame(minHeight: 44)
                                .background(category == option ? YonababyColor.white : Color.clear)
                                .clipShape(Capsule())
                        }
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityAddTraits(category == option ? .isSelected : [])
                        .accessibilityIdentifier("journal.inspiration.\(option.rawValue)")
                    }
                }
            }
            Text(suggestion)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.ink)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityIdentifier("journal.inspiration.preview")
            ViewThatFits(in: .horizontal) {
                HStack { nextButton; insertButton }
                VStack(alignment: .leading) { nextButton; insertButton }
            }
            if let notice {
                Text(notice)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.error)
                    .accessibilityIdentifier("journal.inspiration.notice")
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.fuchsiaWash)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .tint(YonababyColor.fuchsia)
        .disabled(busy)
    }

    private var nextButton: some View {
        Button(L10n.journalinspirationviewBaskaOneri) {
            index = (index + 1) % 15
            notice = nil
        }
        .frame(minHeight: 44)
        .accessibilityIdentifier("journal.inspiration.next")
    }

    private var insertButton: some View {
        Button(L10n.journalinspirationviewMetneEkle) {
            guard !busy else { return }
            guard let combined = JournalInspiration.append(to: text, suggestion: suggestion) else {
                notice = L10n.journalinspirationviewOneriEklenemediAniMetniEnFazla4000
                return
            }
            text = combined
            notice = nil
        }
        .frame(minHeight: 44)
        .accessibilityIdentifier("journal.inspiration.insert")
    }
}
