import SwiftUI

enum CommunityArt {
    case weeks, symptoms, nutrition, birth, baby, spirit, chat

    static func resolve(name: String, description: String? = nil) -> CommunityArt {
        let text = fold("\(name) \(description ?? "")")
        if contains(text, "hafta", "trimester", "gelisim") { return .weeks }
        if contains(text, "belirti", "agri", "bulanti", "uyku", "yorgun") { return .symptoms }
        if contains(text, "beslen", "vitamin", "gida", "gunluk yasam") { return .nutrition }
        if contains(text, "dogum", "hazirlik", "canta") { return .birth }
        if contains(text, "bakim") { return .baby }
        if contains(text, "manevi", "dua", "duygu") { return .spirit }
        return .chat
    }

    var wash: Color {
        switch self {
        case .weeks: YonababyColor.homeSurfaceLavender
        case .symptoms, .chat: YonababyColor.homeSurfacePink
        case .nutrition: YonababyColor.homeSurfaceGreenSoft
        case .birth: YonababyColor.homeSurfaceBlueSoft
        case .baby: YonababyColor.homeSurfacePeach
        case .spirit: YonababyColor.homeSurfaceSpirit
        }
    }

    var accent: Color {
        switch self {
        case .weeks: YonababyColor.homeCalendar
        case .symptoms: YonababyColor.homeHealth
        case .nutrition: YonababyColor.homeNutrition
        case .birth: YonababyColor.homeBirth
        case .baby: YonababyColor.homeBaby
        case .spirit: YonababyColor.homeSpiritSoft
        case .chat: YonababyColor.homePrimary
        }
    }

    var symbol: String {
        switch self {
        case .weeks: "calendar"
        case .symptoms: "heart.text.square"
        case .nutrition: "leaf"
        case .birth: "bag"
        case .baby: "figure.and.child.holdinghands"
        case .spirit: "book"
        case .chat: "bubble.left.and.bubble.right"
        }
    }

    private static func contains(_ text: String, _ tokens: String...) -> Bool {
        tokens.contains { text.contains($0) }
    }

    private static func fold(_ value: String) -> String {
        value.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: Locale(identifier: "tr_TR"))
            .replacingOccurrences(of: "ı", with: "i")
    }
}

struct CommunityIntroduction: View {
    var onInfo: () -> Void

    var body: some View {
        HStack(alignment: .center, spacing: 12) {
            Button(action: onInfo) {
                Image(systemName: "person.2")
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(width: 48, height: 48)
                    .background(YonababyColor.homeSurfacePink)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
            }
            .buttonStyle(.plain)
            .accessibilityLabel(CommunityCopy.noticeDetails)
            VStack(alignment: .leading, spacing: 2) {
                Text(L10n.yonababyappTopluluk)
                    .font(YonababyFont.homeGreeting)
                    .foregroundStyle(YonababyColor.homeText)
                    .lineLimit(1)
                    .accessibilityAddTraits(.isHeader)
                Text(L10n.communityTanitim)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
                    .lineLimit(2)
            }
            Spacer(minLength: 0)
        }
    }
}

struct CommunitySearchField: View {
    var hint = L10n.communityTopluluktaAra
    @Binding var text: String

    var body: some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass").foregroundStyle(YonababyColor.homeTextSecondary)
            TextField(hint, text: $text)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            if !text.isEmpty {
                Button { text = "" } label: {
                    Image(systemName: "xmark.circle.fill").foregroundStyle(YonababyColor.homeTextSecondary)
                }
                .accessibilityLabel(L10n.guideviewAra)
                .frame(minWidth: 44, minHeight: 44)
            }
        }
        .padding(.horizontal, 14)
        .frame(minHeight: 48)
        .homeSurface(radius: 24)
    }
}

