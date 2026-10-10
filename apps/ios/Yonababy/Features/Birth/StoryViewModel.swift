import Foundation
import Observation

@MainActor
@Observable
final class StoryViewModel {
    private let journal: any JournalRepositoryProtocol
    private let titles: UserDefaults

    var items: [JournalEntry] = []
    var title = BirthRules.defaultTitle
    var busy = false
    var notice: String?
    private var userId = ""

    init(journal: any JournalRepositoryProtocol, titles: UserDefaults = .standard) {
        self.journal = journal
        self.titles = titles
    }

    var sections: [StorySection] { BirthRules.sections(items) }

    func load(userId: String) async {
        self.userId = userId
        title = storedTitle(userId)
        guard !busy else { return }
        busy = true
        notice = nil
        defer { busy = false }
        do {
            items = try await pages()
        } catch let failure as APIFailure {
            items = []
            notice = failure.message
        } catch {
            items = []
            notice = JournalCopy.failed
        }
    }

    func saveTitle(_ value: String) {
        let clean = value.trimmingCharacters(in: .whitespacesAndNewlines)
        title = clean.isEmpty ? BirthRules.defaultTitle : String(clean.prefix(80))
        guard !userId.isEmpty else { return }
        titles.set(title, forKey: titleKey(userId))
    }

    private func pages() async throws -> [JournalEntry] {
        var page = 1
        var collected: [JournalEntry] = []
        while page <= 10 {
            let result = try await journal.list(page: page)
            collected.append(contentsOf: result.items)
            if !result.hasMore { break }
            page += 1
        }
        return collected
    }

    private func storedTitle(_ userId: String) -> String {
        let stored = titles.string(forKey: titleKey(userId))?.trimmingCharacters(in: .whitespacesAndNewlines)
        return stored?.nilIfEmpty ?? BirthRules.defaultTitle
    }

    private func titleKey(_ userId: String) -> String {
        "yonababy.story.title.\(userId)"
    }
}
