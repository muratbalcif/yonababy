import SwiftUI

struct ProfileActivitySection: View {
    @Bindable var activity: ProfileActivityModel
    var userId: String
    var onOpen: (String, String?) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.settingsviewToplulukHareketlerim)
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
            if activity.guest {
                Text(L10n.profileactivityviewToplulukHareketlerinHesabiniOlusturdugundaBuradaGorunur)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
            } else {
                stats
                tabs
                list
            }
        }
    }

    private var stats: some View {
        HStack(spacing: 8) {
            stat(L10n.profileactivitymodelKonularim, activity.topicCount, false) { Task { await activity.select(.topics) } }
            stat(L10n.profileactivitymodelYorumlarim, activity.replyCount, false) { Task { await activity.select(.comments) } }
            stat(L10n.profileactivityviewYeniYanitlar, activity.unreadReplyCount, activity.unreadReplyCount > 0) { Task { await activity.select(.replies) } }
        }
    }

    private var tabs: some View {
        HStack(spacing: 6) {
            ForEach(ProfileActivityTab.allCases) { item in
                Button(item.title) { Task { await activity.select(item) } }
                    .font(YonababyFont.badge)
                    .foregroundStyle(activity.tab == item ? YonababyColor.white : YonababyColor.accent)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
                    .frame(maxWidth: .infinity, minHeight: 44)
                    .padding(.horizontal, 4)
                    .background(activity.tab == item ? YonababyColor.accent : YonababyColor.accentWash)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                    .accessibilityAddTraits(activity.tab == item ? .isSelected : [])
            }
        }
    }

    @ViewBuilder
    private var list: some View {
        if activity.loading && activity.ready == false {
            ProgressView(L10n.homeviewYukleniyor)
        } else if let notice = activity.notice, currentEmpty {
            Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            Button(L10n.journallistviewYenidenDene) { Task { await activity.retry(userId: userId) } }
                .foregroundStyle(YonababyColor.accent)
        } else if currentEmpty {
            Text(emptyText).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
        } else {
            VStack(alignment: .leading, spacing: 8) {
                rows
                if let notice = activity.notice {
                    Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
                }
                if activity.hasMore {
                    Button(activity.loadingMore ? L10n.homeviewYukleniyor : L10n.guideviewDahaFazla) {
                        Task { await activity.loadMore() }
                    }
                    .disabled(activity.loadingMore)
                    .foregroundStyle(YonababyColor.accent)
                }
            }
        }
    }

    @ViewBuilder
    private var rows: some View {
        switch activity.tab {
        case .replies:
            ForEach(activity.replies) { row in
                card {
                    Text(row.author.nickname).font(YonababyFont.button).lineLimit(1)
                    Text(row.topicTitle ?? "").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted).lineLimit(1)
                    Text(preview(row)).font(YonababyFont.bodySmall).lineLimit(3)
                    meta(date(row.createdAt), row.read ? nil : L10n.profileactivityviewYeni)
                } action: { onOpen(row.topicId ?? "", row.id) }
            }
        case .topics:
            ForEach(activity.topics) { row in
                card {
                    Text(row.title).font(YonababyFont.button).lineLimit(2)
                    Text(row.category?.name ?? "").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted).lineLimit(1)
                    meta(L10n.profileactivityviewYorum(String(describing: row.replyCount), String(describing: date(row.lastActivityAt ?? row.createdAt))), row.unread ? L10n.profileactivityviewYeni : nil)
                } action: { onOpen(row.id, nil) }
            }
        case .comments:
            ForEach(activity.comments) { row in
                card {
                    Text(preview(row)).font(YonababyFont.bodySmall).lineLimit(3)
                    Text(row.topicTitle ?? "").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted).lineLimit(1)
                    meta(L10n.profileactivityviewYanit(String(describing: row.replyCount), String(describing: date(row.createdAt))), nil)
                } action: { onOpen(row.topicId ?? "", row.id) }
            }
        case .following:
            ForEach(activity.following) { row in
                card {
                    Text(row.title).font(YonababyFont.button).lineLimit(2)
                    meta(date(row.lastActivityAt ?? row.createdAt), row.unread ? L10n.profileactivityviewYeni : nil)
                    Button(L10n.profileactivityviewTakibiBirak) { Task { await activity.unfollow(row.id) } }
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.accent)
                } action: { onOpen(row.id, nil) }
            }
        }
    }

    private func stat(_ label: String, _ count: Int, _ marked: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 4) {
                Text(activity.ready ? L10n.commonNumber(String(describing: count)) : L10n.commonPending)
                    .font(YonababyFont.statValue)
                    .foregroundStyle(YonababyColor.ink)
                Text(label)
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(2)
                if marked {
                    Text(L10n.profileactivityviewYeni).font(YonababyFont.badge).foregroundStyle(YonababyColor.accent)
                }
            }
            .frame(maxWidth: .infinity, minHeight: 72, alignment: .leading)
            .padding(12)
            .background(YonababyColor.white)
            .clipShape(RoundedRectangle(cornerRadius: 22))
            .overlay(RoundedRectangle(cornerRadius: 22).stroke(YonababyColor.border, lineWidth: 1))
            .shadow(color: .black.opacity(0.06), radius: 2, y: 1)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(L10n.homeviewmodelFormattedValue(String(describing: label), String(describing: activity.ready ? count : 0)))
    }

    private func card<Content: View>(@ViewBuilder content: () -> Content, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 4) {
                content()
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(14)
            .background(YonababyColor.white)
            .clipShape(RoundedRectangle(cornerRadius: 22))
            .overlay(RoundedRectangle(cornerRadius: 22).stroke(YonababyColor.border, lineWidth: 1))
            .shadow(color: .black.opacity(0.06), radius: 2, y: 1)
        }
        .buttonStyle(.plain)
    }

    private func meta(_ text: String, _ mark: String?) -> some View {
        HStack {
            Text(text).font(YonababyFont.caption).foregroundStyle(YonababyColor.muted).lineLimit(2)
            Spacer()
            if let mark {
                Text(mark).font(YonababyFont.badge).foregroundStyle(YonababyColor.accent)
            }
        }
    }

    private var currentEmpty: Bool {
        switch activity.tab {
        case .replies: activity.replies.isEmpty
        case .topics: activity.topics.isEmpty
        case .comments: activity.comments.isEmpty
        case .following: activity.following.isEmpty
        }
    }

    private var emptyText: String {
        switch activity.tab {
        case .replies: L10n.profileactivityviewYorumlarinaDogrudanYanitHenuzYok
        case .topics: L10n.profileactivityviewActiginKonuHenuzYok
        case .comments: L10n.profileactivityviewYazdiginYorumHenuzYok
        case .following: L10n.profileactivityviewTakipEttiginKonuHenuzYok
        }
    }

    private func preview(_ row: ForumReply) -> String {
        switch row.status {
        case "deleted": L10n.profileactivityviewBuIcerikSilindi
        case "hidden": row.body.isEmpty ? L10n.profileactivityviewBuIcerikGizlendi : row.body
        default: row.body
        }
    }

    private func date(_ value: String?) -> String {
        turkishDate(String((value ?? "").prefix(10)))
    }
}
