import SwiftUI

struct DhikrView: View {
    @Bindable var dhikr: DhikrViewModel
    var userId: String
    var onClose: () -> Void
    var bannerVisible = false
    var bannerUnitID = ""

    @State private var confirmReset = false
    @State private var picking = false
    @State private var showingHistory = false

    var body: some View {
        let session = dhikr.saved.session
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    Button { picking = true } label: {
                        VStack(spacing: 4) {
                            Text(DhikrClockRules.displayName(session.name))
                                .font(YonababyFont.heroTitle)
                                .foregroundStyle(YonababyColor.ink)
                            Text(L10n.dhikrpickerviewHedef(String(describing: session.target)))
                                .font(YonababyFont.body)
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                    .accessibilityLabel(L10n.dhikrviewHedefZikirSec(String(describing: DhikrClockRules.displayName(session.name)), String(describing: session.target)))
                    counter(session)
                    targets(session)
                    if session.completed {
                        Text(L10n.dhikrviewZikirTamamlandi(String(describing: session.count)))
                            .font(YonababyFont.sectionTitle)
                            .foregroundStyle(YonababyColor.ink)
                        Text(L10n.dhikrviewMasallah).foregroundStyle(YonababyColor.muted)
                        Button(L10n.dhikrviewYeniZikreBasla) { dhikr.again() }
                            .font(YonababyFont.cardTitle)
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .foregroundStyle(.white)
                            .background(YonababyColor.accent)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                    } else {
                        Button(L10n.dhikrviewSifirla) { confirmReset = true }
                            .font(YonababyFont.cardTitle)
                            .frame(minHeight: 44)
                            .foregroundStyle(YonababyColor.accent)
                    }
                    Text(L10n.dhikrviewBugunkuZikir).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
                    Text(L10n.dhikrpickerviewFormattedValue(String(describing: DhikrPolicy.today(dhikr.saved, day: IstanbulDay.key(for: Date())))))
                        .font(YonababyFont.heroTitle)
                        .foregroundStyle(YonababyColor.ink)
                    Toggle(L10n.dhikrviewTitresim, isOn: Binding(
                        get: { session.hapticEnabled },
                        set: { dhikr.haptic($0) }
                    ))
                    .tint(YonababyColor.accent)
                    if let notice = dhikr.notice {
                        Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.ink)
                    }
                    if bannerVisible {
                        BannerAdView(unitID: bannerUnitID)
                    }
                }
                .padding(20)
            }
            .background(YonababyColor.background)
            .navigationTitle(L10n.spiritualjourneyviewZikirmatik)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.hospitalbaglibraryviewGeri, action: onClose)
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button(L10n.dhikrpickerviewGecmis) { showingHistory = true }
                        .accessibilityLabel(L10n.dhikrpickerviewGecmis)
                }
            }
            .sheet(isPresented: $picking) {
                DhikrPickerView(dhikr: dhikr)
            }
            .sheet(isPresented: $showingHistory) {
                DhikrHistoryView(saved: dhikr.saved)
            }
            .alert(L10n.dhikrviewSayaciSifirlamakIstiyorMusun, isPresented: $confirmReset) {
                Button(L10n.yonababyappVazgec, role: .cancel) {}
                Button(L10n.dhikrviewSifirla) { dhikr.reset() }
            } message: {
                Text(L10n.dhikrviewBugunkuToplamSilinmez)
            }
            .task { dhikr.bind(userId: userId) }
        }
    }

    private func counter(_ session: DhikrSession) -> some View {
        Button { dhikr.tap() } label: {
            ZStack {
                Circle()
                    .stroke(YonababyColor.fuchsiaWash, lineWidth: 14)
                Circle()
                    .trim(from: 0, to: session.target == 0 ? 0 : Double(session.count) / Double(session.target))
                    .stroke(YonababyColor.deepFuchsia, style: StrokeStyle(lineWidth: 14, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                VStack(spacing: 4) {
                    Text(L10n.commonNumber(String(describing: session.count)))
                        .font(YonababyFont.dhikrCounter)
                        .foregroundStyle(YonababyColor.ink)
                        .minimumScaleFactor(0.5)
                    Text(L10n.dhikrviewFormattedValue(String(describing: session.target)))
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.muted)
                }
            }
            .frame(width: 280, height: 280)
            .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .disabled(session.completed)
        .accessibilityLabel(L10n.dhikrviewZikriArtirMevcutSayiHedef(String(describing: session.count), String(describing: session.target)))
    }

    private func targets(_ session: DhikrSession) -> some View {
        HStack(spacing: 8) {
            ForEach(DhikrCatalog.targets, id: \.self) { target in
                Button(target == session.target ? L10n.dhikrviewFormattedValue8c139a(String(describing: target)) : L10n.commonNumber(String(describing: target))) { dhikr.target(target) }
                    .font(target == session.target ? YonababyFont.button : YonababyFont.body)
                    .frame(minWidth: 44, minHeight: 44)
                    .foregroundStyle(target == session.target ? YonababyColor.accent : YonababyColor.muted)
                    .accessibilityLabel(L10n.dhikrviewHedef(String(describing: target)))
                    .accessibilityAddTraits(target == session.target ? .isSelected : [])
            }
        }
    }
}
