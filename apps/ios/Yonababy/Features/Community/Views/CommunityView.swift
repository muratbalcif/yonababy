import SwiftUI

struct CommunityView: View {
    @Bindable var list: CommunityListViewModel
    @Bindable var detail: TopicDetailViewModel
    @Bindable var composer: TopicComposerViewModel
    @Bindable var ads: AdManager
    var guest: Bool

    var body: some View {
        NavigationStack {
            List {
                if let outcome = composer.outcome, !outcome.isEmpty {
                    Text(outcome)
                        .font(.footnote)
                        .foregroundStyle(YonababyColor.ink)
                        .listRowSeparator(.hidden)
                }
                if let noticeText = list.noticeText, !noticeText.isEmpty {
                    Text(noticeText)
                        .font(.footnote)
                        .foregroundStyle(YonababyColor.muted)
                        .listRowSeparator(.hidden)
                        .accessibilityLabel(noticeText)
                }
                tabPicker
                if list.tab != .categories {
                    searchField
                }
                if let name = list.categoryName {
                    Button("Kategori: \(name). Tümünü göster") {
                        Task { await list.clearCategory(guest: guest) }
                    }
                    .font(.subheadline)
                    .foregroundStyle(YonababyColor.accent)
                }
                content
            }
            .listStyle(.plain)
            .scrollContentBackground(.hidden)
            .background(YonababyColor.background)
            .navigationTitle("Topluluk")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Yeni konu") {
                        composer.begin(categories: list.categories, selected: list.categoryId)
                    }
                    .accessibilityLabel("Yeni konu")
                }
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
            .task { await list.load(guest: guest) }
        }
    }

    private var tabPicker: some View {
        Picker("Liste", selection: Binding(
            get: { list.tab },
            set: { next in Task { await list.select(next, guest: guest) } }
        )) {
            ForEach(CommunityTab.allCases) { tab in
                Text(tab.title).tag(tab)
            }
        }
        .pickerStyle(.segmented)
        .listRowSeparator(.hidden)
        .accessibilityLabel("Topluluk sekmeleri")
    }

    private var searchField: some View {
        VStack(alignment: .leading, spacing: 6) {
            TextField("Konu ara", text: Binding(
                get: { list.query },
                set: { list.scheduleSearch($0, guest: guest) }
            ))
            .textFieldStyle(.roundedBorder)
            .textInputAutocapitalization(.never)
            .autocorrectionDisabled()
            .accessibilityLabel("Konu ara")
            if let searchNotice = list.searchNotice {
                Text(searchNotice)
                    .font(.footnote)
                    .foregroundStyle(YonababyColor.muted)
            }
        }
        .listRowSeparator(.hidden)
    }

    @ViewBuilder
    private var content: some View {
        if list.busy && list.items.isEmpty && list.tab != .categories {
            ProgressView("Yükleniyor")
                .frame(maxWidth: .infinity)
                .listRowSeparator(.hidden)
        } else if let notice = list.notice, list.items.isEmpty, list.tab != .categories {
            VStack(alignment: .leading, spacing: 12) {
                Text(notice)
                    .foregroundStyle(YonababyColor.ink)
                Button("Yeniden dene") { Task { await list.load(guest: guest) } }
                    .foregroundStyle(YonababyColor.accent)
            }
            .listRowSeparator(.hidden)
        } else if list.tab == .categories {
            if list.busy && list.categories.isEmpty {
                ProgressView("Yükleniyor")
                    .frame(maxWidth: .infinity)
                    .listRowSeparator(.hidden)
            } else {
                categoryList
            }
        } else if list.items.isEmpty {
            VStack(alignment: .leading, spacing: 8) {
                Text(CommunityCopy.emptyTitle(list.tab, filtered: list.categoryId != nil, searching: list.isSearching))
                    .foregroundStyle(YonababyColor.ink)
                if list.categoryId == nil, let hint = CommunityCopy.emptyHint(list.tab) {
                    Text(hint).font(.subheadline).foregroundStyle(YonababyColor.muted)
                }
            }
            .listRowSeparator(.hidden)
        } else {
            ForEach(Array(list.items.enumerated()), id: \.element.id) { index, topic in
                Button {
                    list.open(topic.id)
                } label: {
                    TopicRow(topic: topic)
                }
                .buttonStyle(.plain)
                .accessibilityHint("Konuyu aç")
                if AdsPolicy.forumNativeAfter(index: index) {
                    NativeAdSlot(unitID: ads.nativeUnitID, visible: ads.nativeVisible, placement: "forum-\(index)")
                }
            }
            if list.hasMore {
                Button(list.busy ? "Yükleniyor" : "Daha fazla") {
                    Task { await list.more(guest: guest) }
                }
                .disabled(list.busy)
                .foregroundStyle(YonababyColor.accent)
            }
        }
    }

    @ViewBuilder
    private var categoryList: some View {
        if list.categories.isEmpty {
            Text(list.notice ?? CommunityCopy.emptyTitle(.categories, filtered: false))
                .foregroundStyle(YonababyColor.ink)
                .listRowSeparator(.hidden)
        } else {
            ForEach(list.categories) { category in
                Button {
                    Task { await list.choose(category, guest: guest) }
                } label: {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(category.name).font(.body.weight(.semibold)).foregroundStyle(YonababyColor.ink)
                        if let description = category.description, !description.isEmpty {
                            Text(description).font(.subheadline).foregroundStyle(YonababyColor.muted)
                        }
                        Text("\(category.topicCount) konu")
                            .font(.footnote)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.vertical, 4)
                }
                .buttonStyle(.plain)
                .accessibilityLabel("\(category.name), \(category.topicCount) konu")
            }
        }
    }
}

private struct TopicRow: View {
    var topic: ForumTopic

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(topic.title)
                .font(.body.weight(.semibold))
                .foregroundStyle(YonababyColor.ink)
            if let preview = topic.preview, !preview.isEmpty {
                Text(preview)
                    .font(.subheadline)
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(3)
            }
            Text("\(topic.author.nickname) · \(topic.replyCount) yanıt · \(topic.likeCount) beğeni")
                .font(.footnote)
                .foregroundStyle(YonababyColor.muted)
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
    }
}
