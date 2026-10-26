import Foundation
import Observation

@MainActor
@Observable
final class JournalDetailViewModel {
    private let journal: any JournalRepositoryProtocol

    private var generation = 0

    var entry: JournalEntry?
    var images: [Data] = []
    var busy = false
    var notice: String?
    var confirm = false

    init(journal: any JournalRepositoryProtocol) {
        self.journal = journal
    }

    func open(_ entry: JournalEntry) {
        generation += 1
        busy = false
        self.entry = entry
        images = []
        notice = nil
        confirm = false
    }

    func present(_ entry: JournalEntry, preview: Data?) {
        present(entry, previews: [preview].compactMap { $0 })
    }

    func present(_ entry: JournalEntry, previews: [Data]) {
        open(entry)
        let kept = previews.filter { !$0.isEmpty }
        if !kept.isEmpty {
            images = kept
        }
    }

    func loadImages() async {
        let ticket = generation
        guard !JournalMediaAccess.closed, let id = entry?.id else { return }
        let rows: [JournalMediaItem]
        do {
            rows = try await journal.mediaList(entryId: id)
            guard ticket == generation else { return }
        } catch let failure as APIFailure where failure.status == 404 {
            guard ticket == generation else { return }
            JournalMediaAccess.closed = true
            return
        } catch {
            return
        }
        var loaded: [Data] = []
        for row in rows {
            guard ticket == generation else { return }
            if let data = try? await journal.mediaContent(entryId: id, mediaId: row.id), !data.isEmpty {
                loaded.append(data)
            }
        }
        guard ticket == generation, entry?.id == id, !loaded.isEmpty else { return }
        images = loaded
    }

    func askDelete() {
        guard entry != nil else { return }
        confirm = true
    }

    func remove() async -> Bool {
        let ticket = generation
        guard let entry else { return false }
        busy = true
        notice = nil
        confirm = false
        defer { if ticket == generation { busy = false } }
        do {
            try await journal.remove(id: entry.id)
            guard ticket == generation else { return false }
            self.entry = nil
            return true
        } catch let failure as APIFailure {
            guard ticket == generation else { return false }
            notice = failure.message
            return false
        } catch {
            guard ticket == generation else { return false }
            notice = JournalCopy.failed
            return false
        }
    }

    func reset() {
        generation += 1
        entry = nil
        images = []
        busy = false
        notice = nil
        confirm = false
    }
}
