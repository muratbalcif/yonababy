import XCTest
@testable import Yonababy

@MainActor
final class PushRelayTests: XCTestCase {
    func testColdStartTapWaitsForTheApplicationAndIsDeliveredOnce() {
        let relay = PushEventRelay()
        let notice = RemoteNotice(id: "n1", title: "Hafta", body: "", link: "nur://pregnancy/week/12")
        relay.deliver(notice, foreground: false)
        var calls: [RemoteNotice] = []
        relay.bind { value, foreground in
            XCTAssertFalse(foreground)
            calls.append(value)
        }
        relay.bind { value, _ in calls.append(value) }
        XCTAssertEqual(calls, [notice])
    }

    func testForegroundPushKeepsItsBannerIntent() {
        let relay = PushEventRelay()
        var banner = false
        relay.bind { _, foreground in banner = foreground }
        relay.deliver(RemoteNotice(id: "n2", title: "Günlük", body: "", link: "nur://home"), foreground: true)
        XCTAssertTrue(banner)
    }
}
