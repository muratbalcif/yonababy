import Foundation
import Observation

@MainActor
@Observable
final class TopicComposerViewModel {
    private let community: any CommunityRepositoryProtocol
    private let ads: any AdServing

    var open = false
    var categories: [ForumCategory] = []
    var categoryId: String?
    var title = ""
    var body = ""
    var nickname = ""
    var needsNickname = false
    var busy = false
    var notice: String?
    var rewardPrompt = false
    var outcome: String?

    init(community: any CommunityRepositoryProtocol, ads: (any AdServing)? = nil) {
        self.community = community
        self.ads = ads ?? QuietAds()
    }

    func begin(categories: [ForumCategory], selected: String?, title: String = "") {
        self.categories = categories
        categoryId = selected ?? categories.first?.id
        self.title = title
        body = ""
        nickname = ""
        needsNickname = false
        notice = nil
        open = true
    }

    func close() {
        open = false
        notice = nil
    }

    func prepare() async {
        guard categories.isEmpty else { return }
        do {
            let catalog = try await community.categories()
            categories = catalog.categories
            if categoryId == nil { categoryId = catalog.categories.first?.id }
        } catch {
            notice = CommunityCopy.message(error)
        }
    }

    func save() async -> ForumTopic? {
        guard !busy else { return nil }
        if let error = CommunityCopy.titleError(title) {
            notice = error
            return nil
        }
        if let error = CommunityCopy.bodyError(body) {
            notice = error
            return nil
        }
        guard let categoryId else {
            notice = L10n.topiccomposerviewmodelKategoriSec
            return nil
        }
        if needsNickname, let error = CommunityCopy.nicknameError(nickname) {
            notice = error
            return nil
        }
        if ads.topicNeedsAd() {
            rewardPrompt = true
            return nil
        }
        ads.finishTopic(rewarded: false)
        return await submit(categoryId: categoryId)
    }

    func confirmReward() async -> ForumTopic? {
        guard rewardPrompt, let categoryId else { return nil }
        rewardPrompt = false
        switch await ads.watchReward() {
        case .earned:
            ads.finishTopic(rewarded: true)
        case .unavailable:
            ads.finishTopic(rewarded: true)
            outcome = L10n.topiccomposerviewmodelReklamSuAndaKullanilamiyorIslemSurduruldu
        case .dismissed:
            return nil
        }
        return await submit(categoryId: categoryId)
    }

    func cancelReward() {
        rewardPrompt = false
    }

    private func submit(categoryId: String) async -> ForumTopic? {
        busy = true
        notice = nil
        defer { busy = false }
        do {
            if needsNickname {
                _ = try await community.saveNickname(ForumNicknameBody(nickname: nickname.trimmingCharacters(in: .whitespacesAndNewlines)))
            }
            let topic = try await community.createTopic(ForumTopicBody(
                categoryId: categoryId,
                title: title.trimmingCharacters(in: .whitespacesAndNewlines),
                body: body.trimmingCharacters(in: .whitespacesAndNewlines)
            ))
            open = false
            return topic
        } catch let failure as APIFailure where failure.status == 403 && failure.message.localizedCaseInsensitiveContains("rumuz") {
            needsNickname = true
            notice = failure.message
            return nil
        } catch {
            notice = CommunityCopy.message(error)
            return nil
        }
    }

    func reset() {
        open = false
        categories = []
        categoryId = nil
        title = ""
        body = ""
        nickname = ""
        needsNickname = false
        rewardPrompt = false
        outcome = nil
        busy = false
        notice = nil
    }
}
