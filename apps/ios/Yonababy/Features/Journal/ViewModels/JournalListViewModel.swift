import Foundation
import Observation

@MainActor
@Observable
final class JournalListViewModel {
    private let journal: any JournalRepositoryProtocol

    var items: [JournalEntry] = []
    var busy = false
    var notice: String?
    var page = 1
    var hasMore = false

    init(journal: any JournalRepositoryProtocol) {
        self.journal = journal
    }

    func load() async {
        guard !busy else { return }
        busy = true
        notice = nil
        defer { busy = false }
        do {
            let result = try await journal.list(page: 1)
            items = result.items
            page = result.page
            hasMore = result.hasMore
        } catch let failure as APIFailure {
            items = []
            notice = failure.message
        } catch {
            items = []
            notice = JournalCopy.failed
        }
    }

    func more() async {
        guard hasMore, !busy else { return }
        busy = true
        notice = nil
        defer { busy = false }
        do {
            let result = try await journal.list(page: page + 1)
            items += result.items
            page = result.page
            hasMore = result.hasMore
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            notice = JournalCopy.failed
        }
    }

    func reset() {
        items = []
        busy = false
        notice = nil
        page = 1
        hasMore = false
    }
}
