import Foundation
import Observation
import SwiftUI

struct InboxNote: Decodable, Identifiable, Equatable {
    var id: String
    var type: String
    var title: String
    var body: String
    var deepLink: String
    var isRead: Bool
    var createdAt: String
}

struct InboxPage: Decodable {
    var items: [InboxNote]
    var hasNext: Bool
}

struct ReadStamp: Decodable {
    var id: String?
    var updatedCount: Int?
}

@MainActor
@Observable
final class InboxViewModel {
    private let api: APIClient
    var items: [InboxNote] = []
    var unreadOnly = false
    var busy = false
    var notice: String?
    var page = 1
    var hasNext = false
    var selected: InboxNote?

    init(api: APIClient) {
        self.api = api
    }

    func load() async {
        page = 1
        items = []
        await fetch(reset: true)
    }

    func more() async {
        guard hasNext, !busy else { return }
        page += 1
        await fetch(reset: false)
    }

    func markRead(_ id: String) async {
        guard let index = items.firstIndex(where: { $0.id == id }), !items[index].isRead else { return }
        do {
            let _: ReadStamp = try await api.patch(Endpoint.notificationRead(id), body: EmptyJSON())
            items[index].isRead = true
        } catch {
            notice = (error as? APIFailure)?.message ?? "Okundu işaretlenemedi."
        }
    }

    func markAll() async {
        do {
            let _: ReadStamp = try await api.patch(Endpoint.notificationsReadAll, body: EmptyJSON())
            for index in items.indices { items[index].isRead = true }
        } catch {
            notice = (error as? APIFailure)?.message ?? "Okundu işaretlenemedi."
        }
    }

    private func fetch(reset: Bool) async {
        busy = true
        notice = nil
        defer { busy = false }
        do {
            let loaded: InboxPage = try await api.get(Endpoint.notifications(page: page, unread: unreadOnly))
            if reset {
                items = loaded.items
            } else {
                let known = Set(items.map(\.id))
                items.append(contentsOf: loaded.items.filter { !known.contains($0.id) })
            }
            hasNext = loaded.hasNext
        } catch {
            if reset { items = [] }
            notice = (error as? APIFailure)?.message ?? "Bildirimler alınamadı."
        }
    }
}

struct InboxView: View {
    @Bindable var inbox: InboxViewModel
    var onClose: () -> Void
    var bannerVisible = false
    var bannerUnitID = ""
    var onOpen: (InboxNote) -> Void
    @State private var typeFilter = ""

    private var visible: [InboxNote] {
        inbox.items.filter { InboxKind.matches($0.type, typeFilter) }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 10) {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(InboxKind.filters, id: \.key) { filter in
                                Button(filter.label) { typeFilter = filter.key }
                                    .font(typeFilter == filter.key ? YonababyFont.button : YonababyFont.bodySmall)
                                    .padding(.horizontal, 12)
                                    .frame(minHeight: 36)
                                    .foregroundStyle(typeFilter == filter.key ? YonababyColor.deepFuchsia : YonababyColor.muted)
                                    .background(typeFilter == filter.key ? YonababyColor.fuchsiaWash : YonababyColor.white)
                                    .clipShape(RoundedRectangle(cornerRadius: 16))
                                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(typeFilter == filter.key ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1))
                            }
                        }
                    }
                    if inbox.busy && inbox.items.isEmpty {
                        ProgressView("Yükleniyor").tint(YonababyColor.fuchsia)
                    }
                    if let notice = inbox.notice, inbox.items.isEmpty {
                        Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                        SecondaryButton(title: "Tekrar dene", enabled: !inbox.busy) { Task { await inbox.load() } }
                    }
                    if !inbox.busy, inbox.notice == nil, visible.isEmpty {
                        Text(inbox.unreadOnly ? "Okunmamış bildirim yok." : "Henüz bildirimin yok.")
                            .font(YonababyFont.sectionTitle)
                            .foregroundStyle(YonababyColor.ink)
                    }
                    InboxFeed(notes: visible) { item in
                        inbox.selected = item
                        onOpen(item)
                    }
                    if inbox.hasNext {
                        SecondaryButton(title: "Daha fazla", enabled: !inbox.busy) { Task { await inbox.more() } }
                    }
                }
                .padding(16)
            }
            .background(YonababyColor.white)
            .navigationTitle("Bildirimler")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Geri", action: onClose)
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button(inbox.unreadOnly ? "Tümü" : "Okunmamış") {
                        inbox.unreadOnly.toggle()
                        Task { await inbox.load() }
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Tümünü oku") { Task { await inbox.markAll() } }
                        .disabled(inbox.items.allSatisfy(\.isRead))
                }
            }
            .task { await inbox.load() }
        }
        .screenBanner(visible: bannerVisible, unitID: bannerUnitID)
    }
}

struct InboxFeed: View {
    var notes: [InboxNote]
    var now = Date()
    var onOpen: (InboxNote) -> Void

