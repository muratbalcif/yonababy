import Foundation
import Observation

@MainActor
@Observable
final class JournalEditorViewModel {
    private let journal: any JournalRepositoryProtocol

    private var generation = 0

    var editing = false
    var existing: JournalEntry?
    var title = ""
    var body = ""
    var entryDate = ""
    var mood: String?
    var entryType = "note"
    private var originDate = ""
    var busy = false
    var notice: String?

    init(journal: any JournalRepositoryProtocol) {
        self.journal = journal
    }

    func canSave(now: Date = Date()) -> Bool {
        JournalCopy.canSave(
            type: entryType,
            body: body,
            mood: mood,
            date: entryDate,
            today: IstanbulDay.key(for: now)
        )
    }

    var dirty: Bool {
        let start = existing
        return title != (start?.title ?? "")
            || body != (start?.body ?? "")
            || entryDate != (start?.entryDate ?? originDate)
            || mood != start?.mood
            || entryType != (start?.entryType ?? "note")
    }

    func beginCreate(now: Date = Date()) {
        generation += 1
        busy = false
        existing = nil
        title = ""
        body = ""
        originDate = IstanbulDay.key(for: now)
        entryDate = originDate
        mood = nil
        entryType = "note"
        notice = nil
        editing = true
    }

    func beginEdit(_ entry: JournalEntry) {
        generation += 1
        busy = false
        existing = entry
        title = entry.title ?? ""
        body = entry.body
        entryDate = entry.entryDate
        mood = entry.mood
        entryType = entry.entryType
        notice = nil
        editing = true
    }

    func close() {
        generation += 1
        busy = false
        editing = false
        notice = nil
    }

    func save(now: Date = Date()) async -> JournalEntry? {
        let ticket = generation
        guard canSave(now: now), !busy else { return nil }
        busy = true
        notice = nil
        defer { if ticket == generation { busy = false } }
        let payload = JournalWriteBody(
            title: title.nilIfEmpty,
            body: body.trimmingCharacters(in: .whitespacesAndNewlines),
            entryDate: entryDate,
            mood: mood?.nilIfEmpty,
            entryType: entryType
        )
        do {
            let saved: JournalEntry
            if let existing {
                saved = try await journal.update(id: existing.id, body: payload)
            } else {
                saved = try await journal.create(payload)
            }
            guard ticket == generation else { return nil }
            editing = false
            self.existing = nil
            return saved
        } catch let failure as APIFailure {
            guard ticket == generation else { return nil }
            notice = failure.message
            return nil
        } catch {
            guard ticket == generation else { return nil }
            notice = JournalCopy.saveFailed
            return nil
        }
    }

    func reset() {
        generation += 1
        editing = false
        existing = nil
        title = ""
        body = ""
        entryDate = ""
        mood = nil
        entryType = "note"
        busy = false
        notice = nil
    }
}
