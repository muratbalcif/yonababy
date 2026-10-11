import SwiftUI

struct CommunityView: View {
    @Bindable var list: CommunityListViewModel
    @Bindable var detail: TopicDetailViewModel
    @Bindable var composer: TopicComposerViewModel
    @Bindable var ads: AdManager
    var guest: Bool
    var onNotifications: () -> Void = {}
    var forumTopic: String?
    var forumReply: String?
    var onOpenedForum: () -> Void = {}
    @State private var searchOpen = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    header
                    if searchOpen { searchField }
                    Text("Bu yolculukta yalnız değilsin. Deneyimlerini paylaş, birbirine destek ol.")
                        .font(.system(size: 15))
                        .foregroundStyle(YonababyColor.muted)
                        .padding(.top, 8)
                        .padding(.bottom, 12)
                    if let outcome = composer.outcome, !outcome.isEmpty {
                        Text(outcome).font(.system(size: 13)).foregroundStyle(YonababyColor.ink)
                    }
                    if let noticeText = list.noticeText, !noticeText.isEmpty {
                        Text(noticeText).font(.system(size: 13)).foregroundStyle(YonababyColor.muted)
                    }
                    askCard
                    tabPicker
                    if let name = list.categoryName {
                        Button("Kategori: \(name). Tümünü göster") {
                            Task { await list.clearCategory(guest: guest) }
                        }
                        .font(.system(size: 13, weight: .medium))
                        .foregroundStyle(YonababyColor.deepFuchsia)
                        .frame(minHeight: 44, alignment: .leading)
                    }
                    content
                }
                .padding(.horizontal, 20)
                .padding(.bottom, 24)
            }
            .scrollDismissesKeyboard(.interactively)
            .background(YonababyColor.background)
            .navigationDestination(item: $list.opened) { id in
                TopicDetailView(detail: detail, topicId: id, guest: guest)
                    .onChange(of: detail.changedTopic) { _, topic in
                        if let topic { list.replace(topic) }
                    }
                    .onChange(of: detail.removedTopicId) { _, id in
                        if let id { list.remove(id) }
                    }
            }
            .sheet(isPresented: $composer.open) {
                TopicComposerView(composer: composer)
            }
            .refreshable { await list.load(guest: guest) }
            .task { await list.load(guest: guest) }
            .onChange(of: forumTopic, initial: true) { _, id in
                guard let id, !id.isEmpty else { return }
                detail.focusReplyId = forumReply
                list.opened = id
                onOpenedForum()
            }
        }
    }

    private var header: some View {
        HStack {
            Text("Topluluk")
                .font(.system(size: 22, weight: .semibold))
                .foregroundStyle(YonababyColor.ink)
            Spacer()
            Button { searchOpen.toggle() } label: {
                Image(systemName: "magnifyingglass")
                    .frame(width: 44, height: 44)
            }
            .accessibilityLabel("Ara")
            Button(action: onNotifications) {
                Image(systemName: "bell")
                    .frame(width: 44, height: 44)
            }
            .accessibilityLabel("Bildirimler")
        }
        .foregroundStyle(YonababyColor.ink)
    }

    private var askCard: some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text("Aklında bir soru mu var?")
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundStyle(YonababyColor.ink)
                Text("Diğer anne adaylarına sor, deneyimlerini paylaş.")
                    .font(.system(size: 14))
                    .foregroundStyle(YonababyColor.muted)
                PrimaryButton(title: "Konu oluştur", enabled: !list.busy) {
                    composer.begin(categories: list.categories, selected: list.categoryId)
                }
            }
        }
        .padding(.vertical, 12)
    }

    private var tabPicker: some View {
        HStack(spacing: 8) {
            ForEach(CommunityTab.allCases) { tab in
                let on = list.tab == tab
                Button(tab.title) { Task { await list.select(tab, guest: guest) } }
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(on ? YonababyColor.deepFuchsia : YonababyColor.muted)
                    .frame(maxWidth: .infinity, minHeight: 40)
                    .background(on ? YonababyColor.fuchsiaWash : YonababyColor.white)
                    .clipShape(RoundedRectangle(cornerRadius: 18))
                    .overlay(RoundedRectangle(cornerRadius: 18).stroke(on ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1))
                    .accessibilityAddTraits(on ? .isSelected : [])
            }
        }
        .padding(.bottom, 8)
        .accessibilityLabel("Topluluk sekmeleri")
    }

    private var searchField: some View {
        VStack(alignment: .leading, spacing: 6) {
            TextField("Konu ara", text: Binding(
                get: { list.query },
                set: { list.scheduleSearch($0, guest: guest) }
            ))
            .textInputAutocapitalization(.never)
            .autocorrectionDisabled()
            .yonababyField()
            .accessibilityLabel("Konu ara")
            Text("Başlık ve metinde aranır. Gizli ve silinmiş konular listelenmez.")
                .font(.system(size: 12))
                .foregroundStyle(YonababyColor.muted)
            if let searchNotice = list.searchNotice {
                Text(searchNotice)
                    .font(.system(size: 12))
                    .foregroundStyle(YonababyColor.muted)
            }
        }
        .padding(.bottom, 8)
    }

    @ViewBuilder
    private var content: some View {
        if list.tab == .following, guest {
            VStack(alignment: .leading, spacing: 8) {
                Text("Takip için hesap gerekir.")
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(YonababyColor.ink)
                Text("Konu takibi kayıtlı hesapla açılır. Okuma misafir oturumuyla sürer.")
                    .font(.system(size: 15))
                    .foregroundStyle(YonababyColor.muted)
            }
            .padding(.top, 8)
        } else if list.busy && list.items.isEmpty && list.tab != .categories {
            ProgressView("Yükleniyor")
                .tint(YonababyColor.fuchsia)
                .frame(maxWidth: .infinity)
                .padding(.top, 24)
        } else if let notice = list.notice, list.items.isEmpty, list.tab != .categories {
            VStack(alignment: .leading, spacing: 12) {
                Text(notice).font(.system(size: 16)).foregroundStyle(YonababyColor.error)
                SecondaryButton(title: "Tekrar dene", enabled: !list.busy) { Task { await list.load(guest: guest) } }
            }
        } else if list.tab == .categories {
            if list.busy && list.categories.isEmpty {
                ProgressView("Yükleniyor")
                    .tint(YonababyColor.fuchsia)
                    .frame(maxWidth: .infinity)
            } else {
                categoryList
            }
        } else if list.items.isEmpty {
            VStack(alignment: .leading, spacing: 8) {
                Text(listCaption).font(.system(size: 12)).foregroundStyle(YonababyColor.muted)
                Text(CommunityCopy.emptyTitle(list.tab, filtered: list.categoryId != nil, searching: list.isSearching))
                    .font(.system(size: 16))
                    .foregroundStyle(YonababyColor.muted)
                if list.categoryId == nil, let hint = CommunityCopy.emptyHint(list.tab) {
                    Text(hint).font(.system(size: 16)).foregroundStyle(YonababyColor.ink)
                }
            }
        } else {
            VStack(alignment: .leading, spacing: 10) {
                Text(listCaption).font(.system(size: 12)).foregroundStyle(YonababyColor.muted)
                ForEach(Array(list.items.enumerated()), id: \.element.id) { index, topic in
                    Button { list.open(topic.id) } label: { TopicRow(topic: topic) }
                        .buttonStyle(.plain)
                        .accessibilityHint("Konuyu aç")
                    if list.tab == .latest, AdsPolicy.forumNativeAfter(index: index) {
                        NativeAdSlot(unitID: ads.nativeUnitID, visible: ads.nativeVisible, placement: "forum-\(index)")
                    }
                }
                if list.hasMore {
                    SecondaryButton(title: list.busy ? "Yükleniyor" : "Daha fazla", enabled: !list.busy) {
                        Task { await list.more(guest: guest) }
                    }
                }
            }
        }
    }

    private var listCaption: String {
        switch list.tab {
        case .popular: "Sıra yanıt sayısı, sonra beğeni, sonra son harekettir. Sabitlenen konular üstte."
        case .following: "Takip edilen konular son harekete göre sıralanır."
        default: "Son hareket zamanına göre. Sabitlenen konular üstte."
        }
    }

    @ViewBuilder
    private var categoryList: some View {
        if list.categories.isEmpty {
            Text(list.notice ?? "Açık kategori yok.")
                .font(.system(size: 16))
                .foregroundStyle(YonababyColor.muted)
        } else {
            VStack(spacing: 10) {
                ForEach(list.categories) { category in
                    Button {
                        Task { await list.choose(category, guest: guest) }
                    } label: {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(category.name).font(.system(size: 17, weight: .semibold)).foregroundStyle(YonababyColor.ink)
                            Text("\(category.topicCount) konu").font(.system(size: 13)).foregroundStyle(YonababyColor.muted)
                            if let description = category.description, !description.isEmpty {
                                Text(description).font(.system(size: 14)).foregroundStyle(YonababyColor.muted).lineLimit(3)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(14)
                        .background(YonababyColor.white)
                        .clipShape(RoundedRectangle(cornerRadius: 18))
                        .overlay(RoundedRectangle(cornerRadius: 18).stroke(YonababyColor.border, lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("\(category.name), \(category.topicCount) konu")
                }
            }
        }
    }
}

private struct TopicRow: View {
    var topic: ForumTopic

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(topic.author.nickname)
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(YonababyColor.spiritual)
            if let category = topic.category?.name, !category.isEmpty {
                Text(category).font(.system(size: 13)).foregroundStyle(YonababyColor.muted)
            }
            Text(topic.title)
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(YonababyColor.ink)
                .lineLimit(2)
            let marks = [topic.pinned ? "Sabit" : nil, topic.resolved ? "Çözüldü" : nil].compactMap { $0 }
            if !marks.isEmpty {
                Text(marks.joined(separator: " · "))
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(YonababyColor.fuchsia)
            }
            if let preview = topic.preview, !preview.isEmpty {
                Text(preview)
                    .font(.system(size: 15))
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(4)
            }
            Text("\(topic.replyCount) cevap    \(topic.likeCount) beğeni")
                .font(.system(size: 13))
                .foregroundStyle(YonababyColor.sage)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 18))
        .accessibilityElement(children: .combine)
    }
}