struct CommunityFilterTabs: View {
    var selected: CommunityTab
    var onSelect: (CommunityTab) -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(CommunityTab.allCases) { tab in
                    let on = selected == tab
                    Button { onSelect(tab) } label: {
                        HStack(spacing: 6) {
                            Image(systemName: symbol(tab)).font(.system(size: 14, weight: .semibold))
                            Text(tab.title).font(YonababyFont.button).lineLimit(1)
                        }
                        .foregroundStyle(on ? YonababyColor.white : YonababyColor.homeText)
                        .padding(.horizontal, 14)
                        .frame(minHeight: 44)
                        .background {
                            if on {
                                Capsule().fill(LinearGradient(colors: [YonababyColor.homePrimary, YonababyColor.homeFabEnd], startPoint: .leading, endPoint: .trailing))
                            } else {
                                Capsule().fill(YonababyColor.homeSurfacePink)
                            }
                        }
                        .overlay { if !on { Capsule().stroke(YonababyColor.homeBorder, lineWidth: 1) } }
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(on ? .isSelected : [])
                }
            }
        }
    }

    private func symbol(_ tab: CommunityTab) -> String {
        switch tab {
        case .latest: "clock"
        case .categories: "square.grid.2x2"
        case .popular: "flame"
        case .following: "bookmark"
        }
    }
}

struct CommunityPostCard: View {
    var topic: ForumTopic
    var onOpen: () -> Void
    var onLike: () -> Void
    var onFollow: () -> Void

    @State private var menu = false

