import Foundation
import Observation

@MainActor
@Observable
final class JournalDetailViewModel {
    private let journal: any JournalRepositoryProtocol

    var entry: JournalEntry?
    var busy = false
    var notice: String?
    var confirm = false

    init(journal: any JournalRepositoryProtocol) {
        self.journal = journal
    }

    func open(_ entry: JournalEntry) {
        self.entry = entry
        notice = nil
        confirm = false
    }

    func askDelete() {
        guard entry != nil else { return }
        confirm = true
    }

    func remove() async -> Bool {
        guard let entry else { return false }
        busy = true
        notice = nil
        confirm = false
        defer { busy = false }
        do {
            try await journal.remove(id: entry.id)
            self.entry = nil
            return true
        } catch let failure as APIFailure {
            notice = failure.message
            return false
        } catch {
            notice = JournalCopy.failed
            return false
        }
    }

    func reset() {
        entry = nil
        busy = false
        notice = nil
        confirm = false
    }
}
