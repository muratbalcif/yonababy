import Foundation
import Observation

@MainActor
@Observable
final class ProfileViewModel {
    private let profile: any ProfileRepositoryProtocol

    var account: ProfileAccount?
    var pregnancy: PregnancyProfile?
    var preferences: ProfilePreferences?
    var name = ""
    var pregnancyMissing = false
    var busy = false
    var saving = false
    var notice: String?
    var confirmDeletion = false

    init(profile: any ProfileRepositoryProtocol) {
        self.profile = profile
    }

    var isGuest: Bool { account?.isGuest == true }
    var showsSignOut: Bool { account != nil && isGuest == false }

    func load() async -> ProfileLoad {
        guard !busy else { return .failed }
        busy = true
        notice = nil
        defer { busy = false }
        do {
            let loaded = try await profile.account()
            account = loaded
            name = loaded.displayName ?? ""
        } catch let failure as APIFailure where failure.status == 401 || failure.status == 403 {
            account = nil
            return .unauthorized
        } catch {
            account = nil
            preferences = nil
            pregnancy = nil
            notice = ProfileCopy.message(error)
            return .failed
        }
        do {
            pregnancy = try await profile.pregnancy()
            pregnancyMissing = pregnancy == nil
        } catch {
            pregnancy = nil
            pregnancyMissing = false
            notice = ProfileCopy.message(error)
        }
        do {
            preferences = try await profile.preferences()
        } catch {
            preferences = nil
            if notice == nil { notice = ProfileCopy.message(error) }
        }
        return .ready
    }

    func saveName() async -> Bool {
        guard !saving, account != nil else { return false }
        if let error = ProfileCopy.nameError(name) {
            notice = error
            return false
        }
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        saving = true
        notice = nil
        defer { saving = false }
        do {
            let saved = try await profile.saveName(DisplayNameBody(displayName: trimmed.isEmpty ? nil : trimmed))
            let deletion = account?.deletionRequest
            account = saved
            if account?.deletionRequest == nil {
                account?.deletionRequest = deletion
            }
            name = saved.displayName ?? ""
            return true
        } catch {
            notice = ProfileCopy.message(error)
            return false
        }
    }

    func savePreferences(_ next: ProfilePreferences) async -> Bool {
        guard !saving, preferences != nil else { return false }
        saving = true
        notice = nil
        defer { saving = false }
        do {
            preferences = try await profile.savePreferences(PreferenceWrite(
                growth: next.growth,
                spirit: next.spirit,
                care: next.care,
                journal: next.journal
            ))
            return true
        } catch {
            notice = ProfileCopy.message(error)
            return false
        }
    }

    func requestDeletion() async {
        guard !saving, account?.isGuest == false else { return }
        saving = true
        notice = nil
        defer { saving = false }
        do {
            let request = try await profile.requestDeletion()
            account?.deletionRequest = request
            notice = ProfileCopy.deletionSent
            confirmDeletion = false
        } catch {
            notice = ProfileCopy.message(error)
        }
    }

    func cancelDeletion() async {
        guard !saving, account?.deletionRequest?.status == "pending" else { return }
        saving = true
        notice = nil
        defer { saving = false }
        do {
            let request = try await profile.cancelDeletion()
            account?.deletionRequest = request.status == "cancelled" ? nil : request
        } catch {
            notice = ProfileCopy.message(error)
        }
    }

    func reset() {
        account = nil
        pregnancy = nil
        preferences = nil
        name = ""
        pregnancyMissing = false
        busy = false
        saving = false
        notice = nil
        confirmDeletion = false
    }
}
