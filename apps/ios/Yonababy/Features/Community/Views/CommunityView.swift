import SwiftUI

struct CommunityView: View {
    @Bindable var list: CommunityListViewModel
    @Bindable var detail: TopicDetailViewModel
    @Bindable var composer: TopicComposerViewModel
    @Bindable var ads: AdManager
    var guest: Bool
    var onAccount: () -> Void = {}
    var onNotifications: () -> Void = {}
    var forumTopic: String?
    var forumReply: String?
    var onOpenedForum: () -> Void = {}
    var loadUnread: () async -> Int = { 0 }
    @State private var searchOpen = false
    @State private var noticeOpen = false
    @State private var headerOffset: CGFloat = 0
    @State private var unread = 0

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    header
                    if searchOpen { searchField }
                    if !searchOpen && list.query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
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
                .padding(.bottom, 88)
            }
            .coordinateSpace(name: "community")
            .onPreferenceChange(HeaderOffsetKey.self) { headerOffset = $0 }
            .scrollDismissesKeyboard(.interactively)
            .background(YonababyColor.background)
            .overlay(alignment: .bottomTrailing) {
                let compact = headerOffset < -8
                Button {
                    composer.begin(categories: list.categories, selected: list.categoryId)
                } label: {
                    HStack(spacing: 6) {
                        Image(systemName: "plus")
                            .font(YonababyFont.cardTitle)
                        if !compact {
                            Text(CommunityCopy.askAction)
                                .font(YonababyFont.cardTitle)
                        }
                    }
                    .foregroundStyle(YonababyColor.white)
                    .padding(.horizontal, compact ? 14 : 16)
                    .frame(height: 48)
                    .background(YonababyColor.fuchsia)
                    .clipShape(Capsule())
                }
                .accessibilityLabel(CommunityCopy.askAction)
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

    private var header: some View {
        HStack(spacing: 0) {
            Text(L10n.yonababyappTopluluk)
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
                .lineLimit(1)
            Spacer(minLength: 8)
            Button { noticeOpen = true } label: {
                Image(systemName: "info.circle")
                    .frame(width: 44, height: 44)
            }
            .accessibilityLabel(CommunityCopy.noticeDetails)
            Button { searchOpen.toggle() } label: {
                Image(systemName: "magnifyingglass")
                    .frame(width: 44, height: 44)
            }
            .accessibilityLabel(L10n.guideviewAra)
            Button(action: onNotifications) {
                Image(systemName: "bell")
                    .frame(width: 44, height: 44)
                    .overlay(alignment: .topTrailing) {
                        if unread > 0 {
                            Text(unread > 9 ? L10n.communityUnreadOverflow : L10n.commonNumber(String(describing: unread)))
                                .font(YonababyFont.notificationBadge)
                                .foregroundStyle(YonababyColor.white)
                                .padding(.horizontal, 4)
                                .padding(.vertical, 1)
                                .background(YonababyColor.fuchsia)
                                .clipShape(Capsule())
                                .offset(x: -4, y: 6)
                        }
                    }
            }
            .accessibilityLabel(unread > 0 ? L10n.communityviewBildirimlerOkunmamis(String(describing: unread)) : L10n.yonababyappBildirimler)
        }
        .frame(height: 56)
        .foregroundStyle(YonababyColor.ink)
        .background(GeometryReader { proxy in
            Color.clear.preference(key: HeaderOffsetKey.self, value: proxy.frame(in: .named("community")).minY)
        })
    }

    private var tabPicker: some View {
        HStack(spacing: 8) {
            ForEach(CommunityTab.allCases) { tab in
                let on = list.tab == tab
                Button(tab.title) { Task { await list.select(tab, guest: guest) } }
                    .font(YonababyFont.badge)
                    .foregroundStyle(on ? YonababyColor.deepFuchsia : YonababyColor.muted)
                    .frame(maxWidth: .infinity, minHeight: 36, maxHeight: 40)
                    .background(on ? YonababyColor.fuchsiaWash : YonababyColor.white)
                    .clipShape(RoundedRectangle(cornerRadius: 18))
                    .overlay(RoundedRectangle(cornerRadius: 18).stroke(on ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1))
                    .accessibilityAddTraits(on ? .isSelected : [])
            }
        }
        .padding(.bottom, 4)
        .accessibilityLabel(L10n.communityviewToplulukSekmeleri)
    }

    private var searchField: some View {
        VStack(alignment: .leading, spacing: 6) {
            TextField(L10n.communityviewKonuAra, text: Binding(
                get: { list.query },
                set: { list.scheduleSearch($0, guest: guest) }
            ))
            .textInputAutocapitalization(.never)
            .autocorrectionDisabled()
            .yonababyField()
            .accessibilityLabel(L10n.communityviewKonuAra)
            Text(L10n.communityviewBaslikVeMetindeAranirGizliVeSilinmisKonular)
                .font(YonababyFont.caption)
                .foregroundStyle(YonababyColor.muted)
            if let searchNotice = list.searchNotice {
                Text(searchNotice)
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.muted)
            }
        }
        .padding(.bottom, 8)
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
            VStack(alignment: .leading, spacing: 8) {
                Text(list.isSearching ? CommunityCopy.noResults : CommunityCopy.emptyTitle(list.tab, filtered: list.categoryId != nil, searching: false))
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                if !list.isSearching, list.categoryId == nil, let hint = CommunityCopy.emptyHint(list.tab) {
                    Text(hint).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
                }
                if list.tab == .following, !list.isSearching {
                    Button(L10n.communityviewKonulariKesfet) { Task { await list.select(.latest, guest: guest) } }
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                        .frame(minHeight: 44, alignment: .leading)
                }
            }
            .padding(.top, 8)
        } else {
            LazyVStack(alignment: .leading, spacing: 0) {
                ForEach(Array(list.items.enumerated()), id: \.element.id) { index, topic in
                    Button { list.open(topic.id) } label: { TopicRow(topic: topic) }
                        .buttonStyle(.plain)
                        .accessibilityHint(L10n.communityviewKonuyuAc)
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
        if list.categories.isEmpty {
            Text(list.notice ?? L10n.communityviewAcikKategoriYok)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
        } else {
            VStack(spacing: 10) {
                ForEach(list.categories) { category in
                    Button {
                        Task { await list.choose(category, guest: guest) }
                    } label: {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(category.name).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                            Text(L10n.communityviewKonu(String(describing: category.topicCount))).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
                            if let description = category.description, !description.isEmpty {
                                Text(description).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted).lineLimit(3)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(14)
                        .background(YonababyColor.white)
                        .clipShape(RoundedRectangle(cornerRadius: 18))
                        .overlay(RoundedRectangle(cornerRadius: 18).stroke(YonababyColor.border, lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(L10n.communityviewKonua0fc89(String(describing: category.name), String(describing: category.topicCount)))
                }
            }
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

private struct TopicRow: View {
    var topic: ForumTopic

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack(alignment: .firstTextBaseline) {
                if topic.unread {
                    Circle().fill(YonababyColor.fuchsia).frame(width: 6, height: 6)
                }
                Text(topic.category?.name ?? "")
                    .font(YonababyFont.badge)
                    .foregroundStyle(YonababyColor.fuchsia)
                    .lineLimit(1)
                Spacer(minLength: 8)
                if topic.pinned {
                    Text(CommunityCopy.pinned)
                        .font(YonababyFont.badge)
                        .foregroundStyle(YonababyColor.fuchsia)
                }
                Text(CommunityCopy.ago(topic.lastActivityAt ?? topic.createdAt))
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(1)
            }
            Text(topic.title)
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.ink)
                .lineLimit(2)
                .multilineTextAlignment(.leading)
            if topic.status == "hidden" {
                Text(L10n.communityviewBuKonuYayindanKaldirildi)
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(1)
            }
            HStack(spacing: 8) {
                Text(topic.author.nickname.hasPrefix("@") ? topic.author.nickname : L10n.topicdetailviewFormattedValue(String(describing: topic.author.nickname)))
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(1)
                if topic.author.editorial {
                    Text(CommunityCopy.editorial)
                        .font(YonababyFont.badge)
                        .foregroundStyle(YonababyColor.fuchsia)
                        .lineLimit(1)
                }
                Spacer(minLength: 8)
                Text(CommunityCopy.topicMeta(comments: topic.replyCount, likes: topic.likeCount))
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(1)
            }
        }
        .padding(.top, 8)
        .padding(.bottom, 8)
        .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
        .overlay(alignment: .bottom) { Rectangle().fill(YonababyColor.border).frame(height: 1) }
        .accessibilityElement(children: .combine)
    }
}
