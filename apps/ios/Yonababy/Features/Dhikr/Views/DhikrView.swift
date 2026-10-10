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
                                .font(.title.weight(.semibold))
                                .foregroundStyle(YonababyColor.ink)
                            Text("\(session.target) hedef")
                                .font(.subheadline)
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                    .accessibilityLabel("\(session.name), \(session.target) hedef. Zikir seç")
                    counter(session)
                    targets(session)
                    if session.completed {
                        Text("\(session.count) zikir tamamlandı")
                            .font(.title3.weight(.semibold))
                            .foregroundStyle(YonababyColor.ink)
                        Text("Maşallah").foregroundStyle(YonababyColor.muted)
                        Button("Yeni zikre başla") { dhikr.again() }
                            .font(.body.weight(.semibold))
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .foregroundStyle(.white)
                            .background(YonababyColor.accent)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                    } else {
                        Button("Sıfırla") { confirmReset = true }
                            .font(.body.weight(.semibold))
                            .frame(minHeight: 44)
                            .foregroundStyle(YonababyColor.accent)
                    }
                    Text("Bugünkü zikir").font(.subheadline).foregroundStyle(YonababyColor.muted)
                    Text("\(DhikrPolicy.today(dhikr.saved, day: IstanbulDay.key(for: Date())))")
                        .font(.title.weight(.semibold))
                        .foregroundStyle(YonababyColor.ink)
                    Toggle("Titreşim", isOn: Binding(
                        get: { session.hapticEnabled },
                        set: { dhikr.haptic($0) }
                    ))
                    .tint(YonababyColor.accent)
                    if let notice = dhikr.notice {
                        Text(notice).font(.footnote).foregroundStyle(YonababyColor.ink)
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
            .safeAreaInset(edge: .bottom, spacing: 0) {
                if bannerVisible {
                    BannerAdView(unitID: bannerUnitID)
                        .background(YonababyColor.background)
                }
            }
        }
    }

    private func counter(_ session: DhikrSession) -> some View {
        Button { dhikr.tap() } label: {
            ZStack {
                Circle()
                    .stroke(YonababyColor.accentWash, lineWidth: 14)
                Circle()
                    .trim(from: 0, to: session.target == 0 ? 0 : Double(session.count) / Double(session.target))
                    .stroke(YonababyColor.accent, style: StrokeStyle(lineWidth: 14, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                VStack(spacing: 4) {
                    Text("\(session.count)")
                        .font(.system(size: 56, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                        .minimumScaleFactor(0.5)
                    Text(session.completed ? "Tamamlandı" : "Kalan \(session.remaining)")
                        .font(.body)
                        .foregroundStyle(YonababyColor.muted)
                }
            }
            .frame(width: 260, height: 260)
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
                    .font(.body.weight(target == session.target ? .semibold : .regular))
                    .frame(minWidth: 44, minHeight: 44)
                    .foregroundStyle(target == session.target ? YonababyColor.accent : YonababyColor.muted)
                    .accessibilityLabel("Hedef \(target)")
                    .accessibilityAddTraits(target == session.target ? .isSelected : [])
            }
        }
    }
}
