import SwiftUI

struct CommunityView: View {
    @Bindable var list: CommunityListViewModel
    @Bindable var detail: TopicDetailViewModel
    @Bindable var composer: TopicComposerViewModel
    @Bindable var ads: AdManager
    var guest: Bool
    var onAccount: () -> Void = {}
    var onNotifications: () -> Void = {}
    var onProfile: () -> Void = {}
    var forumTopic: String?
    var forumReply: String?
    var onOpenedForum: () -> Void = {}
    var loadUnread: () async -> Int = { 0 }
    @State private var noticeOpen = false
    @State private var headerOffset: CGFloat = 0
    @State private var unread = 0

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    HomeHeader(unread: unread, onNotifications: onNotifications, onProfile: onProfile)
                    CommunityIntroduction { noticeOpen = true }
                    CommunitySearchField(text: Binding(
                        get: { list.query },
                        set: { list.scheduleSearch($0, guest: guest) }
                    ))
                    if !list.query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        Text(L10n.communityviewBaslikVeMetindeAranirGizliVeSilinmisKonular)
                            .font(YonababyFont.caption)
                            .foregroundStyle(YonababyColor.homeTextSecondary)
                        if let searchNotice = list.searchNotice {
                            Text(searchNotice).font(YonababyFont.caption).foregroundStyle(YonababyColor.homeTextSecondary)
                        }
                    }
                    if list.query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        ForumPromptSection(list: list) { prompt in
                            if guest {
                                list.hold(prompt)
                            } else {
                                composer.begin(categories: list.categories, selected: prompt.categoryId, title: prompt.question)
                            }
                        }
                    }
                    tabPicker
                    if let outcome = composer.outcome, !outcome.isEmpty {
                        Text(outcome)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.ink)
                            .lineLimit(2)
                    }
                    if let name = list.categoryName {
                        Button(L10n.communityviewKategoriTumunuGoster(String(describing: name))) {
                            Task { await list.clearCategory(guest: guest) }
                        }
                        .font(YonababyFont.badge)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                        .frame(minHeight: 44, alignment: .leading)
                    }
                    content
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 112)
                .background(GeometryReader { proxy in
                    Color.clear.preference(key: HeaderOffsetKey.self, value: proxy.frame(in: .named("community")).minY)
                })
            }
            .coordinateSpace(name: "community")
            .onPreferenceChange(HeaderOffsetKey.self) { headerOffset = $0 }
            .scrollDismissesKeyboard(.interactively)
            .background(YonababyColor.homeBackground)
            .overlay(alignment: .bottomTrailing) {
                AskQuestionButton(expanded: headerOffset > -8) {
                    composer.begin(categories: list.categories, selected: list.categoryId)
                }
                .padding(.trailing, 16)
                .padding(.bottom, 16)
            }
            .sheet(isPresented: $noticeOpen) {
                NavigationStack {
                    ScrollView {
                        VStack(alignment: .leading, spacing: 12) {
                            Text(CommunityCopy.homeNotice)
                                .font(YonababyFont.body)
                                .foregroundStyle(YonababyColor.ink)
                            if let noticeText = list.noticeText, !noticeText.isEmpty {
                                Text(noticeText)
                                    .font(YonababyFont.bodySmall)
                                    .foregroundStyle(YonababyColor.muted)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(20)
                    }
                    .background(YonababyColor.background)
                    .navigationTitle(CommunityCopy.noticeDetails)
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button(L10n.guideviewKapat) { noticeOpen = false }
                        }
                    }
                }
                .presentationDetents([.medium])
            }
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
            .task {
                await list.load(guest: guest)
                unread = await loadUnread()
            }
            .onChange(of: guest) { _, isGuest in
                guard !isGuest, let prompt = list.pendingPrompt else { return }
                list.pendingPrompt = nil
                list.accountPrompt = false
                composer.begin(categories: list.categories, selected: prompt.categoryId, title: prompt.question)
            }
            .alert(CommunityCopy.accountTitle, isPresented: $list.accountPrompt) {
                Button(L10n.communityviewGiris) { onAccount() }
                Button(L10n.yonababyappVazgec, role: .cancel) {
                    list.pendingPrompt = nil
                }
            } message: {
                Text(CommunityCopy.account)
            }
            .onChange(of: forumTopic, initial: true) { _, id in
                guard let id, !id.isEmpty else { return }
                detail.focusReplyId = forumReply
                list.opened = id
                onOpenedForum()
            }
        }
    }

    private var tabPicker: some View {
        CommunityFilterTabs(selected: list.tab) { tab in
            Task { await list.select(tab, guest: guest) }
        }
        .accessibilityLabel(L10n.communityviewToplulukSekmeleri)
    }

    @ViewBuilder
    private var content: some View {
        if list.tab == .following, guest {
            VStack(alignment: .leading, spacing: 8) {
                Text(L10n.communityviewTakipIcinHesapGerekir)
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                Text(L10n.communityviewKonuTakibiKayitliHesaplaAcilirOkumaMisafirOturumuyla)
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
            }
            .padding(.top, 8)
        } else if list.busy && list.items.isEmpty && list.tab != .categories {
            VStack(spacing: 0) {
                ForEach(0..<4, id: \.self) { _ in ForumSkeletonRow() }
            }
        } else if let notice = list.notice, list.items.isEmpty, list.tab != .categories {
            VStack(alignment: .leading, spacing: 12) {
                Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                SecondaryButton(title: L10n.homeviewTekrarDene, enabled: !list.busy) { Task { await list.load(guest: guest) } }
            }
        } else if list.tab == .categories {
            if list.busy && list.categories.isEmpty {
                VStack(spacing: 0) {
                    ForEach(0..<4, id: \.self) { _ in ForumSkeletonRow() }
                }
            } else {
                categoryList
            }
        } else if list.items.isEmpty {
            CommunityEmptyPanel(
                searching: list.isSearching,
                title: list.tab == .latest && list.categoryId == nil ? L10n.communityBosBaslik : CommunityCopy.emptyTitle(list.tab, filtered: list.categoryId != nil, searching: false),
                hint: list.isSearching || list.categoryId != nil ? nil : (list.tab == .latest ? L10n.communityBosMetin as String? : CommunityCopy.emptyHint(list.tab)),
                secondary: list.tab == .following ? L10n.communityviewKonulariKesfet : L10n.communityKategorileriKesfet,
                onAsk: { composer.begin(categories: list.categories, selected: list.categoryId) },
                onSecondary: {
                    Task { await list.select(list.tab == .following ? .latest : .categories, guest: guest) }
                }
            )
        } else {
            LazyVStack(alignment: .leading, spacing: 12) {
                ForEach(Array(list.items.enumerated()), id: \.element.id) { index, topic in
                    CommunityPostCard(
                        topic: topic,
                        onOpen: { list.open(topic.id) },
                        onLike: { Task { await list.toggleLike(id: topic.id, guest: guest) } },
                        onFollow: { Task { await list.toggleFollow(id: topic.id, guest: guest) } }
                    )
                    .onAppear {
                        if list.hasMore, index >= list.items.count - 4 {
                            Task { await list.more(guest: guest) }
                        }
                    }
                    if list.tab == .latest, ads.nativeVisible, ads.showsForumBanner(index: index) {
                        NativeAdSlot(unitID: ads.nativeUnitID(for: "forum"), visible: ads.nativeVisible, placement: "forum")
                    }
                }
                if let notice = list.notice, !list.items.isEmpty {
                    Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.error)
                    SecondaryButton(title: L10n.homeviewTekrarDene, enabled: !list.busy) {
                        Task { await list.more(guest: guest) }
                    }
                }
            }
        }
    }

    @ViewBuilder
    private var categoryList: some View {
        CommunityCategoryGrid(categories: list.categories) { category in
            Task { await list.choose(category, guest: guest) }
        }
    }
}

private struct HeaderOffsetKey: PreferenceKey {
    static var defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = nextValue() }
}

private struct ForumSkeletonRow: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            RoundedRectangle(cornerRadius: 4).fill(YonababyColor.border).frame(width: 120, height: 10)
            RoundedRectangle(cornerRadius: 4).fill(YonababyColor.border).frame(maxWidth: .infinity).frame(height: 14)
            RoundedRectangle(cornerRadius: 4).fill(YonababyColor.border).frame(width: 160, height: 10)
        }
        .padding(.vertical, 12)
        .accessibilityHidden(true)
    }
}
