import SwiftUI

struct TopicDetailView: View {
    @Bindable var detail: TopicDetailViewModel
    var topicId: String
    var guest: Bool = false

    var body: some View {
        ScrollViewReader { proxy in
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                if detail.busy && detail.topic == nil {
                    ProgressView(L10n.homeviewYukleniyor)
                        .frame(maxWidth: .infinity)
                } else if let notice = detail.notice, detail.topic == nil {
                    Text(notice).foregroundStyle(YonababyColor.ink)
                    Button(L10n.journallistviewYenidenDene) { Task { await detail.load(id: topicId, guest: guest) } }
                        .foregroundStyle(YonababyColor.accent)
                } else if let topic = detail.topic {
                    topicCard(topic)
                    Text(CommunityCopy.comments(topic.replyCount))
                        .font(YonababyFont.sectionTitle)
                        .foregroundStyle(YonababyColor.ink)
                    if detail.replies.isEmpty {
                        Text(L10n.topicdetailviewHenuzYorumYok)
                            .font(YonababyFont.body)
                            .foregroundStyle(YonababyColor.muted)
                    } else {
                        ForEach(detail.replies) { reply in
                            ForumReplyRow(reply: reply, nested: false, detail: detail)
                                .id(reply.id)
                        }
                    }
                    if detail.hasMore {
                        Button(detail.busy ? L10n.homeviewYukleniyor : L10n.topicdetailviewDahaFazlaYanit) {
                            Task { await detail.more() }
                        }
                        .disabled(detail.busy)
                        .foregroundStyle(YonababyColor.accent)
                    }
                    if let notice = detail.notice {
                        Text(notice)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.ink)
                    }
                }
            }
            .padding(20)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(YonababyColor.background)
        .navigationTitle(CommunityCopy.discussion)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if let topic = detail.topic {
                ToolbarItem(placement: .topBarTrailing) {
                    Menu {
                        if detail.ownsTopic {
                            Button(L10n.babyworldviewDuzenle) { detail.beginEditTopic() }
                            Button(L10n.journalflowviewSil, role: .destructive) { detail.confirmDeleteTopic = true }
                        } else {
                            Button(L10n.topicdetailviewSikayet) { detail.beginReport(type: "topic", id: topic.id) }
                        }
                    } label: {
                        Image(systemName: "ellipsis")
                            .accessibilityLabel(L10n.topicdetailviewIslemler)
                    }
                }
            }
        }
        .safeAreaInset(edge: .bottom) {
            if detail.topic != nil { replyBox.padding(.horizontal, 16).padding(.bottom, 8).background(YonababyColor.background) }
        }
        .sheet(isPresented: $detail.reportOpen) {
            reportSheet
        }
        .sheet(isPresented: $detail.editingTopic) {
            TopicEditorView(detail: detail)
        }
        .confirmationDialog(CommunityCopy.deleteTopic, isPresented: $detail.confirmDeleteTopic, titleVisibility: .visible) {
            Button(L10n.journalflowviewSil, role: .destructive) { Task { await detail.deleteTopic() } }
            Button(L10n.yonababyappVazgec, role: .cancel) {}
        }
        .confirmationDialog(CommunityCopy.deleteReply, isPresented: $detail.confirmDeleteReply, titleVisibility: .visible) {
            Button(L10n.journalflowviewSil, role: .destructive) { Task { await detail.deleteReply() } }
            Button(L10n.yonababyappVazgec, role: .cancel) {}
        }
        .task { await detail.load(id: topicId, guest: guest) }
        .onChange(of: detail.focusToken) { _, _ in
            guard let id = detail.focusReplyId else { return }
            withAnimation { proxy.scrollTo(id, anchor: .center) }
        }
        }
    }

    private func topicCard(_ topic: ForumTopic) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            if let name = topic.category?.name, !name.isEmpty {
                Text(name)
                    .font(YonababyFont.badge)
                    .foregroundStyle(YonababyColor.accent)
                    .lineLimit(1)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 6)
                    .background(YonababyColor.accentWash, in: Capsule())
            }
            Text(topic.title)
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
                .fixedSize(horizontal: false, vertical: true)
            HStack(spacing: 10) {
                Text(String(topic.author.nickname.prefix(1)).uppercased())
                    .font(YonababyFont.cardTitle)
                    .frame(width: 40, height: 40)
                    .background(YonababyColor.accentWash, in: Circle())
                    .foregroundStyle(YonababyColor.accent)
                VStack(alignment: .leading, spacing: 2) {
                    Text(topic.author.editorial ? L10n.hospitalbaglibraryviewFormattedValue(String(describing: topic.author.nickname), String(describing: CommunityCopy.editorial)) : topic.author.nickname)
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.ink)
                        .lineLimit(1)
                    Text(String((topic.createdAt ?? "").prefix(10))).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
                }
                Spacer(minLength: 8)
                if topic.status == "visible" {
                    Button(topic.followed ? L10n.profileactivityviewTakibiBirak : L10n.topicdetailviewTakipEt) {
                        Task { await detail.toggleFollow() }
                    }
                    .disabled(detail.followingBusy)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.accent)
                }
            }
            if let body = topic.body, !body.isEmpty {
                Text(body).font(YonababyFont.bodyLarge).lineSpacing(6).foregroundStyle(YonababyColor.ink)
            }
            if let noticeText = detail.noticeText, !noticeText.isEmpty {
                Text(noticeText)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                    .padding(12)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(YonababyColor.accentWash, in: RoundedRectangle(cornerRadius: 16))
            }
            HStack(spacing: 12) {
                Button(topic.liked ? L10n.topicdetailviewBegenildi(String(describing: topic.likeCount)) : L10n.topicdetailviewBegen(String(describing: topic.likeCount))) {
                    Task { await detail.toggleLike(type: "topic", id: topic.id) }
                }
                .disabled(detail.liking)
                Text(CommunityCopy.comments(topic.replyCount)).foregroundStyle(YonababyColor.muted).lineLimit(1)
                ShareLink(item: [topic.title, topic.body ?? ""].filter { !$0.isEmpty }.joined(separator: "\n\n")) {
                    Text(CommunityCopy.share)
                }
            }
            .font(YonababyFont.button)
            .foregroundStyle(YonababyColor.accent)
        }
    }

    private var replyBox: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let name = detail.replyToName {
                HStack {
                    Text(CommunityCopy.replying(to: name))
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.accent)
                    Spacer()
                    Button(L10n.yonababyappVazgec) { detail.clearReplyTarget() }
                        .font(YonababyFont.button)
                }
            }
            HStack(alignment: .bottom, spacing: 8) {
                TextField(CommunityCopy.writeComment, text: $detail.replyText, axis: .vertical)
                    .lineLimit(1...4)
                    .textFieldStyle(.roundedBorder)
                    .accessibilityLabel(L10n.topicdetailviewYorum)
                Button(detail.replying ? L10n.topiccomposerviewGonderiliyor : L10n.topicdetailviewGonder) {
                    Task { await detail.sendReply() }
                }
                .disabled(detail.replying || detail.replyText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                .foregroundStyle(YonababyColor.accent)
            }
            .confirmationDialog(L10n.topiccomposerviewKisaBirReklam, isPresented: $detail.rewardPrompt, titleVisibility: .visible) {
                Button(L10n.topiccomposerviewReklamiIzleVeDevamEt) { Task { await detail.confirmReward() } }
                Button(L10n.yonababyappVazgec, role: .cancel) { detail.cancelReward() }
            } message: {
                Text(L10n.topiccomposerviewBuIslemiTamamlamakIcinKisaBirReklamIzleyebilirsiniz)
            }
        }
        .padding(12)
        .background(YonababyColor.background)
    }

    private var reportSheet: some View {
        NavigationStack {
            Form {
                Picker(L10n.topicdetailviewNeden, selection: $detail.reason) {
                    ForEach(CommunityCopy.reasons, id: \.self) { code in
                        Text(CommunityCopy.reasonLabel(code)).tag(code)
                    }
                }
                TextField(L10n.hospitalbagviewNot, text: $detail.note, axis: .vertical)
                    .lineLimit(2...5)
                    .accessibilityLabel(L10n.topicdetailviewSikayetNotu)
                if let notice = detail.notice {
                    Text(notice).foregroundStyle(YonababyColor.ink)
                }
                Button(detail.reporting ? L10n.topiccomposerviewGonderiliyor : L10n.topicdetailviewSikayetiGonder) {
                    Task { await detail.sendReport() }
                }
                .disabled(detail.reporting)
            }
            .navigationTitle(L10n.topicdetailviewSikayet)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.guideviewKapat) { detail.reportOpen = false }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

private struct ForumReplyRow: View {
    var reply: ForumReply
    var nested: Bool
    @Bindable var detail: TopicDetailViewModel

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(reply.author.nickname).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink).lineLimit(1)
                if reply.author.editorial {
                    Text(CommunityCopy.editorial).font(YonababyFont.badge).foregroundStyle(YonababyColor.fuchsia).lineLimit(1)
                }
                if let target = reply.targetNickname, nested {
                    Text(L10n.topicdetailviewFormattedValue(String(describing: target))).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.accent).lineLimit(1)
                }
                Spacer(minLength: 8)
                Menu {
                    if detail.ownsReply(reply.id) {
                        Button(L10n.babyworldviewDuzenle) { detail.beginEditReply(reply.id) }
                        Button(L10n.journalflowviewSil, role: .destructive) { detail.askDeleteReply(reply.id) }
                    } else {
                        Button(L10n.topicdetailviewSikayet) { detail.beginReport(type: "reply", id: reply.id) }
                    }
                } label: {
                    Image(systemName: "ellipsis").accessibilityLabel(L10n.topicdetailviewIslemler)
                }
            }
            if detail.editingReplyId == reply.id {
                TextField(L10n.topicdetailviewYanit, text: $detail.editReplyText, axis: .vertical)
                    .lineLimit(3...8)
                    .textFieldStyle(.roundedBorder)
                    .accessibilityLabel(L10n.topicdetailviewYanitiDuzenle)
                HStack {
                    Button(detail.savingReply ? L10n.journaldetailviewKaydediliyor : L10n.hospitalbagviewKaydet) { Task { await detail.saveReply() } }
                        .disabled(detail.savingReply)
                    Button(L10n.yonababyappVazgec) { detail.cancelEditReply() }
                        .disabled(detail.savingReply)
                }
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.accent)
            } else if !reply.body.isEmpty {
                Text(reply.body).font(YonababyFont.body).lineSpacing(6).foregroundStyle(YonababyColor.ink)
            }
            HStack(spacing: 12) {
                Button(reply.liked ? L10n.topicdetailviewBegenildi(String(describing: reply.likeCount)) : L10n.topicdetailviewBegen(String(describing: reply.likeCount))) {
                    Task { await detail.toggleLike(type: "reply", id: reply.id) }
                }
                .disabled(detail.liking)
                .lineLimit(1)
                Button(L10n.topicdetailviewYanitla) { detail.reply(to: reply) }.lineLimit(1)
            }
            .font(YonababyFont.button)
            .foregroundStyle(YonababyColor.accent)
            if !nested, reply.replyCount > 0 || detail.threadOpen.contains(reply.id) {
                let hidden = max(0, reply.replyCount - (detail.threads[reply.id]?.count ?? 0))
                if !detail.threadOpen.contains(reply.id), hidden > 0 {
                    Button(CommunityCopy.moreReplies(hidden)) { Task { await detail.toggleThread(reply.id) } }
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.accent)
                }
                if detail.threadOpen.contains(reply.id) {
                    ForEach(detail.threads[reply.id] ?? []) { child in
                        ForumReplyRow(reply: child, nested: true, detail: detail)
                            .id(child.id)
                            .padding(.leading, 12)
                    }
                    if detail.threadMore[reply.id] == true {
                        Button(CommunityCopy.moreReplies(hidden)) { Task { await detail.moreThread(reply.id) } }
                            .font(YonababyFont.button)
                            .foregroundStyle(YonababyColor.accent)
                    }
                }
            }
        }
        .padding(12)
        .background(detail.highlightReplyId == reply.id ? YonababyColor.accentWash : Color.clear, in: RoundedRectangle(cornerRadius: 16))
    }
}
