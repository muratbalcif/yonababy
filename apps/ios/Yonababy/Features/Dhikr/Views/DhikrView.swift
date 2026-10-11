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
                            Text(session.name)
                                .font(YonababyFont.heroTitle)
                                .foregroundStyle(YonababyColor.ink)
                            Text("\(session.target) hedef")
                                .font(YonababyFont.body)
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                    .accessibilityLabel("\(session.name), \(session.target) hedef. Zikir seç")
                    counter(session)
                    targets(session)
                    if session.completed {
                        Text("\(session.count) zikir tamamlandı")
                            .font(YonababyFont.sectionTitle)
                            .foregroundStyle(YonababyColor.ink)
                        Text("Maşallah").foregroundStyle(YonababyColor.muted)
                        Button("Yeni zikre başla") { dhikr.again() }
                            .font(YonababyFont.cardTitle)
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .foregroundStyle(.white)
                            .background(YonababyColor.accent)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                    } else {
                        Button("Sıfırla") { confirmReset = true }
                            .font(YonababyFont.cardTitle)
                            .frame(minHeight: 44)
                            .foregroundStyle(YonababyColor.accent)
                    }
                    Text("Bugünkü zikir").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
                    Text("\(DhikrPolicy.today(dhikr.saved, day: IstanbulDay.key(for: Date())))")
                        .font(YonababyFont.heroTitle)
                        .foregroundStyle(YonababyColor.ink)
                    Toggle("Titreşim", isOn: Binding(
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
            .navigationTitle("Zikirmatik")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Geri", action: onClose)
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Geçmiş") { showingHistory = true }
                        .accessibilityLabel("Geçmiş")
                }
            }
            .sheet(isPresented: $picking) {
                DhikrPickerView(dhikr: dhikr)
            }
            .sheet(isPresented: $showingHistory) {
                DhikrHistoryView(saved: dhikr.saved)
            }
            .alert("Sayacı sıfırlamak istiyor musun?", isPresented: $confirmReset) {
                Button("Vazgeç", role: .cancel) {}
                Button("Sıfırla") { dhikr.reset() }
            } message: {
                Text("Bugünkü toplam silinmez.")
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
                    Text("\(session.count)")
                        .font(YonababyFont.dhikrCounter)
                        .foregroundStyle(YonababyColor.ink)
                        .minimumScaleFactor(0.5)
                    Text("/\(session.target)")
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.muted)
                }
            }
            .frame(width: 280, height: 280)
            .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .disabled(session.completed)
        .accessibilityLabel("Zikri artır. Mevcut sayı \(session.count), hedef \(session.target).")
    }

    private func targets(_ session: DhikrSession) -> some View {
        HStack(spacing: 8) {
            ForEach(DhikrCatalog.targets, id: \.self) { target in
                Button(target == session.target ? "● \(target)" : "\(target)") { dhikr.target(target) }
                    .font(target == session.target ? YonababyFont.button : YonababyFont.body)
                    .frame(minWidth: 44, minHeight: 44)
                    .foregroundStyle(target == session.target ? YonababyColor.accent : YonababyColor.muted)
                    .accessibilityLabel("Hedef \(target)")
                    .accessibilityAddTraits(target == session.target ? .isSelected : [])
            }
        }
    }
}
