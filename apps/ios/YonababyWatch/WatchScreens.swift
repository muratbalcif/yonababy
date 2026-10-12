import SwiftUI

enum WatchColor {
    static let canvas = Color(red: 250 / 255, green: 245 / 255, blue: 241 / 255)
    static let ink = Color(red: 48 / 255, green: 43 / 255, blue: 42 / 255)
    static let fuchsia = Color(red: 140 / 255, green: 48 / 255, blue: 109 / 255)
    static let muted = Color(red: 113 / 255, green: 99 / 255, blue: 95 / 255)
}

struct WatchRoot: View {
    @Bindable var model: WatchModel

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 8) {
                    Text("yonababy")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(WatchColor.fuchsia)
                        .lineLimit(1)
                    home
                    NavigationLink("Bugün") {
                        TodayScreen(model: model)
                    }
                    .buttonStyle(.bordered)
                    NavigationLink("Zikirmatik") {
                        WatchDhikrScreen(model: model)
                    }
                    .buttonStyle(.borderedProminent)
                    NavigationLink("Manevi Yolculuk") {
                        WatchSpiritScreen(model: model)
                    }
                    .buttonStyle(.bordered)
                }
                .padding(.horizontal, 4)
            }
        }
        .background(WatchColor.canvas)
    }

    @ViewBuilder
    private var home: some View {
        let summary = watchSummary(model.face)
        switch summary.kind {
        case .empty:
            Text("Henüz senkron olmadı")
                .font(.body)
                .foregroundStyle(WatchColor.ink)
        case .needsDate:
            Text("Gebelik tarihi telefonda eklendiğinde hafta burada görünür.")
                .font(.body)
                .foregroundStyle(WatchColor.ink)
                .lineLimit(4)
                .minimumScaleFactor(0.7)
        case .born:
            Text("Doğum kaydı")
                .font(.headline)
                .foregroundStyle(WatchColor.ink)
            Text(summary.development)
                .font(.footnote)
                .foregroundStyle(WatchColor.muted)
                .lineLimit(3)
        case .pregnant:
            pregnant(summary)
        }
        if model.syncFailed {
            Text("Son senkron tamamlanamadı.")
                .font(.footnote)
                .foregroundStyle(WatchColor.fuchsia)
        }
        if model.face != nil, !model.phoneReachable {
            Text("Telefon bağlı değil")
                .font(.footnote)
                .foregroundStyle(WatchColor.muted)
        }
        if !summary.syncedLabel.isEmpty {
            Text(summary.syncedLabel)
                .font(.caption2)
                .foregroundStyle(WatchColor.muted)
                .lineLimit(2)
        }
        Button("Telefonda aç") { model.openOnPhone() }
            .disabled(!model.phoneReachable)
    }

    @ViewBuilder
    private func pregnant(_ summary: WatchSummary) -> some View {
        ZStack {
            Circle()
                .stroke(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255), lineWidth: 6)
            Circle()
                .trim(from: 0, to: summary.progress)
                .stroke(WatchColor.fuchsia, style: StrokeStyle(lineWidth: 6, lineCap: .round))
                .rotationEffect(.degrees(-90))
            Text(summary.weekNumber ?? "")
                .font(.title2.weight(.semibold))
                .foregroundStyle(WatchColor.ink)
                .minimumScaleFactor(0.6)
                .lineLimit(1)
        }
        .frame(width: 72, height: 72)
        .frame(maxWidth: .infinity)
        .accessibilityLabel(summary.weekTitle ?? "Gebelik haftası")
        if let title = summary.weekTitle {
            Text(title)
                .font(.headline)
                .foregroundStyle(WatchColor.ink)
                .lineLimit(1)
                .minimumScaleFactor(0.7)
        }
        if let detail = summary.detail {
            Text(detail)
                .font(.footnote)
                .foregroundStyle(WatchColor.muted)
                .lineLimit(2)
        }
        if let remaining = summary.remaining {
            Text(remaining)
                .font(.footnote)
                .foregroundStyle(WatchColor.ink)
                .lineLimit(2)
        }
        Text(summary.development)
            .font(.footnote)
            .foregroundStyle(WatchColor.muted)
            .lineLimit(4)
    }
}

