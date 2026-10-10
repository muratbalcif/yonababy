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
    var thumbs: [String: Data] = [:]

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
            await fillCovers(result.items)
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
            await fillCovers(result.items)
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            notice = JournalCopy.failed
        }
    }

    func remember(_ id: String, _ data: Data) {
        thumbs[id] = data
    }

    func reset() {
        items = []
        thumbs = [:]
        busy = false
        notice = nil
        page = 1
        hasMore = false
    }

    private func fillCovers(_ entries: [JournalEntry]) async {
        if JournalMediaAccess.closed { return }
        for entry in entries where thumbs[entry.id] == nil {
            do {
                if let data = try await journal.cover(entryId: entry.id), !data.isEmpty {
                    thumbs[entry.id] = data
                }
            } catch let failure as APIFailure where failure.status == 404 {
                JournalMediaAccess.closed = true
                return
            } catch {
                return
            }
        }
    }
}

enum JournalMediaAccess {
    static var closed = false
}
