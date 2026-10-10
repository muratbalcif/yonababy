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
                    home
                    NavigationLink("Haftalık gelişim") {
                        WeekScreen(face: model.face)
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(WatchColor.fuchsia)
                    NavigationLink("Bugün") {
                        TodayScreen(model: model)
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
        if let face = model.face {
            Text(face.week.map(String.init) ?? "—")
                .font(.largeTitle.weight(.semibold))
                .foregroundStyle(WatchColor.ink)
                .accessibilityLabel(face.weekLine ?? "Gebelik haftası yok")
            Text(face.weekLine ?? "Gebelik tarihi telefonda eklendiğinde hafta burada görünür.")
                .font(.body)
                .foregroundStyle(WatchColor.ink)
            if let week = face.week {
                Text("\(week) / 41")
                    .font(.footnote)
                    .foregroundStyle(WatchColor.muted)
            }
            if let remaining = WatchFaceRules.remainingLine(face.daysRemaining) {
                Text(remaining)
                    .font(.footnote)
                    .foregroundStyle(WatchColor.ink)
            }
            Text(face.developmentMissing ? "Bu haftaya ait gelişim bilgisi şu anda bulunmuyor." : face.development)
                .font(.footnote)
                .foregroundStyle(WatchColor.muted)
                .lineLimit(4)
            if model.syncFailed {
                Text("Son senkron tamamlanamadı.")
                    .font(.footnote)
                    .foregroundStyle(WatchColor.fuchsia)
            }
            if !model.phoneReachable {
                Text("Telefon bağlı değil")
                    .font(.footnote)
                    .foregroundStyle(WatchColor.muted)
            }
            if !face.syncedLabel.isEmpty {
                Text(face.syncedLabel)
                    .font(.caption2)
                    .foregroundStyle(WatchColor.muted)
            }
        } else {
            Text("Henüz senkron olmadı")
                .font(.body)
                .foregroundStyle(WatchColor.ink)
        }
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
