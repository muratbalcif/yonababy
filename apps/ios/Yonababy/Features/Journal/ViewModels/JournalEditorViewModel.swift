import Foundation
import Observation

@MainActor
@Observable
final class JournalEditorViewModel {
    private let journal: any JournalRepositoryProtocol

    private var generation = 0

    var editing = false
    var existing: JournalEntry?
    var title = "" { didSet { recordText() } }
    var body = "" { didSet { recordText() } }
    private var textHistory: [TextSnapshot] = [.init(title: "", body: "")]
    private var textPosition = 0
    private var restoringText = false

    private struct TextSnapshot: Equatable {
        var title: String
        var body: String
    }

    var bodyCount: Int { body.utf16.count }
    var canUndoText: Bool { textPosition > 0 }
    var canRedoText: Bool { textPosition + 1 < textHistory.count }

    private func recordText() {
        guard !restoringText else { return }
        let snapshot = TextSnapshot(title: title, body: body)
        guard textHistory[textPosition] != snapshot else { return }
        textHistory = Array(textHistory.prefix(textPosition + 1))
        textHistory.append(snapshot)
        if textHistory.count > 100 { textHistory.removeFirst() }
        textPosition = textHistory.count - 1
    }

    private func resetTextHistory() {
        textHistory = [.init(title: title, body: body)]
        textPosition = 0
    }

    func undoText() {
        guard canUndoText, !busy else { return }
        restoreText(at: textPosition - 1)
    }

    func redoText() {
        guard canRedoText, !busy else { return }
        restoreText(at: textPosition + 1)
    }

    private func restoreText(at position: Int) {
        restoringText = true
        textPosition = position
        title = textHistory[position].title
        body = textHistory[position].body
        restoringText = false
    }

    private static let dateFormatter: DateFormatter = {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.timeZone = TimeZone(identifier: "Europe/Istanbul")
        formatter.dateFormat = "yyyy-MM-dd"
        formatter.isLenient = false
        return formatter
    }()

    var selectedDate: Date {
        get { Self.dateFormatter.date(from: entryDate) ?? Date() }
        set { entryDate = Self.dateFormatter.string(from: newValue) }
    }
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
        guard bodyCount <= 4000,
              title.trimmingCharacters(in: .whitespacesAndNewlines).utf16.count <= 120,
              entryDate >= "1900-01-01",
              let parsedDate = Self.dateFormatter.date(from: entryDate),
              Self.dateFormatter.string(from: parsedDate) == entryDate else { return false }
        return JournalCopy.canSave(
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
        resetTextHistory()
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
        resetTextHistory()
        editing = true
    }

    func close() {
        generation += 1
        busy = false
        editing = false
        resetTextHistory()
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
        originDate = ""
        resetTextHistory()
        busy = false
        notice = nil
    }
}
