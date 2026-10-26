import Foundation
import Observation

@MainActor
@Observable
final class JournalListViewModel {
    private let journal: any JournalRepositoryProtocol

    private var generation = 0

    var items: [JournalEntry] = []
    var busy = false
    var notice: String?
    var page = 1
    var hasMore = false
    var thumbs: [String: Data] = [:]
    var weekFilter: Int?
    var memoryWeek: Int?
    var memoryItems: [JournalEntry] = []
    var memoryBusy = false
    var memoryFailed = false
    var memoryHasMore = false

    init(journal: any JournalRepositoryProtocol) {
        self.journal = journal
    }

    func load() async {
        let ticket = generation
        guard !busy else { return }
        busy = true
        notice = nil
        defer { if ticket == generation { busy = false } }
        do {
            let result = try await journal.list(page: 1, limit: 20, week: weekFilter)
            guard ticket == generation else { return }
            items = result.items
            page = result.page
            hasMore = result.hasMore
            await fillCovers(result.items)
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            items = []
            notice = failure.message
        } catch {
            guard ticket == generation else { return }
            items = []
            notice = JournalCopy.failed
        }
    }

    func more() async {
        let ticket = generation
        guard hasMore, !busy else { return }
        busy = true
        notice = nil
        defer { if ticket == generation { busy = false } }
        do {
            let result = try await journal.list(page: page + 1, limit: 20, week: weekFilter)
            guard ticket == generation else { return }
            items += result.items
            page = result.page
            hasMore = result.hasMore
            await fillCovers(result.items)
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            notice = failure.message
        } catch {
            guard ticket == generation else { return }
            notice = JournalCopy.failed
        }
    }

    func remember(_ id: String, _ data: Data) {
        thumbs[id] = data
    }

    func loadMemory(week: Int) async {
        let ticket = generation
        guard (0...41).contains(week) else { return }
        memoryWeek = week
        memoryItems = []
        memoryFailed = false
        memoryHasMore = false
        memoryBusy = true
        defer { if ticket == generation { memoryBusy = false } }
        do {
            let result = try await journal.list(page: 1, limit: 20, week: week)
            guard ticket == generation else { return }
            guard memoryWeek == week else { return }
            memoryItems = result.items
            memoryHasMore = result.hasMore
            if let first = result.items.first {
                await fillCovers([first])
            }
        } catch {
            guard ticket == generation else { return }
            guard memoryWeek == week else { return }
            memoryItems = []
            memoryFailed = true
        }
    }

    func reset() {
        generation += 1
        items = []
        thumbs = [:]
        busy = false
        notice = nil
        page = 1
        hasMore = false
        weekFilter = nil
        memoryWeek = nil
        memoryItems = []
        memoryBusy = false
        memoryFailed = false
        memoryHasMore = false
    }

    private func fillCovers(_ entries: [JournalEntry]) async {
        let ticket = generation
        if JournalMediaAccess.closed { return }
        for entry in entries where thumbs[entry.id] == nil {
            guard ticket == generation else { return }
            do {
                if let data = try await journal.cover(entryId: entry.id), !data.isEmpty {
                    guard ticket == generation else { return }
                    thumbs[entry.id] = data
                }
            } catch let failure as APIFailure where failure.status == 404 {
            guard ticket == generation else { return }
                JournalMediaAccess.closed = true
                return
            } catch {
            guard ticket == generation else { return }
                return
            }
        }
    }
}

enum JournalMediaAccess {
    static var closed = false
}
