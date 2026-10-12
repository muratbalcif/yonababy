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
