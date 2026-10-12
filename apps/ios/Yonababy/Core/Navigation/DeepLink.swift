import Foundation

enum AppLink: Equatable {
    case home
    case inbox
    case subscription
    case profile
    case security
    case daily(String)
    case week(Int)
    case spirit(String)
    case care(String)
    case forum(topic: String, reply: String?)
    case couple
}

enum DeepLinkParser {
    static func parse(_ value: String) -> AppLink? {
        switch value {
        case "nur://home": return .home
        case "nur://notifications": return .inbox
        case "nur://subscription": return .subscription
        case "nur://profile": return .profile
        case "nur://profile/security": return .security
        case "nur://couple": return .couple
        default: break
        }
        if let id = capture(value, #"^nur://daily-content/([^/]+)$"#) { return .daily(id) }
        if let week = capture(value, #"^nur://pregnancy/week/(\d+)$"#), let number = Int(week), (0...41).contains(number) {
            return .week(number)
        }
        if let id = capture(value, #"^nur://spiritual/([^/]+)$"#) { return .spirit(id) }
        if let id = capture(value, #"^nur://care/([^/]+)$"#) { return .care(id) }
        if let match = captures(value, #"^nur://forum/topic/([^/]+)/reply/([^/]+)$"#) {
            return .forum(topic: match[0], reply: match[1])
        }
        if let id = capture(value, #"^nur://forum/topic/([^/]+)$"#) { return .forum(topic: id, reply: nil) }
        return nil
    }

    private static func capture(_ value: String, _ pattern: String) -> String? {
        captures(value, pattern)?.first
    }

    private static func captures(_ value: String, _ pattern: String) -> [String]? {
        guard let regex = try? NSRegularExpression(pattern: pattern) else { return nil }
        let range = NSRange(value.startIndex..<value.endIndex, in: value)
        guard let match = regex.firstMatch(in: value, range: range), match.numberOfRanges > 1 else { return nil }
        return (1..<match.numberOfRanges).compactMap { index in
            Range(match.range(at: index), in: value).map { String(value[$0]) }
        }
    }
}

enum IstanbulDay {
    static func key(for date: Date) -> String {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: "Europe/Istanbul")
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter.string(from: date)
    }

    static func nanosUntilNextDay(from date: Date = Date()) -> UInt64 {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul") ?? .current
        let start = calendar.startOfDay(for: date)
        guard let next = calendar.date(byAdding: .day, value: 1, to: start) else { return 60_000_000_000 }
        return UInt64(max(next.timeIntervalSince(date), 1) * 1_000_000_000)
    }
}

struct DeviceRegistrationDraft: Equatable {
    var deviceId: String
    var token: String
    var platform = "IOS"
}

enum PushRegistration {
    static func draft(deviceId: String, fcmToken: String?) -> DeviceRegistrationDraft? {
        guard let fcmToken, isFcmRegistrationToken(fcmToken), deviceId.count >= 8, deviceId.count <= 128 else { return nil }
        return DeviceRegistrationDraft(deviceId: deviceId, token: fcmToken)
    }
}
