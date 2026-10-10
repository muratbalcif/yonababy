import Foundation
import Observation

@MainActor
protocol JournalRewardPlaying: AnyObject {
    func watch(customData: String) async -> AdRewardResult
}

@MainActor
final class SilentJournalReward: JournalRewardPlaying {
    func watch(customData: String) async -> AdRewardResult { .unavailable }
}

@MainActor
final class PhotoRewardBridge: JournalRewardPlaying {
    private let ads: any AdServing

    init(ads: any AdServing) {
        self.ads = ads
    }

    func watch(customData: String) async -> AdRewardResult {
        await ads.watchPhotoReward(customData: customData)
    }
}

@MainActor
@Observable
final class JournalPhotoModel {
    private let journal: any JournalRepositoryProtocol
    private let rewards: any JournalRewardPlaying

    var allowance: PhotoAllowance?
    var pending: Data?
    var notice: String?
    var busy = false
    private var rewardOpen = false
    private(set) var uploads = 0

    init(journal: any JournalRepositoryProtocol, rewards: any JournalRewardPlaying) {
        self.journal = journal
        self.rewards = rewards
    }

    var summary: String {
        guard let allowance else { return "" }
        if allowance.entryPhotoRemaining == 0 { return JournalCopy.photoLimit }
        if allowance.freeAvailable { return JournalCopy.photoFree }
        if allowance.rewardRequired { return JournalCopy.photoNeedsAd }
        return JournalCopy.photoUsed
    }

    func stage(_ data: Data) {
        pending = data
        notice = nil
    }

    func refresh(entryId: String) async {
        do {
            allowance = try await journal.photoAllowance(entryId: entryId)
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            notice = JournalCopy.photoKept
        }
    }

    func submit(entryId: String) async {
        guard let pending, !busy else { return }
        busy = true
        defer { busy = false }
        if allowance == nil {
            await refresh(entryId: entryId)
        }
        guard let allowance else { return }
        if allowance.entryPhotoRemaining == 0 {
            notice = JournalCopy.photoLimit
            return
        }
        if allowance.rewardRequired {
            guard allowance.rewardVerification else {
                notice = JournalCopy.photoAdUnavailable
                return
            }
            let before = allowance.rewardAvailable
            let challenge: PhotoChallenge
            do {
                challenge = try await journal.photoChallenge()
            } catch {
                notice = JournalCopy.photoAdUnavailable
                return
            }
            guard !rewardOpen else { return }
            rewardOpen = true
            let watched = await rewards.watch(customData: challenge.customData)
            rewardOpen = false
            guard watched == .earned else {
                notice = JournalCopy.photoAdUnavailable
                return
            }
            await refresh(entryId: entryId)
            if (self.allowance?.rewardAvailable ?? 0) <= before {
                notice = JournalCopy.photoAdUnavailable
                return
            }
        }
        await upload(entryId, pending)
    }

    private func upload(_ entryId: String, _ bytes: Data) async {
        do {
            _ = try await journal.uploadPhoto(entryId: entryId, jpeg: bytes)
            pending = nil
            notice = nil
            uploads += 1
            await refresh(entryId: entryId)
        } catch let failure as APIFailure {
            notice = photoFailure(failure.code)
        } catch {
            notice = JournalCopy.photoKept
        }
    }
}

func photoFailure(_ code: String?) -> String {
    switch code {
    case "diary_photo_limit":
        return JournalCopy.photoLimit
    case "diary_photo_reward_required":
        return JournalCopy.photoNeedsAd
    default:
        return JournalCopy.photoKept
    }
}