struct WeekScreen: View {
    var face: WatchFace?

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                Text("Haftalık gelişim")
                    .font(.headline)
                    .foregroundStyle(WatchColor.fuchsia)
                Text(bodyText)
                    .font(.body)
                    .foregroundStyle(WatchColor.ink)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(WatchColor.canvas)
        .navigationTitle("Hafta")
    }

    private var bodyText: String {
        guard let face, !face.developmentMissing, !face.development.isEmpty else {
            return "Bu haftaya ait gelişim bilgisi şu anda bulunmuyor."
        }
        return face.development
    }
}

struct TodayScreen: View {
    @Bindable var model: WatchModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                Text("Bugün")
                    .font(.headline)
                    .foregroundStyle(WatchColor.fuchsia)
                if let face = model.face, !face.dailyMissing, !face.dailyTitle.isEmpty {
                    Text(face.dailyTitle)
                        .font(.body.weight(.semibold))
                        .foregroundStyle(WatchColor.ink)
                        .lineLimit(2)
                    if !face.dailySummary.isEmpty {
                        Text(face.dailySummary)
                            .font(.footnote)
                            .foregroundStyle(WatchColor.muted)
                            .lineLimit(4)
                    }
                } else {
                    Text("Bugün için yayımlanmış bir günlük içerik yok.")
                        .font(.body)
                        .foregroundStyle(WatchColor.ink)
                }
                Button("Telefonda aç") {
                    model.openOnPhone()
                }
                .disabled(!model.phoneReachable)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(WatchColor.canvas)
        .navigationTitle("Bugün")
    }
}

struct WatchDhikrScreen: View {
    @Bindable var model: WatchModel
    @State private var confirm = false
    @State private var namesOpen = false

    private var clock: DhikrClock {
        model.clock ?? DhikrClockRules.fresh(userId: model.face?.userId ?? "", now: 0)
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 8) {
                Text(clock.name)
                    .font(.footnote)
                    .foregroundStyle(WatchColor.ink)
                    .lineLimit(2)
                Button(action: model.tick) {
                    Text("\(clock.count)")
                        .font(.system(size: 36, weight: .bold))
                        .frame(maxWidth: .infinity, minHeight: 64)
                }
                .buttonStyle(.borderedProminent)
                .tint(WatchColor.fuchsia)
                Text("\(clock.count) / \(clock.target)")
                    .font(.caption)
                    .foregroundStyle(WatchColor.muted)
                HStack {
                    targetButton(33)
                    targetButton(99)
                    Button("Özel") { model.retarget(clock.target == 100 ? 1000 : 100) }
                        .buttonStyle(.bordered)
                        .tint(clock.target == 100 || clock.target == 1000 ? WatchColor.fuchsia : WatchColor.muted)
                }
                Button(clock.name) { namesOpen.toggle() }
                    .buttonStyle(.bordered)
                if namesOpen {
                    ForEach(DhikrClockRules.names, id: \.self) { name in
                        Button(name) { model.choose(name) }
                            .buttonStyle(.bordered)
                    }
                }
                if confirm {
                    Text("Sayaç sıfırlansın mı?")
                        .font(.footnote)
                    Button("Evet") {
                        confirm = false
                        model.reset()
                    }
                    Button("Vazgeç") { confirm = false }
                } else {
                    Button("Sıfırla") { confirm = true }
                        .buttonStyle(.bordered)
                }
            }
        }
        .background(WatchColor.canvas)
        .navigationTitle("Zikirmatik")
    }

    private func targetButton(_ value: Int) -> some View {
        Button("\(value)") { model.retarget(value) }
            .buttonStyle(.bordered)
            .tint(clock.target == value ? WatchColor.fuchsia : WatchColor.muted)
    }
}

struct WatchSpiritScreen: View {
    @Bindable var model: WatchModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                if let face = model.face, !face.spiritDay.isEmpty {
                    spirit("Günün niyeti", face.intention)
                    spirit("Günün duası", face.prayer)
                    spirit("Günün ayeti", face.verse)
                    spirit("Kısa günlük düşünce", face.thought)
                } else {
                    Text("Bugünün içeriği telefon açılınca burada görünür.")
                        .font(.footnote)
                        .foregroundStyle(WatchColor.ink)
                }
                Button("Telefonda aç") { model.openOnPhone() }
                    .disabled(!model.phoneReachable)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(WatchColor.canvas)
        .navigationTitle("Manevi Yolculuk")
    }

    private func spirit(_ title: String, _ body: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(WatchColor.fuchsia)
            Text(body.isEmpty ? "—" : body)
                .font(.footnote)
                .foregroundStyle(WatchColor.ink)
        }
    }
}
