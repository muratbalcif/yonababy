import SwiftUI

struct BabyNameFlowView: View {
    @Bindable var names: BabyNameListViewModel
    var onClose: () -> Void
    var onSaved: (PregnancyProfile) -> Void

    static var backdrop: some View {
        LinearGradient(colors: [YonababyColor.homeSurfacePink, YonababyColor.homeBackground], startPoint: .top, endPoint: .center)
            .ignoresSafeArea()
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                BabyNameResultsView(names: names, onChoose: choose).padding(16)
            }
            .scrollDismissesKeyboard(.immediately)
            .background(Self.backdrop)
            .navigationTitle(L10n.babyIsimRehberi)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.guideviewKapat, action: onClose).frame(minHeight: 44)
                }
            }
            .navigationDestination(isPresented: detailPresented) {
                if let detail = names.detail {
                    BabyNameDetailView(detail: detail, currentName: names.currentName, saving: names.saving) {
                        choose(detail.card.name)
                    }
                }
            }
        }
    }

    private var detailPresented: Binding<Bool> {
        Binding(get: { names.detail != nil }, set: { if !$0 { names.closeDetail() } })
    }

    private func choose(_ name: String) {
        Task {
            if let saved = await names.choose(name) { onSaved(saved) }
        }
    }
}

struct BabyNameChipStyle: ButtonStyle {
    var selected: Bool

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(YonababyFont.bodySmall)
            .lineLimit(1)
            .foregroundStyle(selected ? YonababyColor.white : YonababyColor.homeText)
            .padding(.horizontal, 16)
            .frame(minHeight: 44)
            .background(selected ? YonababyColor.homePrimary : YonababyColor.white, in: Capsule())
    }
}