    var body: some View {
        let art = CommunityArt.resolve(name: topic.category?.name ?? "")
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                HStack(spacing: 6) {
                    Image(systemName: art.symbol).font(.system(size: 12, weight: .semibold))
                    Text(topic.category?.name ?? "").lineLimit(1)
                }
                .font(YonababyFont.homeLabel)
                .foregroundStyle(art.accent)
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .background(art.wash)
                .clipShape(Capsule())
                Spacer(minLength: 4)
                Text(CommunityCopy.ago(topic.lastActivityAt ?? topic.createdAt))
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
                    .lineLimit(1)
                Button { menu = true } label: {
                    Image(systemName: "ellipsis").frame(width: 44, height: 44)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(L10n.guideviewDahaFazla)
            }
            Button(action: onOpen) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(topic.title)
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.homeText)
                        .lineLimit(2)
                        .multilineTextAlignment(.leading)
                    if let preview = topic.preview, !preview.isEmpty {
                        Text(preview)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.homeTextSecondary)
                            .lineLimit(3)
                            .multilineTextAlignment(.leading)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .buttonStyle(.plain)
            HStack(spacing: 8) {
                CommunityAvatar(name: topic.author.nickname, size: 32)
                Text(handle(topic.author.nickname))
                    .font(YonababyFont.homeLabel)
                    .foregroundStyle(YonababyColor.homeText)
                    .lineLimit(1)
                Spacer(minLength: 4)
                Button(action: onOpen) {
                    Label("\(topic.replyCount)", systemImage: "bubble.left")
                        .font(YonababyFont.caption)
                        .foregroundStyle(YonababyColor.homeTextSecondary)
                        .frame(minHeight: 44)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(L10n.communitycopyYorumBegeni(String(topic.replyCount), String(topic.likeCount)))
                Button(action: onLike) {
                    Label("\(topic.likeCount)", systemImage: topic.liked ? "heart.fill" : "heart")
                        .font(YonababyFont.caption)
                        .foregroundStyle(topic.liked ? YonababyColor.homePrimary : YonababyColor.homeTextSecondary)
                        .frame(minHeight: 44)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(16)
        .homeSurface(radius: 24)
        .sheet(isPresented: $menu) {
            VStack(alignment: .leading, spacing: 4) {
                ShareLink(item: shareText) {
                    Text(CommunityCopy.share).frame(maxWidth: .infinity, alignment: .leading).frame(minHeight: 48)
                }
                Button(topic.followed ? L10n.profileactivityviewTakibiBirak : L10n.topicdetailviewTakipEt) {
                    menu = false
                    onFollow()
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .frame(minHeight: 48)
            }
            .padding(20)
            .presentationDetents([.height(180)])
        }
    }

    private var shareText: String {
        [topic.title, topic.preview ?? ""].filter { !$0.isEmpty }.joined(separator: "\n\n")
    }

    private func handle(_ name: String) -> String {
        let trimmed = name.trimmingCharacters(in: .whitespaces)
        if trimmed.isEmpty { return "" }
        return trimmed.hasPrefix("@") ? trimmed : "@\(trimmed)"
    }
}

struct CommunityAvatar: View {
    var name: String
    var size: CGFloat

    var body: some View {
        let colors = palette
        Text(initial)
            .font(size < 36 ? YonababyFont.homeLabel : YonababyFont.cardTitle)
            .foregroundStyle(colors.1)
            .frame(width: size, height: size)
            .background(colors.0)
            .clipShape(Circle())
            .accessibilityHidden(true)
    }

    private var initial: String {
        let trimmed = name.trimmingCharacters(in: .whitespaces)
        guard let first = trimmed.first else { return "•" }
        return String(first).uppercased(with: Locale(identifier: "tr_TR"))
    }

    private var palette: (Color, Color) {
        let pairs: [(Color, Color)] = [
            (YonababyColor.homeSurfacePink, YonababyColor.homeHealth),
            (YonababyColor.homeSurfaceLavender, YonababyColor.homeCalendar),
            (YonababyColor.homeSurfaceGreenSoft, YonababyColor.homeNutrition),
            (YonababyColor.homeSurfaceBlueSoft, YonababyColor.homeBirth),
            (YonababyColor.homeSurfacePeach, YonababyColor.homeBaby),
            (YonababyColor.homeSurfaceSpirit, YonababyColor.homeSpiritSoft),
        ]
        let key = name.trimmingCharacters(in: .whitespaces).lowercased()
        if key.isEmpty { return pairs[0] }
        let index = abs(key.hashValue) % pairs.count
        return pairs[index]
    }
}

struct CommunityCategoryGrid: View {
    var categories: [ForumCategory]
    var onOpen: (ForumCategory) -> Void

    private let columns = [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)]

    var body: some View {
        if categories.isEmpty {
            Text(L10n.communityviewAcikKategoriYok)
                .font(YonababyFont.body)
                .foregroundStyle(YonababyColor.homeTextSecondary)
        } else {
            LazyVGrid(columns: columns, spacing: 12) {
                ForEach(categories) { category in
                    let art = CommunityArt.resolve(name: category.name, description: category.description)
                    Button { onOpen(category) } label: {
                        VStack(alignment: .leading, spacing: 8) {
                            Image(systemName: art.symbol).font(.system(size: 22)).foregroundStyle(art.accent)
                            Text(category.name).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText).lineLimit(2).multilineTextAlignment(.leading)
                            Text(L10n.communityviewKonu(String(category.topicCount))).font(YonababyFont.caption).foregroundStyle(YonababyColor.homeTextSecondary)
                            HStack { Spacer(); Image(systemName: "arrow.right").foregroundStyle(art.accent) }
                        }
                        .frame(maxWidth: .infinity, minHeight: 132, alignment: .leading)
                        .padding(14)
                        .background(art.wash)
                        .clipShape(RoundedRectangle(cornerRadius: 24))
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }
}

struct CommunityEmptyPanel: View {
    var searching: Bool
    var title: String
    var hint: String?
    var secondary: String?
    var onAsk: () -> Void
    var onSecondary: (() -> Void)?

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(searching ? CommunityCopy.noResults : title)
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.homeText)
            if !searching, let hint {
                Text(hint).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeTextSecondary)
            }
            if !searching {
                Button(action: onAsk) {
                    Text(CommunityCopy.askAction)
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.white)
                        .frame(maxWidth: .infinity, minHeight: 52)
                        .background(LinearGradient(colors: [YonababyColor.homePrimary, YonababyColor.homeFabEnd], startPoint: .leading, endPoint: .trailing))
                        .clipShape(Capsule())
                }
                .buttonStyle(.plain)
            }
            if !searching, let secondary, let onSecondary {
                Button(secondary, action: onSecondary)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(minHeight: 44, alignment: .leading)
            }
        }
        .padding(.top, 8)
    }
}

struct AskQuestionButton: View {
    var expanded: Bool
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                Image(systemName: "plus")
                if expanded { Text(CommunityCopy.askAction).lineLimit(1) }
            }
            .font(YonababyFont.button)
            .foregroundStyle(YonababyColor.white)
            .padding(.horizontal, expanded ? 18 : 16)
            .frame(minHeight: 56)
            .background(LinearGradient(colors: [YonababyColor.homePrimary, YonababyColor.homeFabEnd], startPoint: .leading, endPoint: .trailing))
            .clipShape(Capsule())
            .shadow(color: YonababyColor.homePrimary.opacity(0.28), radius: 10, y: 4)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(CommunityCopy.askAction)
    }
}
