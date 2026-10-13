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
    private(set) var queued: [Data] = []
    private(set) var sent: [Data] = []
    var notice: String?
    var busy = false
    private var rewardOpen = false
    private(set) var uploads = 0

    var pending: Data? { queued.first }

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
        let slots = allowance?.entryPhotoRemaining ?? 3
        guard queued.count < slots else {
            notice = JournalCopy.photoLimit
            return
        }
        queued.append(data)
        notice = nil
    }

    func clear() {
        queued = []
        sent = []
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
        guard !queued.isEmpty, !busy else { return }
        busy = true
        defer { busy = false }
        while queued.first != nil {
            let uploaded = await submitOne(entryId)
            if !uploaded { return }
        }
    }

    private func submitOne(_ entryId: String) async -> Bool {
        guard let pending = queued.first else { return false }
        if allowance == nil {
            await refresh(entryId: entryId)
        }
        guard let allowance else { return false }
        if allowance.entryPhotoRemaining == 0 {
            notice = JournalCopy.photoLimit
            return false
        }
        if allowance.rewardRequired {
            guard allowance.rewardVerification else {
                notice = JournalCopy.photoAdUnavailable
                return false
            }
            let before = allowance.rewardAvailable
            let challenge: PhotoChallenge
            do {
                challenge = try await journal.photoChallenge()
            } catch {
                notice = JournalCopy.photoAdUnavailable
                return false
            }
            guard !rewardOpen else { return false }
            rewardOpen = true
            let watched = await rewards.watch(customData: challenge.customData)
            rewardOpen = false
            guard watched == .earned else {
                notice = JournalCopy.photoAdUnavailable
                return false
            }
            await refresh(entryId: entryId)
            if (self.allowance?.rewardAvailable ?? 0) <= before {
                notice = JournalCopy.photoAdUnavailable
                return false
            }
        }
        return await upload(entryId, pending)
    }

    private func upload(_ entryId: String, _ bytes: Data) async -> Bool {
        do {
            _ = try await journal.uploadPhoto(entryId: entryId, jpeg: bytes)
            if !queued.isEmpty { queued.removeFirst() }
            sent.append(bytes)
            notice = nil
            uploads += 1
            await refresh(entryId: entryId)
            return true
        } catch let failure as APIFailure {
            notice = photoFailure(failure.code)
            return false
        } catch {
            notice = JournalCopy.photoKept
            return false
        }
    }
}

func photoFailure(_ code: String?) -> String {
    switch code {
    case "storage_not_configured":
        return "Fotoğraf yükleme hizmeti henüz hazır değil. Lütfen daha sonra tekrar deneyin."
    case "journal_not_found":
        return "Fotoğraf yükleme şu anda kullanılamıyor. Lütfen daha sonra tekrar deneyin."
    case "diary_photo_limit":
        return JournalCopy.photoLimit
    case "diary_photo_reward_required":
        return JournalCopy.photoNeedsAd
    default:
        return JournalCopy.photoKept
    }
}
