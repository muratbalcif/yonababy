import SwiftUI

struct ForumPromptSection: View {
    @Bindable var list: CommunityListViewModel
    var onOpen: (ForumPrompt) -> Void

    var body: some View {
        if list.prompts.isEmpty && list.dailyPrompt == nil && list.promptsNotice == nil {
            EmptyView()
        } else {
            VStack(alignment: .leading, spacing: 10) {
                if let daily = list.dailyPrompt {
                    VStack(alignment: .leading, spacing: 8) {
                        Label(CommunityCopy.dailyQuestion, systemImage: "bubble.left")
                            .font(YonababyFont.cardTitle)
                            .foregroundStyle(YonababyColor.deepFuchsia)
                        Text(daily.question)
                            .font(YonababyFont.cardTitle)
                            .foregroundStyle(YonababyColor.ink)
                        Button(CommunityCopy.openWithQuestion) { onOpen(daily) }
                            .font(YonababyFont.button)
                            .foregroundStyle(YonababyColor.white)
                            .frame(maxWidth: .infinity, minHeight: 44)
                            .background(YonababyColor.fuchsia)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(YonababyColor.white)
                    .clipShape(RoundedRectangle(cornerRadius: 20))
                }
                if let promptsNotice = list.promptsNotice, list.prompts.isEmpty {
                    Text(promptsNotice)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                }
                if !list.prompts.isEmpty {
                    Text(CommunityCopy.readyQuestions)
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.ink)
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(categories, id: \.id) { category in
                                let active = category.id == selected
                                Button(category.name) { list.promptCategoryId = category.id }
                                    .font(YonababyFont.badge)
                                    .foregroundStyle(active ? YonababyColor.white : YonababyColor.deepFuchsia)
                                    .padding(.horizontal, 12)
                                    .frame(minHeight: 36)
                                    .background(active ? YonababyColor.fuchsia : YonababyColor.fuchsiaWash)
                                    .clipShape(Capsule())
                            }
                        }
                    }
                    ForEach(list.prompts.filter { $0.categoryId == selected }) { prompt in
                        Button(prompt.question) { onOpen(prompt) }
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.ink)
                            .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                            .padding(.horizontal, 14)
                            .background(YonababyColor.white)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                    }
                }
            }
            .padding(.bottom, 12)
        }
    }

    private var categories: [(id: String, name: String)] {
        var seen: [String] = []
        return list.prompts.compactMap { prompt in
            guard !seen.contains(prompt.categoryId) else { return nil }
            seen.append(prompt.categoryId)
            return (prompt.categoryId, prompt.categoryName)
        }
    }

    private var selected: String? {
        if let current = list.promptCategoryId, categories.contains(where: { $0.id == current }) {
            return current
        }
        return categories.first?.id
    }
}
