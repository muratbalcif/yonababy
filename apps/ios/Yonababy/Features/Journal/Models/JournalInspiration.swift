import Foundation

enum JournalInspirationCategory: String, CaseIterable, Identifiable {
    case letter, feelings, photo
    var id: String { rawValue }
}

enum JournalInspiration {
    static func suggestion(_ category: JournalInspirationCategory, index: Int) -> String { "" }
    static func append(to body: String, suggestion: String) -> String? { body }
}
