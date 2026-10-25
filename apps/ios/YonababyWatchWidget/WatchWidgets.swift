import SwiftUI
import WidgetKit

private struct PregnancyEntry: TimelineEntry {
    let date: Date
    let summary: WatchSummary
}

private struct PregnancyProvider: TimelineProvider {
    func placeholder(in context: Context) -> PregnancyEntry {
        PregnancyEntry(date: Date(), summary: watchSummary(nil))
    }

    func getSnapshot(in context: Context, completion: @escaping (PregnancyEntry) -> Void) {
        completion(current())
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<PregnancyEntry>) -> Void) {
        completion(Timeline(entries: [current()], policy: .never))
    }

    private func current() -> PregnancyEntry {
        PregnancyEntry(date: Date(), summary: watchSummary(WatchCache.read()))
    }
}

private struct WeekComplication: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "yonababy.week", provider: PregnancyProvider()) { entry in
            Text(entry.summary.kind == .pregnant ? (entry.summary.weekNumber ?? L10n.commonUnavailable) : L10n.commonUnavailable)
                .lineLimit(1)
                .minimumScaleFactor(0.5)
                .widgetAccentable()
        }
        .configurationDisplayName(L10n.watchscreensGebelikHaftasi)
        .description(L10n.watchwidgetsGuncelGebelikHaftasi)
        .supportedFamilies([.accessoryCircular, .accessoryCorner, .accessoryInline, .accessoryRectangular])
    }
}

private struct RemainingComplication: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "yonababy.remaining", provider: PregnancyProvider()) { entry in
            Text(entry.summary.kind == .pregnant ? (entry.summary.daysRemaining.map(String.init) ?? L10n.commonUnavailable) : L10n.commonUnavailable)
                .lineLimit(1)
                .minimumScaleFactor(0.5)
                .widgetAccentable()
        }
        .configurationDisplayName(L10n.watchwidgetsDogumaKalanGun)
        .description(L10n.watchwidgetsTahminiDogumaKalanGun)
        .supportedFamilies([.accessoryCircular, .accessoryCorner, .accessoryInline, .accessoryRectangular])
    }
}

private struct ProgressComplication: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "yonababy.progress", provider: PregnancyProvider()) { entry in
            if entry.summary.kind == .pregnant {
                Gauge(value: entry.summary.progress) {
                    Text(L10n.commonNumber(String(describing: entry.summary.progressPercent)))
                        .minimumScaleFactor(0.5)
                }
                .gaugeStyle(.accessoryCircular)
            } else {
                Text(L10n.commonUnavailable)
                    .minimumScaleFactor(0.5)
            }
        }
        .configurationDisplayName(L10n.watchwidgetsGebelikIlerlemesi)
        .description(L10n.watchwidgetsGebelikIlerlemeYuzdesi)
        .supportedFamilies([.accessoryCircular, .accessoryCorner])
    }
}

@main
struct YonababyWatchWidgets: WidgetBundle {
    var body: some Widget {
        WeekComplication()
        RemainingComplication()
        ProgressComplication()
    }
}
