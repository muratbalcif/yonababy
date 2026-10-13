import Foundation

protocol CrashReporting: AnyObject {
    func log(message: String)
    func recordException(name: String)
    func setCustomKey(key: String, value: String)
    func setUserId(id: String)
    func clearUserId()
}

final class NoopCrashReporter: CrashReporting {
    func log(message: String) {}
    func recordException(name: String) {}
    func setCustomKey(key: String, value: String) {}
    func setUserId(id: String) {}
    func clearUserId() {}
}

enum CrashContext {
    static let keys: Set<String> = [
        "app_version", "build_number", "platform", "environment", "current_screen", "network_status",
    ]

    static func recordsHttp(_ status: Int) -> Bool {
        (500...599).contains(status)
    }

    static func acceptableUserId(_ id: String) -> Bool {
        let allowed = CharacterSet.alphanumerics.union(CharacterSet(charactersIn: "-_"))
        return (1...64).contains(id.count) && id.unicodeScalars.allSatisfy { allowed.contains($0) }
    }

    static func logLine(_ message: String) -> String? {
        let line = message.split(whereSeparator: \.isWhitespace).joined(separator: " ")
        let clipped = String(line.prefix(120))
        if clipped.isEmpty { return nil }
        let lower = clipped.lowercased()
        if clipped.contains("@") || lower.contains("bearer") || lower.contains("password") || lower.contains("token") || lower.contains("authorization") {
            return nil
        }
        return clipped
    }

    static func screen(_ name: String) -> String {
        let clean = name.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let allowed = CharacterSet.alphanumerics.union(CharacterSet(charactersIn: "_"))
        guard (1...40).contains(clean.count), clean.unicodeScalars.allSatisfy({ allowed.contains($0) }) else { return "unknown" }
        return clean
    }

    static func route(entered: Bool, step: OnboardingStep, tab: ShellTab, overlay: String?) -> String {
        if let overlay, !overlay.isEmpty { return screen(overlay) }
        if !entered {
            switch step {
            case .welcome: return "welcome"
            case .intro: return "intro"
            case .login: return "login"
            case .register: return "register"
            case .reset: return "reset"
            case .date: return "pregnancy_setup"
            }
        }
        switch tab {
        case .home: return "home"
        case .baby: return "baby"
        case .spirit: return "spirit"
        case .community: return "community"
        case .profile: return "profile"
        }
    }

    static func overlay(
        account: Bool, date: Bool, couple: Bool, inbox: Bool, journal: Bool, dhikr: Bool,
        names: Bool, bag: Bool, prenatal: Bool, guide: Bool, birth: Bool, story: Bool, forum: Bool
    ) -> String? {
        if account { return "account" }
        if date { return "pregnancy_dates" }
        if couple { return "couple" }
        if inbox { return "inbox" }
        if journal { return "journal" }
        if dhikr { return "dhikr" }
        if names { return "baby_name" }
        if bag { return "hospital_bag" }
        if prenatal { return "prenatal_tests" }
        if guide { return "pregnancy_guide" }
        if birth { return "birth" }
        if story { return "story" }
        if forum { return "forum" }
        return nil
    }

    static func watchExpected(_ code: Int) -> Bool {
        [7004, 7005, 7006, 7007, 7016].contains(code)
    }
}

enum CrashSignals {
    static var reporter: CrashReporting = NoopCrashReporter()

    static func http(status: Int, path: String) {
        guard CrashContext.recordsHttp(status) else { return }
        let route = String(path.split(separator: "?").first?.prefix(80) ?? "")
        reporter.log(message: "HTTP \(status) \(route)")
        reporter.recordException(name: "http_\(status)")
    }

    static func parse() {
        reporter.recordException(name: "json_parse")
    }

    static func unexpected(_ code: String) {
        let name = code.lowercased()
        guard (1...40).contains(name.count), name.allSatisfy({ $0.isLetter || $0.isNumber || $0 == "_" }) else { return }
        reporter.recordException(name: name)
    }

    static func startup(_ code: String) { unexpected("startup_\(code)") }
    static func sync(_ code: String) { unexpected("sync_\(code)") }

    static func bindUser(_ id: String) {
        if CrashContext.acceptableUserId(id) { reporter.setUserId(id: id) }
        else { reporter.clearUserId() }
    }

    static func screen(_ name: String) {
        reporter.setCustomKey(key: "current_screen", value: CrashContext.screen(name))
    }
}
