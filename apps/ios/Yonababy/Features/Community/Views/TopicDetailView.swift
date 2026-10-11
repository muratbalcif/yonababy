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
                    ProgressView("Yükleniyor")
                        .frame(maxWidth: .infinity)
                } else if let notice = detail.notice, detail.topic == nil {
                    Text(notice).foregroundStyle(YonababyColor.ink)
                    Button("Yeniden dene") { Task { await detail.load(id: topicId, guest: guest) } }
                        .foregroundStyle(YonababyColor.accent)
                } else if let topic = detail.topic {
                    if let noticeText = detail.noticeText, !noticeText.isEmpty {
                        Text(noticeText)
                            .font(.footnote)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    topicCard(topic)
                    Text("Yanıtlar")
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                    if detail.replies.isEmpty {
                        Text("Henüz yorum yok.")
                            .font(.system(size: 15))
                            .foregroundStyle(YonababyColor.muted)
                    } else {
                        ForEach(detail.replies) { reply in
                            replyCard(reply)
                                .id(reply.id)
                        }
                    }
                    if detail.hasMore {
                        Button(detail.busy ? "Yükleniyor" : "Daha fazla yanıt") {
                            Task { await detail.more() }
                        }
                        .disabled(detail.busy)
                        .foregroundStyle(YonababyColor.accent)
                    }
                    replyBox
                    if let notice = detail.notice {
                        Text(notice)
                            .font(.footnote)
                            .foregroundStyle(YonababyColor.ink)
                    }
                }
            }
            .padding(20)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(YonababyColor.background)
        .navigationTitle("Konu")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $detail.reportOpen) {
            reportSheet
        }
        .sheet(isPresented: $detail.editingTopic) {
            TopicEditorView(detail: detail)
        }
        .confirmationDialog(CommunityCopy.deleteTopic, isPresented: $detail.confirmDeleteTopic, titleVisibility: .visible) {
            Button("Sil", role: .destructive) { Task { await detail.deleteTopic() } }
            Button("Vazgeç", role: .cancel) {}
        }
        .confirmationDialog(CommunityCopy.deleteReply, isPresented: $detail.confirmDeleteReply, titleVisibility: .visible) {
            Button("Sil", role: .destructive) { Task { await detail.deleteReply() } }
            Button("Vazgeç", role: .cancel) {}
        }
        .task { await detail.load(id: topicId, guest: guest) }
        .onChange(of: detail.focusToken) { _, _ in
            guard let id = detail.focusReplyId else { return }
            withAnimation { proxy.scrollTo(id, anchor: .center) }
        }
        }
    }

    private func topicCard(_ topic: ForumTopic) -> some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text(topic.title).font(.system(size: 20, weight: .semibold)).foregroundStyle(YonababyColor.ink)
                Text(topic.author.nickname).font(.system(size: 14)).foregroundStyle(YonababyColor.muted)
                Text(topic.body ?? topic.preview ?? "")
                    .font(.system(size: 16))
                    .lineSpacing(8)
                    .foregroundStyle(YonababyColor.ink)
                HStack {
                    Button(topic.liked ? "Beğeniyi geri al" : "Beğen") {
                        Task { await detail.toggleLike(type: "topic", id: topic.id) }
                    }
                    .disabled(detail.liking)
                    .accessibilityLabel(topic.liked ? "Beğeniyi geri al" : "Beğen")
                    Text("\(topic.likeCount)")
                        .foregroundStyle(YonababyColor.muted)
                    Spacer()
                    Button(topic.followed ? "Takibi bırak" : "Takip et") {
                        Task { await detail.toggleFollow() }
                    }
                    .disabled(detail.followingBusy)
                    Button("Şikâyet") { detail.beginReport(type: "topic", id: topic.id) }
                    if detail.ownsTopic {
                        Button("Düzenle") { detail.beginEditTopic() }
                        Button("Sil") { detail.confirmDeleteTopic = true }
                            .disabled(detail.deletingTopic)
                    }
                }
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(YonababyColor.accent)
            }
        }
    }

    private func replyCard(_ reply: ForumReply) -> some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text(reply.author.nickname).font(.system(size: 13)).foregroundStyle(YonababyColor.muted)
                if detail.editingReplyId == reply.id {
                    TextField("Yanıt", text: $detail.editReplyText, axis: .vertical)
                        .lineLimit(3...8)
                        .textFieldStyle(.roundedBorder)
                        .accessibilityLabel("Yanıtı düzenle")
                    HStack {
                        Button(detail.savingReply ? "Kaydediliyor" : "Kaydet") {
                            Task { await detail.saveReply() }
                        }
                        .disabled(detail.savingReply)
                        Button("Vazgeç") { detail.cancelEditReply() }
                            .disabled(detail.savingReply)
                    }
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(YonababyColor.accent)
                } else {
                    Text(reply.body)
                        .font(.system(size: 15))
                        .lineSpacing(6)
                        .foregroundStyle(YonababyColor.ink)
                }
                HStack {
                    Button(reply.liked ? "Beğeniyi geri al" : "Beğen") {
                        Task { await detail.toggleLike(type: "reply", id: reply.id) }
                    }
                    .disabled(detail.liking)
                    Text("\(reply.likeCount)").foregroundStyle(YonababyColor.muted)
                    Spacer()
                    Button("Şikâyet") { detail.beginReport(type: "reply", id: reply.id) }
                    if detail.ownsReply(reply.id) {
                        Button("Düzenle") { detail.beginEditReply(reply.id) }
                        Button("Sil") { detail.askDeleteReply(reply.id) }
                            .disabled(detail.deletingReply)
                    }
                }
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(YonababyColor.accent)
            }
        }
    }

    private var replyBox: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Yanıt yaz").font(.headline).foregroundStyle(YonababyColor.ink)
            TextField("Yanıt", text: $detail.replyText, axis: .vertical)
                .lineLimit(3...8)
                .textFieldStyle(.roundedBorder)
                .accessibilityLabel("Yanıt")
            Button(detail.replying ? "Gönderiliyor" : "Gönder") {
                Task { await detail.sendReply() }
            }
            .confirmationDialog("Kısa bir reklam", isPresented: $detail.rewardPrompt, titleVisibility: .visible) {
                Button("Reklamı İzle ve Devam Et") { Task { await detail.confirmReward() } }
                Button("Vazgeç", role: .cancel) { detail.cancelReward() }
            } message: {
                Text("Bu işlemi tamamlamak için kısa bir reklam izleyebilirsiniz.")
            }
            .disabled(detail.replying)
            .foregroundStyle(YonababyColor.accent)
        }
    }

    private var reportSheet: some View {
        NavigationStack {
            Form {
                Picker("Neden", selection: $detail.reason) {
                    ForEach(CommunityCopy.reasons, id: \.self) { code in
                        Text(CommunityCopy.reasonLabel(code)).tag(code)
                    }
                }
                TextField("Not", text: $detail.note, axis: .vertical)
                    .lineLimit(2...5)
                    .accessibilityLabel("Şikâyet notu")
                if let notice = detail.notice {
                    Text(notice).foregroundStyle(YonababyColor.ink)
                }
                Button(detail.reporting ? "Gönderiliyor" : "Şikâyeti gönder") {
                    Task { await detail.sendReport() }
                }
                .disabled(detail.reporting)
            }
            .navigationTitle("Şikâyet")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Kapat") { detail.reportOpen = false }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}
