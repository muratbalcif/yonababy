import SwiftUI

struct ProfileActivitySection: View {
    @Bindable var activity: ProfileActivityModel
    var userId: String
    var onOpen: (String, String?) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Topluluk hareketlerim")
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
            if activity.guest {
                Text("Topluluk hareketlerin, hesabını oluşturduğunda burada görünür.")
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
            stat("Konularım", activity.topicCount, false) { Task { await activity.select(.topics) } }
            stat("Yorumlarım", activity.replyCount, false) { Task { await activity.select(.comments) } }
            stat("Yeni yanıtlar", activity.unreadReplyCount, activity.unreadReplyCount > 0) { Task { await activity.select(.replies) } }
        }
    }

    private var tabs: some View {
        HStack(spacing: 6) {
            ForEach(ProfileActivityTab.allCases) { item in
                Button(item.title) { Task { await activity.select(item) } }
                    .font(YonababyFont.badge)
                    .foregroundStyle(activity.tab == item ? YonababyColor.white : YonababyColor.accent)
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
            ProgressView("Yükleniyor")
        } else if let notice = activity.notice, currentEmpty {
            Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            Button("Yeniden dene") { Task { await activity.retry(userId: userId) } }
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
                    Button(activity.loadingMore ? "Yükleniyor" : "Daha fazla") {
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
                    meta(date(row.createdAt), row.read ? nil : "Yeni")
                } action: { onOpen(row.topicId ?? "", row.id) }
            }
        case .topics:
            ForEach(activity.topics) { row in
                card {
                    Text(row.title).font(YonababyFont.button).lineLimit(2)
                    Text(row.category?.name ?? "").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted).lineLimit(1)
                    meta("\(row.replyCount) yorum · \(date(row.lastActivityAt ?? row.createdAt))", row.unread ? "Yeni" : nil)
                } action: { onOpen(row.id, nil) }
            }
        case .comments:
            ForEach(activity.comments) { row in
                card {
                    Text(preview(row)).font(YonababyFont.bodySmall).lineLimit(3)
                    Text(row.topicTitle ?? "").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted).lineLimit(1)
                    meta("\(row.replyCount) yanıt · \(date(row.createdAt))", nil)
                } action: { onOpen(row.topicId ?? "", row.id) }
            }
        case .following:
            ForEach(activity.following) { row in
                card {
                    Text(row.title).font(YonababyFont.button).lineLimit(2)
                    meta(date(row.lastActivityAt ?? row.createdAt), row.unread ? "Yeni" : nil)
                    Button("Takibi bırak") { Task { await activity.unfollow(row.id) } }
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.accent)
                } action: { onOpen(row.id, nil) }
            }
        }
    }

    private func stat(_ label: String, _ count: Int, _ marked: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 4) {
                Text(activity.ready ? "\(count)" : "–")
                    .font(YonababyFont.statValue)
                    .foregroundStyle(YonababyColor.ink)
                Text(label)
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(2)
                if marked {
                    Text("Yeni").font(YonababyFont.badge).foregroundStyle(YonababyColor.accent)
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
        .accessibilityLabel("\(label), \(activity.ready ? count : 0)")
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
        case .replies: "Yorumlarına doğrudan yanıt henüz yok."
        case .topics: "Açtığın konu henüz yok."
        case .comments: "Yazdığın yorum henüz yok."
        case .following: "Takip ettiğin konu henüz yok."
        }
    }

    private func preview(_ row: ForumReply) -> String {
        switch row.status {
        case "deleted": "Bu içerik silindi."
        case "hidden": row.body.isEmpty ? "Bu içerik gizlendi." : row.body
        default: row.body
        }
    }

    private func date(_ value: String?) -> String {
        String((value ?? "").prefix(10))
    }
}
