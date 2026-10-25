import SwiftUI

struct BabyNameFlowView: View {
    @Bindable var names: BabyNameListViewModel
    var onClose: () -> Void
    var onSaved: (PregnancyProfile) -> Void

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    if names.step != "chosen", let current = names.currentName?.nilIfEmpty {
                        Text(L10n.babynameflowviewBebeginAdi(String(describing: current)))
                            .font(YonababyFont.cardTitle)
                            .foregroundStyle(YonababyColor.ink)
                    }
                    switch names.step {
                    case "traits":
                        traitStep
                    case "results":
                        BabyNameResultsView(names: names)
                    case "chosen":
                        chosenStep
                    default:
                        introStep
                    }
                    if let notice = names.notice {
                        Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
                    }
                    if let error = names.error {
                        Text(error).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                        SecondaryButton(title: L10n.journallistviewYenidenDene, enabled: !names.loading) {
                            Task { await names.retry() }
                        }
                    }
                }
                .padding(20)
            }
            .background(YonababyColor.background)
            .navigationTitle(L10n.babynameflowviewIsimKesfi)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.guideviewKapat) {
                        if !names.back() { onClose() }
                    }
                    .frame(minHeight: 44)
                }
            }
            .navigationDestination(isPresented: detailPresented) {
                if let detail = names.detail {
                    BabyNameDetailView(detail: detail, currentName: names.currentName) {
                        Task { _ = await names.choose(detail.card.name) }
                    }
                }
            }
        }
    }

    private var detailPresented: Binding<Bool> {
        Binding(get: { names.detail != nil }, set: { if !$0 { names.closeDetail() } })
    }

    private var introStep: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(names.currentName?.nilIfEmpty == nil ? L10n.babynameflowviewBebegineBirIsimVer : L10n.babyviewIsmiDegistir)
                .font(YonababyFont.screenTitle)
                .foregroundStyle(YonababyColor.ink)
                .accessibilityAddTraits(.isHeader)
            Text(names.currentName?.nilIfEmpty == nil
                 ? L10n.babynameflowviewHenuzBirIsimBelirlemediysenSanaUygunIsimleriBirlikte
                 : L10n.babynameflowviewYeniBirIsimYazabilirVeyaAsagidanKesfedebilirsin)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            TextField(L10n.babynameflowviewIsim, text: Binding(get: { names.typed }, set: { names.type($0) }))
                .textInputAutocapitalization(.words)
                .yonababyField()
                .accessibilityLabel(L10n.babynameflowviewIsim)
            if names.loading && names.traits.isEmpty {
                ProgressView(L10n.homeviewYukleniyor)
            }
            PrimaryButton(
                title: names.currentName?.nilIfEmpty == nil ? L10n.babynameflowviewBuIsmiKaydet : L10n.babyviewIsmiDegistir,
                enabled: names.typed.trimmingCharacters(in: .whitespacesAndNewlines).count >= 2 && !names.loading
            ) {
                Task { _ = await names.saveTyped() }
            }
            SecondaryButton(title: L10n.babyviewIsimKesfet, enabled: !names.loading) {
                names.traitsStep()
            }
        }
    }

    private var traitStep: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.babynameflowviewBebeginiNasilHayalEdiyorsun)
                .font(YonababyFont.screenTitle)
                .foregroundStyle(YonababyColor.ink)
                .accessibilityAddTraits(.isHeader)
            Text(L10n.babynameflowviewSanaEnYakinGelenOzellikleriSecBunaGore)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            if names.loading && names.traits.isEmpty {
                ProgressView(BabyNameCopy.loading)
            }
            BabyNameChipFlow(spacing: 8) {
                ForEach(names.traits) { trait in
                    let selected = names.selected.contains(trait.key)
                    Button(L10n.homeviewFormattedValue8d677d(String(describing: BabyNameRules.emoji(trait.key)), String(describing: trait.name))) {
                        names.toggle(trait.key)
                    }
                    .buttonStyle(BabyNameChipStyle(selected: selected))
                    .accessibilityLabel(trait.name)
                    .accessibilityAddTraits(selected ? .isSelected : [])
                }
            }
            Text(L10n.babynameflowviewCinsiyet)
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.ink)
            BabyNameChipFlow(spacing: 8) {
                ForEach(BabyNameRules.genders, id: \.self) { key in
                    Button(BabyNameRules.genderLabel(key)) {
                        Task { await names.selectGender(key) }
                    }
                    .buttonStyle(BabyNameChipStyle(selected: names.gender == key))
                    .accessibilityAddTraits(names.gender == key ? .isSelected : [])
                }
            }
            PrimaryButton(title: L10n.babynameflowviewIsimleriGor, enabled: !names.selected.isEmpty && !names.loading) {
                Task { await names.discover() }
            }
        }
    }

    private var chosenStep: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.babynameflowviewBebeginIcinSecildi(String(describing: names.chosen ?? "")))
                .font(YonababyFont.screenTitle)
                .foregroundStyle(YonababyColor.ink)
                .accessibilityAddTraits(.isHeader)
            if let saved = names.saved {
                PrimaryButton(title: saved.babyName?.nilIfEmpty == nil ? L10n.yonababyappBebegim : L10n.babynameflowviewBebegim(String(describing: saved.babyName ?? ""))) {
                    onSaved(saved)
                }
            }
        }
    }
}

struct BabyNameChipFlow<Content: View>: View {
    var spacing: CGFloat
    @ViewBuilder var content: () -> Content

    var body: some View {
        FlowLayout(spacing: spacing) {
            content()
        }
    }
}

struct BabyNameChipStyle: ButtonStyle {
    var selected: Bool

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(YonababyFont.body)
            .foregroundStyle(selected ? YonababyColor.fuchsia : YonababyColor.ink)
            .padding(.horizontal, 14)
            .padding(.vertical, 10)
            .frame(minHeight: 44)
            .background(selected ? YonababyColor.fuchsiaWash : YonababyColor.white)
            .clipShape(RoundedRectangle(cornerRadius: 20))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(selected ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1))
    }
}

private struct FlowLayout: Layout {
    var spacing: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let width = proposal.width ?? 0
        return arrange(width: width, subviews: subviews).size
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let result = arrange(width: bounds.width, subviews: subviews)
        for (index, origin) in result.origins.enumerated() {
            subviews[index].place(at: CGPoint(x: bounds.minX + origin.x, y: bounds.minY + origin.y), proposal: .unspecified)
        }
    }

    private func arrange(width: CGFloat, subviews: Subviews) -> (size: CGSize, origins: [CGPoint]) {
        var origins: [CGPoint] = []
        var x: CGFloat = 0
        var y: CGFloat = 0
        var rowHeight: CGFloat = 0
        for view in subviews {
            let size = view.sizeThatFits(.unspecified)
            if x > 0, x + size.width > width {
                x = 0
                y += rowHeight + spacing
                rowHeight = 0
            }
            origins.append(CGPoint(x: x, y: y))
            rowHeight = max(rowHeight, size.height)
            x += size.width + spacing
        }
        return (CGSize(width: width, height: y + rowHeight), origins)
    }
}
