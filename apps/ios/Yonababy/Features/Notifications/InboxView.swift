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
    private var generation = 0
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
        generation += 1
        page = 1
        items = []
        await fetch(page: 1, reset: true)
    }

    func more() async {
        guard hasNext, !busy else { return }
        await fetch(page: page + 1, reset: false)
    }

    func markRead(_ id: String) async {
        guard items.contains(where: { $0.id == id && !$0.isRead }) else { return }
        let ticket = generation
        do {
            let _: ReadStamp = try await api.patch(Endpoint.notificationRead(id), body: EmptyJSON())
            guard ticket == generation, let index = items.firstIndex(where: { $0.id == id }) else { return }
            items[index].isRead = true
        } catch {
            guard ticket == generation else { return }
            notice = (error as? APIFailure)?.message ?? L10n.inboxviewOkunduIsaretlenemedi
        }
    }

    func markAll() async {
        let ticket = generation
        do {
            let _: ReadStamp = try await api.patch(Endpoint.notificationsReadAll, body: EmptyJSON())
            guard ticket == generation else { return }
            for index in items.indices { items[index].isRead = true }
        } catch {
            guard ticket == generation else { return }
            notice = (error as? APIFailure)?.message ?? L10n.inboxviewOkunduIsaretlenemedi
        }
    }

    func reset() {
        generation += 1
        items = []
        unreadOnly = false
        busy = false
        notice = nil
        page = 1
        hasNext = false
        selected = nil
    }

    private func fetch(page requestedPage: Int, reset: Bool) async {
        let ticket = generation
        busy = true
        notice = nil
        defer { if ticket == generation { busy = false } }
        do {
            let loaded: InboxPage = try await api.get(Endpoint.notifications(page: requestedPage, unread: unreadOnly))
            guard ticket == generation else { return }
            if reset {
                items = loaded.items
            } else {
                let known = Set(items.map(\.id))
                items.append(contentsOf: loaded.items.filter { !known.contains($0.id) })
            }
            page = requestedPage
            hasNext = loaded.hasNext
        } catch {
            guard ticket == generation else { return }
            if reset { items = [] }
            notice = (error as? APIFailure)?.message ?? L10n.inboxviewBildirimlerAlinamadi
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
            GeometryReader { geometry in
                let contentWidth = max(0, geometry.size.width - 32)
                
                ScrollView(.vertical) {
                    VStack(alignment: .leading, spacing: 10) {
                        
                        // Bildirim filtreleri
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(InboxKind.filters, id: \.key) { filter in
                                    Button {
                                        typeFilter = filter.key
                                    } label: {
                                        Text(filter.label)
                                            .font(
                                                typeFilter == filter.key
                                                ? YonababyFont.button
                                                : YonababyFont.bodySmall
                                            )
                                            .foregroundStyle(
                                                typeFilter == filter.key
                                                ? YonababyColor.deepFuchsia
                                                : YonababyColor.muted
                                            )
                                            .padding(.horizontal, 12)
                                            .frame(minHeight: 36)
                                            .background(
                                                typeFilter == filter.key
                                                ? YonababyColor.fuchsiaWash
                                                : YonababyColor.white
                                            )
                                            .clipShape(
                                                RoundedRectangle(cornerRadius: 16)
                                            )
                                            .overlay {
                                                RoundedRectangle(cornerRadius: 16)
                                                    .stroke(
                                                        typeFilter == filter.key
                                                        ? YonababyColor.fuchsia
                                                        : YonababyColor.border,
                                                        lineWidth: 1
                                                    )
                                            }
                                    }
                                }
                            }
                            .padding(.vertical, 4)
                        }
                        .frame(width: contentWidth)
                        
                        // Yükleniyor
                        if inbox.busy && inbox.items.isEmpty {
                            ProgressView(L10n.homeviewYukleniyor)
                                .tint(YonababyColor.fuchsia)
                        }
                        
                        // Hata
                        if let notice = inbox.notice,
                           inbox.items.isEmpty {
                            Text(notice)
                                .font(YonababyFont.bodyLarge)
                                .foregroundStyle(YonababyColor.error)
                                .fixedSize(horizontal: false, vertical: true)
                            
                            SecondaryButton(
                                title: L10n.homeviewTekrarDene,
                                enabled: !inbox.busy
                            ) {
                                Task { await inbox.load() }
                            }
                        }
                        
                        // Boş liste
                        if !inbox.busy,
                           inbox.notice == nil,
                           visible.isEmpty {
                            Text(
                                inbox.unreadOnly
                                ? L10n.inboxviewOkunmamisBildirimYok
                                : L10n.inboxviewHenuzBildiriminYok
                            )
                            .font(YonababyFont.sectionTitle)
                            .foregroundStyle(YonababyColor.ink)
                            .fixedSize(horizontal: false, vertical: true)
                        }
                        
                        // Bildirim listesi
                        InboxFeed(notes: visible) { item in
                            inbox.selected = item
                            onOpen(item)
                        }
                        .frame(
                            width: contentWidth,
                            alignment: .leading
                        )
                        
                        if inbox.hasNext {
                            SecondaryButton(
                                title: L10n.guideviewDahaFazla,
                                enabled: !inbox.busy
                            ) {
                                Task { await inbox.more() }
                            }
                        }
                    }
                    .frame(
                        width: contentWidth,
                        alignment: .leading
                    )
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                }
                .scrollIndicators(.hidden)
                .background(YonababyColor.white)
            }
            .navigationTitle(L10n.yonababyappBildirimler)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(
                        L10n.hospitalbaglibraryviewGeri,
                        action: onClose
                    )
                }
                
                ToolbarItem(placement: .topBarTrailing) {
                    Button(
                        inbox.unreadOnly
                        ? L10n.inboxviewTumu
                        : L10n.inboxviewOkunmamis
                    ) {
                        inbox.unreadOnly.toggle()
                        Task { await inbox.load() }
                    }
                }
                
                ToolbarItem(placement: .topBarTrailing) {
                    Button(L10n.inboxviewTumunuOku) {
                        Task { await inbox.markAll() }
                    }
                    .disabled(inbox.items.allSatisfy(\.isRead))
                }
            }
            .task {
                await inbox.load()
            }
        }
        .screenBanner(
            visible: bannerVisible,
            unitID: bannerUnitID
        )
    }
    
    struct InboxFeed: View {
        var notes: [InboxNote]
        var now = Date()
        var onOpen: (InboxNote) -> Void
        
        private var sections: [(InboxKind.Day, [InboxNote])] {
            InboxKind.Day.allCases.compactMap { day in
                let rows = notes.filter {
                    InboxKind.day($0.createdAt, now: now) == day
                }
                return rows.isEmpty ? nil : (day, rows)
            }
        }
        
        var body: some View {
            VStack(alignment: .leading, spacing: 12) {
                ForEach(sections, id: \.0) { day, rows in
                    Text(day.title)
                        .font(YonababyFont.badge)
                        .foregroundStyle(YonababyColor.muted)
                        .padding(.top, 4)
                        .frame(
                            maxWidth: .infinity,
                            alignment: .leading
                        )
                        .accessibilityAddTraits(.isHeader)
                    
                    ForEach(rows) { item in
                        Button {
                            onOpen(item)
                        } label: {
                            InboxRow(item: item)
                                .frame(
                                    maxWidth: .infinity,
                                    alignment: .leading
                                )
                        }
                        .buttonStyle(.plain)
                        .frame(maxWidth: .infinity)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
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
        .accessibilityLabel(item.isRead ? item.title : L10n.inboxviewOkunmamis9360cf(String(describing: item.title)))
    }
}

enum InboxKind {
    enum Day: String, CaseIterable, Hashable {
        case today
        case yesterday
        case earlier

        var title: String {
            switch self {
            case .today: L10n.inboxviewBugun
            case .yesterday: L10n.inboxviewDun
            case .earlier: L10n.inboxviewDahaOnce
            }
        }
    }

    static let filters: [(key: String, label: String)] = [
        ("", L10n.inboxviewTumu),
        ("DAILY_CONTENT", L10n.inboxviewGunluk),
        ("WEEKLY_PREGNANCY", L10n.inboxviewGebelik),
        ("SPIRITUAL", L10n.yonababyappManevi),
        ("CARE", L10n.inboxviewBakim),
        ("FORUM", L10n.inboxviewForum),
        ("SUBSCRIPTION", L10n.inboxviewAbonelik),
        ("SYSTEM", L10n.inboxviewSistem),
        ("SPOUSE_INVITE_REMINDER", L10n.inboxviewEsHatirlatmasi),
        ("SECURITY", L10n.inboxviewGuvenlik),
        ("ACCOUNT", L10n.inboxviewHesap)
    ]

    static func matches(_ type: String, _ filter: String) -> Bool {
        if filter.isEmpty { return true }
        if filter == "FORUM" { return type.hasPrefix("FORUM_") }
        return type == filter
    }

    static func label(_ type: String) -> String {
        switch type {
        case "DAILY_CONTENT": L10n.inboxviewGunluk
        case "WEEKLY_PREGNANCY": L10n.inboxviewGebelik
        case "SPIRITUAL": L10n.yonababyappManevi
        case "CARE": L10n.inboxviewBakim
        case "SUBSCRIPTION": L10n.inboxviewAbonelik
        case "SYSTEM": L10n.inboxviewSistem
        case "SPOUSE_INVITE_REMINDER": L10n.inboxviewEs
        case "SECURITY": L10n.inboxviewGuvenlik
        case "ACCOUNT": L10n.inboxviewHesap
        default: type.hasPrefix("FORUM") ? L10n.inboxviewForum : L10n.noticeflowBildirim
        }
    }

    static func clock(_ iso: String) -> String {
        guard let date = parsed(iso) else { return "" }
        let formatter = DateFormatter()
        formatter.locale = L10n.locale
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
