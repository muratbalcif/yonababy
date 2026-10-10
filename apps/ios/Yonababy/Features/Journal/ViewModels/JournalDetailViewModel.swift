import Foundation
import Observation

@MainActor
@Observable
final class JournalDetailViewModel {
    private let journal: any JournalRepositoryProtocol

    var entry: JournalEntry?
    var images: [Data] = []
    var busy = false
    var notice: String?
    var confirm = false

    init(journal: any JournalRepositoryProtocol) {
        self.journal = journal
    }

    func open(_ entry: JournalEntry) {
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
        guard !JournalMediaAccess.closed, let id = entry?.id else { return }
        let rows: [JournalMediaItem]
        do {
            rows = try await journal.mediaList(entryId: id)
        } catch let failure as APIFailure where failure.status == 404 {
            JournalMediaAccess.closed = true
            return
        } catch {
            return
        }
        var loaded: [Data] = []
        for row in rows {
            if let data = try? await journal.mediaContent(entryId: id, mediaId: row.id), !data.isEmpty {
                loaded.append(data)
            }
        }
        guard entry?.id == id, !loaded.isEmpty else { return }
        images = loaded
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
        images = []
        busy = false
        notice = nil
        confirm = false
    }
}
