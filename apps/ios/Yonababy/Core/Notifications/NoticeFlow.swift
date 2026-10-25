import Foundation

enum NoticeSurface: Equatable {
    case banner
    case system
}

func noticeSurface(foreground: Bool) -> NoticeSurface {
    foreground ? .banner : .system
}

func showNoticeOffer(choice: String?, notificationsEnabled: Bool) -> Bool {
    !notificationsEnabled && choice != "skip" && choice != "allow" && choice != "asked"
}

func nextNoticeStep(canPrompt: Bool, enabled: Bool, asked: Bool) -> String {
    if enabled { return "ready" }
    if !canPrompt || asked { return "settings" }
    return "ask"
}

func isFcmRegistrationToken(_ value: String) -> Bool {
    let token = value.trimmingCharacters(in: .whitespacesAndNewlines)
    guard token.contains(":"), (80...4096).contains(token.count) else { return false }
    let allowed = CharacterSet(charactersIn: "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_:-")
    return token.unicodeScalars.allSatisfy { allowed.contains($0) }
}

func shouldRegisterDevice(savedToken: String?, ownerId: String?, serverDeviceId: String?, token: String, userId: String) -> Bool {
    if serverDeviceId?.isEmpty != false || userId.isEmpty {
        return true
    }
    return savedToken != token || ownerId != userId
}

struct LinkInbox {
    private(set) var pending: AppLink?
    private var seen: Set<String> = []

    mutating func receive(id: String, rawLink: String, navigationReady: Bool) -> AppLink? {
        guard seen.insert(id).inserted else { return nil }
        guard rawLink.hasPrefix("nur://"), let link = DeepLinkParser.parse(rawLink) else {
            return nil
        }
        guard navigationReady else {
            pending = link
            return nil
        }
        pending = nil
        return link
    }

    mutating func flush(navigationReady: Bool) -> AppLink? {
        guard navigationReady, let pending else { return nil }
        self.pending = nil
        return pending
    }

    mutating func dropPending() {
        pending = nil
    }
}

struct RemoteNotice: Equatable {
    var id: String
    var title: String
    var body: String
    var link: String
}

func remoteNotice(payload: [String: String]) -> RemoteNotice? {
    guard let link = payload["deepLink"], link.hasPrefix("nur://") else { return nil }
    let id = payload["notificationId"]?.trimmingCharacters(in: .whitespacesAndNewlines)
    let noticeId = (id?.isEmpty == false ? id! : link)
    return RemoteNotice(
        id: noticeId,
        title: payload["title"]?.nilIfEmpty ?? L10n.noticeflowBildirim,
        body: payload["body"] ?? "",
        link: link
    )
}
