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
    var confirmPhotoReward = false
    var pickerPresented = false
    private var rewardOffered = false
    private var pickerCredits = 0
    private var generation = 0
    private var rewardCountBeforeAd = 0
    private(set) var uploads = 0

    var pending: Data? { queued.first }
    var selectionGeneration: Int { generation }

    func beginPreparingSelection() -> Int {
        busy = true
        return generation
    }

    func finishPreparingSelection(_ ticket: Int) {
        guard ticket == generation else { return }
        busy = false
    }


    init(journal: any JournalRepositoryProtocol, rewards: any JournalRewardPlaying) {
        self.journal = journal
        self.rewards = rewards
    }

    private var photoCount: Int {
        max(allowance?.entryPhotoCount ?? 0, sent.count) + queued.count
    }

    var pickerNeedsReward: Bool {
        queued.count >= (allowance?.freePhotoRemaining ?? 0) && pickerCredits == 0
    }

    var summary: String {
        if photoCount >= 3 { return JournalCopy.photoLimit }
        if pickerCredits > 0 { return "Reklam tamamlandı. Bir fotoğraf seçebilirsin." }
        return (allowance?.freePhotoRemaining ?? 0) > queued.count
            ? "İlk 3 fotoğrafın ücretsizdir."
            : "Sonraki her fotoğraf için ödüllü reklam gerekir."
    }

    func requestPicker(entryId: String?) async {
        guard !busy, !pickerPresented, !rewardOffered else { return }
        let ticket = generation
        busy = true
        defer { if ticket == generation { busy = false } }
        allowance = nil
        await refresh(entryId: entryId ?? "")
        guard ticket == generation, allowance != nil else { return }
        guard photoCount < 3 else { notice = JournalCopy.photoLimit; return }
        notice = nil
        if pickerNeedsReward { rewardOffered = true; confirmPhotoReward = true }
        else { pickerPresented = true }
    }

    func cancelPhotoReward() {
        rewardOffered = false
        confirmPhotoReward = false
    }

    func approvePhotoReward() async {
        guard rewardOffered, !busy else { return }
        rewardOffered = false
        confirmPhotoReward = false
        busy = true
        let ticket = generation
        defer { if ticket == generation { busy = false } }
        let challenge: PhotoChallenge
        do {
            challenge = try await journal.photoChallenge()
        } catch {
            notice = "Reklam doğrulaması şu anda kullanılamıyor."
            return
        }
        rewardCountBeforeAd = allowance?.rewardAvailable ?? 0
        let result = await rewards.watch(customData: challenge.customData)
        guard ticket == generation else { return }
        guard result == .earned else {
            notice = JournalCopy.photoAdUnavailable
            return
        }
        var verified = false
        for _ in 0..<12 {
            try? await Task.sleep(for: .seconds(1))
            await refresh(entryId: "")
            if (allowance?.rewardAvailable ?? 0) > rewardCountBeforeAd {
                verified = true
                break
            }
        }
        guard verified else {
            notice = "Reklam doğrulaması gecikti. Daha sonra tekrar dene."
            return
        }
        pickerCredits += 1
        notice = nil
        pickerPresented = true
    }

    func stage(_ data: Data, selection ticket: Int? = nil) {
        if let ticket, ticket != generation { return }
        let slots = allowance?.entryPhotoRemaining ?? 3
        guard queued.count < slots else {
            notice = JournalCopy.photoLimit
            return
        }
        queued.append(data)
        if pickerCredits > 0 { pickerCredits -= 1 }
        notice = nil
    }

    func clear() {
        generation += 1
        queued = []
        sent = []
        allowance = nil
        pickerCredits = 0
        rewardOffered = false
        confirmPhotoReward = false
        pickerPresented = false
        busy = false
        notice = nil
    }

    func refresh(entryId: String) async {
        let ticket = generation
        do {
            let latest = try await journal.photoAllowance(entryId: entryId)
            guard ticket == generation else { return }
            allowance = latest
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            notice = failure.message
        } catch {
            guard ticket == generation else { return }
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
        // Ads gate picker selection after explicit consent; saving never starts another ad.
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