    private var sections: [(InboxKind.Day, [InboxNote])] {
        InboxKind.Day.allCases.compactMap { day in
            let rows = notes.filter { InboxKind.day($0.createdAt, now: now) == day }
            return rows.isEmpty ? nil : (day, rows)
        }
    }

    var body: some View {
        ForEach(sections, id: \.0) { day, rows in
            Text(day.title)
                .font(YonababyFont.badge)
                .foregroundStyle(YonababyColor.muted)
                .padding(.top, 4)
                .accessibilityAddTraits(.isHeader)
            ForEach(rows) { item in
                Button { onOpen(item) } label: {
                    InboxRow(item: item)
                }
                .buttonStyle(.plain)
            }
        }
    }
}

private struct InboxRow: View {
    var item: InboxNote

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            if !item.isRead {
                RoundedRectangle(cornerRadius: 2)
                    .fill(YonababyColor.fuchsia)
                    .frame(width: 3, height: 44)
            }
            VStack(alignment: .leading, spacing: 2) {
                Text(InboxKind.label(item.type))
                    .font(YonababyFont.badge)
                    .foregroundStyle(YonababyColor.fuchsia)
                Text(item.title)
                    .font(item.isRead ? YonababyFont.bodyLarge : YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .lineLimit(2)
                if !item.body.isEmpty {
                    Text(item.body)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                        .lineLimit(2)
                }
                let clock = InboxKind.clock(item.createdAt)
                if !clock.isEmpty {
                    Text(clock)
                        .font(YonababyFont.caption)
                        .foregroundStyle(YonababyColor.muted)
                }
            }
            Spacer(minLength: 0)
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(item.isRead ? YonababyColor.white : YonababyColor.fuchsiaWash)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(item.isRead ? YonababyColor.border : YonababyColor.fuchsiaWash, lineWidth: 1))
        .accessibilityLabel(item.isRead ? item.title : "\(item.title). Okunmamış")
    }
}

enum InboxKind {
    enum Day: String, CaseIterable, Hashable {
        case today
        case yesterday
        case earlier

        var title: String {
            switch self {
            case .today: "Bugün"
            case .yesterday: "Dün"
            case .earlier: "Daha önce"
            }
        }
    }

    static let filters: [(key: String, label: String)] = [
        ("", "Tümü"),
        ("DAILY_CONTENT", "Günlük"),
        ("WEEKLY_PREGNANCY", "Gebelik"),
        ("SPIRITUAL", "Manevi"),
        ("CARE", "Bakım"),
        ("FORUM", "Forum"),
        ("SUBSCRIPTION", "Abonelik"),
        ("SYSTEM", "Sistem"),
        ("SPOUSE_INVITE_REMINDER", "Eş hatırlatması"),
        ("SECURITY", "Güvenlik"),
        ("ACCOUNT", "Hesap")
    ]

    static func matches(_ type: String, _ filter: String) -> Bool {
        if filter.isEmpty { return true }
        if filter == "FORUM" { return type.hasPrefix("FORUM_") }
        return type == filter
    }

    static func label(_ type: String) -> String {
        switch type {
        case "DAILY_CONTENT": "Günlük"
        case "WEEKLY_PREGNANCY": "Gebelik"
        case "SPIRITUAL": "Manevi"
        case "CARE": "Bakım"
        case "SUBSCRIPTION": "Abonelik"
        case "SYSTEM": "Sistem"
        case "SPOUSE_INVITE_REMINDER": "Eş"
        case "SECURITY": "Güvenlik"
        case "ACCOUNT": "Hesap"
        default: type.hasPrefix("FORUM") ? "Forum" : "Bildirim"
        }
    }

    static func clock(_ iso: String) -> String {
        guard let date = parsed(iso) else { return "" }
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "tr_TR")
        formatter.timeZone = istanbul
        formatter.dateFormat = "d MMM HH:mm"
        return formatter.string(from: date)
    }

    static func day(_ iso: String, now: Date = Date()) -> Day {
        guard let date = parsed(iso) else { return .earlier }
        if calendar.isDate(date, inSameDayAs: now) { return .today }
        if let yesterday = calendar.date(byAdding: .day, value: -1, to: now), calendar.isDate(date, inSameDayAs: yesterday) {
            return .yesterday
        }
        return .earlier
    }

    private static let istanbul = TimeZone(identifier: "Europe/Istanbul") ?? .current

    private static var calendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = istanbul
        return calendar
    }

    private static func parsed(_ iso: String) -> Date? {
        let parser = ISO8601DateFormatter()
        parser.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        parser.timeZone = TimeZone(secondsFromGMT: 0)
        return parser.date(from: iso) ?? {
            let plain = ISO8601DateFormatter()
            plain.timeZone = TimeZone(secondsFromGMT: 0)
            return plain.date(from: iso)
        }()
    }
}
