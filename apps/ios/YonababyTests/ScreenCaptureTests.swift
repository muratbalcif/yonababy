import SwiftUI
import UIKit
import GoogleMobileAds
import XCTest
@testable import Yonababy

@MainActor
final class ScreenCaptureTests: XCTestCase {
    func testBannerKeepsTheProposedWidthAfterItsIntrinsicSizeChanges() async throws {
        let controller = UIHostingController(rootView:
            GoogleBannerRepresentable(unitID: "", availableWidth: 288, height: .constant(50))
                .frame(maxWidth: .infinity)
                .frame(height: 50)
        )
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.first as? UIWindowScene)
        let previousWindow = scene.windows.first { $0.isKeyWindow }
        let window = UIWindow(windowScene: scene)
        window.frame = CGRect(x: 0, y: 0, width: 288, height: 300)
        window.rootViewController = controller
        window.makeKeyAndVisible()
        defer { window.isHidden = true; previousWindow?.makeKeyAndVisible() }
        controller.view.layoutIfNeeded()
        try await Task.sleep(for: .milliseconds(150))
        let banner = try XCTUnwrap(descendants(controller.view).compactMap { $0 as? BannerView }.first)
        banner.adSize = AdSizeLeaderboard
        banner.invalidateIntrinsicContentSize()
        controller.view.setNeedsLayout()
        controller.view.layoutIfNeeded()
        try await Task.sleep(for: .milliseconds(150))
        XCTAssertLessThanOrEqual(banner.bounds.width, 288)
    }

    func testAdvertisingScreensStayWithinNarrowAndRegularViewports() async throws {
        let shell = AppModel(tokens: MemoryTokenStore(), transport: LayoutOfflineTransport())
        shell.board = HomeBoard(week: 7, development: "", dailyTitle: "", dailySummary: "", intentionTitle: "")
        shell.ads.bannerVisible = true
        shell.ads.nativeVisible = true
        let inbox = InboxViewModel(api: APIClient(baseURL: APIConfiguration.fallback, transport: LayoutInboxTransport(), accessToken: { nil }))
        let screens: [(String, AnyView)] = [
            ("inbox", AnyView(InboxView(inbox: inbox, onClose: {}, bannerVisible: true, bannerUnitID: AdTestUnits.banner, onOpen: { _ in }))),
            ("home", AnyView(HomeView(home: shell.homeScreen, baby: shell.babyScreen, shell: shell))),
            ("baby", AnyView(BabyView(home: shell.homeScreen, baby: shell.babyScreen, shell: shell))),
            ("spiritual", AnyView(SpiritualJourneyView(spirit: shell.spiritScreen, shell: shell))),
            ("profile", AnyView(ProfileView(profile: shell.profileScreen, activity: shell.profileActivity, shell: shell))),
            ("settings", AnyView(SettingsView(profile: shell.profileScreen, shell: shell))),
            ("preferences", AnyView(SettingsPreferenceView(profile: shell.profileScreen, shell: shell))),
            ("notifications", AnyView(SettingsNoticeView(profile: shell.profileScreen, shell: shell))),
            ("support", AnyView(SettingsSupportView(shell: shell))),
            ("dhikr", AnyView(DhikrView(dhikr: shell.dhikrScreen, userId: "layout", onClose: {}, bannerVisible: true, bannerUnitID: AdTestUnits.banner))),
            ("community", AnyView(CommunityView(list: shell.communityList, detail: shell.topicDetail, composer: shell.topicComposer, ads: shell.ads, guest: true, forumTopic: nil, forumReply: nil, onOpenedForum: {}))),
        ]
        for (name, screen) in screens {
            for width: CGFloat in [320, 390, 430] {
                try await checkViewport(screen, name: name, width: width)
            }
        }
    }

    func testNativeTextStaysWithinItsProposedWidth() async throws {
        let view = AnyView(GeometryReader { geometry in
            GoogleNativeRepresentable(unitID: "", placement: "layout", availableWidth: geometry.size.width, height: .constant(120))
        }.frame(height: 120).padding(.horizontal, 16))
        for width: CGFloat in [320, 390, 430] {
            try await checkViewport(view, name: "native-text", width: width)
        }
    }

    private func checkViewport(_ screen: AnyView, name: String, width: CGFloat) async throws {
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.first as? UIWindowScene)
        let previous = scene.windows.first { $0.isKeyWindow }
        let window = UIWindow(windowScene: scene)
        window.frame = CGRect(x: 0, y: 0, width: width, height: 844)
        let controller = UIHostingController(rootView: screen)
        window.rootViewController = controller
        window.makeKeyAndVisible()
        defer { window.isHidden = true; window.rootViewController = nil; previous?.makeKeyAndVisible() }
        controller.view.layoutIfNeeded()
        try await Task.sleep(for: .milliseconds(150))
        for banner in descendants(controller.view).compactMap({ $0 as? BannerView }) {
            banner.adSize = AdSizeLeaderboard
            banner.invalidateIntrinsicContentSize()
        }
        for native in descendants(controller.view).compactMap({ $0 as? NativeAdChrome }) {
            for label in descendants(native).compactMap({ $0 as? UILabel }) {
                label.text = String(repeating: "Uzun reklam metni ", count: 30)
            }
            native.invalidateIntrinsicContentSize()
        }
        controller.view.setNeedsLayout()
        controller.view.layoutIfNeeded()
        try await Task.sleep(for: .milliseconds(150))
        for view in descendants(controller.view) {
            if let scroll = view as? UIScrollView, scroll.contentSize.height > scroll.bounds.height + 1 {
                XCTAssertLessThanOrEqual(scroll.contentSize.width, scroll.bounds.width + 1, "\(name) \(width): vertical content width")
            }
            if view is BannerView || view is NativeAdChrome {
                let frame = view.convert(view.bounds, to: controller.view)
                XCTAssertGreaterThanOrEqual(frame.minX, -1, "\(name) \(width): ad left")
                XCTAssertLessThanOrEqual(frame.maxX, width + 1, "\(name) \(width): ad right")
            }
        }
        if name == "inbox" {
            let attachment = XCTAttachment(image: UIGraphicsImageRenderer(bounds: window.bounds).image { _ in
                window.drawHierarchy(in: window.bounds, afterScreenUpdates: true)
            })
            attachment.name = "inbox-\(Int(width))"
            attachment.lifetime = .keepAlways
            add(attachment)
        }
    }

    func testBabyScreenKeepsContentInsideTheViewportAfterCenteringTheWeek() async throws {
        let shell = AppModel(tokens: MemoryTokenStore(), transport: LayoutOfflineTransport())
        shell.board = HomeBoard(week: 7, day: 0, development: "", dailyTitle: "", dailySummary: "", intentionTitle: "",
                                weekPage: WeekPayload(week: 7, currentWeek: 7, timing: "current", content: WeekNote(babyDevelopment: "Bu haftanın gelişim notu."), size: nil))
        let controller = UIHostingController(rootView: BabyView(home: shell.homeScreen, baby: shell.babyScreen, shell: shell))
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.first as? UIWindowScene)
        let previousWindow = scene.windows.first { $0.isKeyWindow }
        let window = UIWindow(windowScene: scene)
        window.frame = CGRect(x: 0, y: 0, width: 390, height: 844)
        window.rootViewController = controller
        window.makeKeyAndVisible()
        defer { window.isHidden = true; previousWindow?.makeKeyAndVisible() }
        controller.view.layoutIfNeeded()
        try await Task.sleep(for: .milliseconds(400))
        let scrolls = descendants(controller.view).compactMap { $0 as? UIScrollView }
        let vertical = try XCTUnwrap(scrolls.first { $0.contentSize.height > $0.bounds.height + 1 })
        for (width, week) in [(390, 7), (320, 8), (430, 37), (390, 41)] {
            window.frame.size.width = CGFloat(width)
            shell.babyScreen.focusWeek = week
            controller.view.setNeedsLayout()
            controller.view.layoutIfNeeded()
            try await Task.sleep(for: .milliseconds(400))
            XCTAssertLessThanOrEqual(vertical.contentSize.width, vertical.bounds.width + 1)
            XCTAssertEqual(vertical.contentOffset.x, 0, accuracy: 1)
        }
        let attachment = XCTAttachment(image: UIGraphicsImageRenderer(bounds: window.bounds).image { _ in
            window.drawHierarchy(in: window.bounds, afterScreenUpdates: true)
        })
        attachment.name = "baby-viewport"
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    func testHomeKeepsItsCardsInsideNarrowAndLargeTextViewports() async throws {
        let shell = AppModel(tokens: MemoryTokenStore(), transport: LayoutOfflineTransport())
        shell.board = HomeBoard(week: 14, day: 1, trimester: 2, dueDate: "2027-06-10", daysRemaining: 181, development: "Örnek haftalık özet metni burada en fazla iki satır görünür ve sonrası kısalır.",
                                dailyTitle: "Örnek günlük öneri başlığı", dailySummary: "", intentionTitle: "")
        shell.guideScreen.suggested = ["tahlil", "beslenme"].map {
            GuideCard(slug: $0, titleTr: "Gebelikte örnek \($0) yazısı neden önemlidir?", summaryTr: "", categorySlug: $0, categoryTitleTr: "", readingMinutes: 3, saved: false)
        }
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.first as? UIWindowScene)
        let previous = scene.windows.first { $0.isKeyWindow }
        for (width, size) in [(402, UIContentSizeCategory.large), (320, .accessibilityMedium)] {
            let controller = UIHostingController(rootView: HomeView(home: shell.homeScreen, baby: shell.babyScreen, shell: shell))
            let window = UIWindow(windowScene: scene)
            window.frame = CGRect(x: 0, y: 0, width: width, height: 1500)
            window.traitOverrides.preferredContentSizeCategory = size
            window.rootViewController = controller
            window.makeKeyAndVisible()
            defer { window.isHidden = true; previous?.makeKeyAndVisible() }
            controller.view.layoutIfNeeded()
            try await Task.sleep(for: .milliseconds(700))
            for scroll in descendants(controller.view).compactMap({ $0 as? UIScrollView }) where scroll.contentSize.height > scroll.bounds.height + 1 {
                XCTAssertLessThanOrEqual(scroll.contentSize.width, scroll.bounds.width + 1)
            }
            let attachment = XCTAttachment(image: UIGraphicsImageRenderer(bounds: window.bounds).image { _ in
                window.drawHierarchy(in: window.bounds, afterScreenUpdates: true)
            })
            attachment.name = "home-\(width)"
            attachment.lifetime = .keepAlways
            add(attachment)
        }
    }

    func testBabyScreenShowsTheBrowsedWeekInsideNarrowAndRegularViewports() async throws {
        let shell = AppModel(tokens: MemoryTokenStore(), transport: LayoutOfflineTransport())
        let note = WeekNote(
            summary: "Örnek özet cümlesi.",
            babyDevelopment: "Örnek beyin cümlesi burada. Örnek kalp cümlesi biraz daha uzun durur ve birkaç satıra yayılarak kısaltmanın nasıl göründüğünü gösterir, ardından devam eder ve biter. Örnek kemik cümlesi. Örnek hareket cümlesi. Örnek duyu cümlesi.",
            motherChanges: "Örnek dinlenme cümlesi.", notes: "Örnek ek açıklama."
        )
        let size = WeekSize(comparisonName: "Örnek", length: WeekLength(value: 8.7, unit: "cm", measurementType: "crown_rump"), weight: WeekWeight(value: 43, unit: "g"))
        shell.board = HomeBoard(week: 14, day: 1, development: "", dailyTitle: "", dailySummary: "", intentionTitle: "",
                                weekPage: WeekPayload(week: 14, currentWeek: 14, timing: "current", content: note, size: size))
        shell.guideScreen.suggested = [GuideCard(slug: "beslenme", titleTr: "Örnek yazı başlığı", summaryTr: "", categorySlug: "beslenme", categoryTitleTr: "Kategori", readingMinutes: 4, saved: false, minPregnancyDay: 98, maxPregnancyDay: 104)]
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.first as? UIWindowScene)
        let previous = scene.windows.first { $0.isKeyWindow }
        for width in [402, 320] {
            let controller = UIHostingController(rootView: BabyView(home: shell.homeScreen, baby: shell.babyScreen, shell: shell))
            let window = UIWindow(windowScene: scene)
            window.frame = CGRect(x: 0, y: 0, width: width, height: 2000)
            window.rootViewController = controller
            window.makeKeyAndVisible()
            defer { window.isHidden = true; previous?.makeKeyAndVisible() }
            try await Task.sleep(for: .milliseconds(900))
            for scroll in descendants(controller.view).compactMap({ $0 as? UIScrollView }) where scroll.contentSize.height > scroll.bounds.height + 1 {
                XCTAssertLessThanOrEqual(scroll.contentSize.width, scroll.bounds.width + 1)
            }
            let attachment = XCTAttachment(image: UIGraphicsImageRenderer(bounds: window.bounds).image { _ in
                window.drawHierarchy(in: window.bounds, afterScreenUpdates: true)
            })
            attachment.name = "baby-\(width)"
            attachment.lifetime = .keepAlways
            add(attachment)
        }
    }

    func testSpiritScreenKeepsItsCardsInsideNarrowAndRegularViewports() async throws {
        let shell = AppModel(tokens: MemoryTokenStore(), transport: LayoutOfflineTransport())
        shell.board = HomeBoard(week: 14, day: 1, development: "", dailyTitle: "", dailySummary: "", intentionTitle: "")
        // Harekeli uzun metin yalnız biçimi dener.
        let arabic = "وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ فَلْيَسْتَجِيبُوا لِي وَلْيُؤْمِنُوا بِي لَعَلَّهُمْ يَرْشُدُونَ"
        shell.spiritScreen.page = JourneyPage(
            date: "2026-12-11", week: 14,
            intention: SpiritCard(id: "i", title: "Örnek niyet başlığı", body: "Örnek niyet cümlesi burada en fazla üç satır görünür."),
            prayer: SpiritCard(id: "p", title: "Örnek", body: "Örnek dua cümlesi kartta kısa durur. İkinci örnek cümle devam eder ve biraz daha uzun olur.", type: "dua"),
            reading: SpiritCard(id: "v", title: "Örnek", body: "Örnek meal metni burada durur ve iki satırdan uzun olduğunda kısalır.", type: "ayet", arabicText: arabic, surahName: "Bakara", surahNumber: 2, ayahNumber: 186),
            reflection: SpiritCard(id: "r", title: "Örnek", body: "Örnek düşünce metni kartta üç satıra kadar görünür ve sonra kısalır.", type: "hadis"),
            dhikr: SpiritCard(id: "d", title: "Örnek zikir", body: "Örnek zikir açıklaması.", type: "zikir")
        )
        shell.spiritScreen.savedIds = ["p"]
        shell.dhikrScreen.saved.session.count = 12
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.first as? UIWindowScene)
        let previous = scene.windows.first { $0.isKeyWindow }
        for (name, width, view) in [
            ("spirit-402", 402, AnyView(SpiritualJourneyView(spirit: shell.spiritScreen, shell: shell))),
            ("spirit-320", 320, AnyView(SpiritualJourneyView(spirit: shell.spiritScreen, shell: shell))),
            ("spirit-born", 320, AnyView(SpiritualJourneyView(spirit: shell.spiritScreen, shell: shell))),
            ("spirit-born-end", 320, AnyView(SpiritualJourneyView(spirit: shell.spiritScreen, shell: shell))),
            ("spirit-detail", 402, AnyView(SpiritDetailView(contentId: "v", spirit: shell.spiritScreen, onOpen: { _ in }))),
        ] {
            let controller = UIHostingController(rootView: view)
            let window = UIWindow(windowScene: scene)
            window.frame = CGRect(x: 0, y: 0, width: width, height: 1800)
            if name.hasPrefix("spirit-born") {
                shell.board = HomeBoard(status: "born", development: "", dailyTitle: "", dailySummary: "", intentionTitle: "")
            }
            window.rootViewController = controller
            window.makeKeyAndVisible()
            defer { window.isHidden = true; previous?.makeKeyAndVisible() }
            try await Task.sleep(for: .milliseconds(900))
            for scroll in descendants(controller.view).compactMap({ $0 as? UIScrollView }) {
                XCTAssertLessThanOrEqual(scroll.contentSize.width, CGFloat(width) + 1)
            }
            if name.hasSuffix("-end"), let scroll = descendants(controller.view).compactMap({ $0 as? UIScrollView }).max(by: { $0.contentSize.height < $1.contentSize.height }) {
                scroll.contentOffset.y = max(0, scroll.contentSize.height - scroll.bounds.height)
                try await Task.sleep(for: .milliseconds(300))
            }
            let attachment = XCTAttachment(image: UIGraphicsImageRenderer(bounds: window.bounds).image { _ in
                window.drawHierarchy(in: window.bounds, afterScreenUpdates: true)
            })
            attachment.name = name
            attachment.lifetime = .keepAlways
            add(attachment)
        }
    }

    func testProfileAndSettingsFitNarrowAndLargeTextViewports() async throws {
        let shell = AppModel(tokens: MemoryTokenStore(), transport: LayoutProfileTransport())
        let profile = shell.profileScreen
        _ = await profile.load()
        await shell.profileActivity.open(guest: false, userId: "u1")
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.first as? UIWindowScene)
        let previous = scene.windows.first { $0.isKeyWindow }
        let screens: [(String, AnyView)] = [
            ("profile", AnyView(ProfileView(profile: profile, activity: shell.profileActivity, shell: shell))),
            ("settings", AnyView(NavigationStack { SettingsView(profile: profile, shell: shell) })),
            ("settings-account", AnyView(NavigationStack { SettingsAccountView(profile: profile, shell: shell) })),
            ("settings-edit", AnyView(NavigationStack { ProfileNameEdit(profile: profile, shell: shell) })),
            ("settings-notices", AnyView(NavigationStack { SettingsNoticeView(profile: profile, shell: shell) })),
            ("settings-preferences", AnyView(NavigationStack { SettingsPreferenceView(profile: profile, shell: shell) })),
            ("settings-privacy", AnyView(NavigationStack { SettingsPrivacyView(shell: shell) })),
            ("settings-support", AnyView(NavigationStack { SettingsSupportView(shell: shell) })),
            ("settings-about", AnyView(NavigationStack { SettingsAboutView() })),
        ]
        for (width, size) in [(402, UIContentSizeCategory.large), (320, .accessibilityMedium)] {
            for (name, view) in screens {
                let controller = UIHostingController(rootView: view)
                let window = UIWindow(windowScene: scene)
                window.frame = CGRect(x: 0, y: 0, width: width, height: 1400)
                window.traitOverrides.preferredContentSizeCategory = size
                window.rootViewController = controller
                window.makeKeyAndVisible()
                defer { window.isHidden = true; previous?.makeKeyAndVisible() }
                try await Task.sleep(for: .milliseconds(700))
                for scroll in descendants(controller.view).compactMap({ $0 as? UIScrollView }) where scroll.contentSize.height > scroll.bounds.height + 1 {
                    XCTAssertLessThanOrEqual(scroll.contentSize.width, scroll.bounds.width + 1, name)
                }
                let attachment = XCTAttachment(image: UIGraphicsImageRenderer(bounds: window.bounds).image { _ in
                    window.drawHierarchy(in: window.bounds, afterScreenUpdates: true)
                })
                attachment.name = "\(name)-\(width)"
                attachment.lifetime = .keepAlways
                add(attachment)
            }
        }
    }

    func testAccountScreenAsksBeforeTheDeletionRequest() async throws {
        let shell = AppModel(tokens: MemoryTokenStore(), transport: LayoutProfileTransport())
        _ = await shell.profileScreen.load()
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.first as? UIWindowScene)
        let previous = scene.windows.first { $0.isKeyWindow }
        let controller = UIHostingController(rootView: NavigationStack { SettingsAccountView(profile: shell.profileScreen, shell: shell) })
        let window = UIWindow(windowScene: scene)
        window.rootViewController = controller
        window.makeKeyAndVisible()
        defer { window.isHidden = true; previous?.makeKeyAndVisible() }
        try await Task.sleep(for: .milliseconds(500))
        shell.profileScreen.confirmDeletion = true
        try await Task.sleep(for: .milliseconds(900))
        let alert = try XCTUnwrap(controller.presentedViewController as? UIAlertController)
        XCTAssertEqual(alert.message, ProfileCopy.deletionNote)
        XCTAssertNil(shell.profileScreen.account?.deletionRequest)
        await withCheckedContinuation { done in alert.dismiss(animated: false) { done.resume() } }
    }

    func testLongArabicIsCutOnlyBetweenWords() {
        let words = Array(repeating: "مَعَ الْعُسْرِ", count: 40).joined(separator: " ")
        let shown = SpiritualJourneyCopy.arabicPreview(words)
        XCTAssertTrue(shown.hasSuffix("…") && shown.unicodeScalars.count <= 81)
        XCTAssertTrue(words.hasPrefix(shown.dropLast() + " "))
        XCTAssertEqual(SpiritualJourneyCopy.arabicPreview("مَعَ"), "مَعَ")
    }

    func testHomeActionGridAndDueDate() {
        XCTAssertEqual(HomeCopy.actionColumns(width: 370, textScale: 1, count: 4), 4)
        XCTAssertEqual(HomeCopy.actionColumns(width: 288, textScale: 1.5, count: 4), 2)
        XCTAssertEqual(HomeCopy.dueDate("2027-06-10"), "10 Haziran 2027")
        XCTAssertNil(HomeCopy.dueDate(nil))
    }

    private func descendants(_ view: UIView) -> [UIView] {
        view.subviews.flatMap { [$0] + descendants($0) }
    }

    func testRenderCheckedScreensWithoutProduction() throws {
        let folder = URL(fileURLWithPath: NSTemporaryDirectory()).appendingPathComponent("yonababy-ios-shots", isDirectory: true)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        try write(journalBoard, name: "journal", folder: folder)
        try write(inboxBoard, name: "inbox", folder: folder)
        try write(namesBoard, name: "baby-names", folder: folder)
        for name in ["journal", "inbox", "baby-names"] {
            let file = folder.appendingPathComponent("\(name).png")
            let data = try Data(contentsOf: file)
            XCTAssertGreaterThan(data.count, 500, name)
        }
    }

    private var journalBoard: some View {
        VStack(spacing: 12) {
            JournalMemoryCard(entry: JournalEntry(id: "0", displayTitle: "İlk ultrason", preview: "Kısa not", entryDate: "2026-10-10", entryType: "note"))
            JournalMemoryCard(entry: JournalEntry(id: "1", displayTitle: "Mektup", preview: "Bebeğe", entryDate: "2026-10-09", entryType: "letter"))
            JournalMemoryCard(entry: JournalEntry(id: "2", displayTitle: "Bir his", preview: "Sakin", entryDate: "2026-10-08", entryType: "feeling"))
        }
        .padding(16)
        .frame(width: 390)
        .background(YonababyColor.background)
    }

    private var inboxBoard: some View {
        let now = istanbulDate(day: 10, hour: 12)
        return InboxView.InboxFeed(
            notes: [
                InboxNote(id: "n1", type: "DAILY_CONTENT", title: "Bugünün yazısı", body: "Kısa", deepLink: "nur://home", isRead: false, createdAt: "2026-10-10T08:00:00Z"),
                InboxNote(id: "n2", type: "WEEKLY_PREGNANCY", title: "Hafta", body: "Okundu", deepLink: "nur://pregnancy/week/12", isRead: true, createdAt: "2026-10-09T08:00:00Z"),
            ],
            now: now,
            onOpen: { _ in }
        )
        .padding(16)
        .frame(width: 390)
        .background(YonababyColor.white)
    }

    private var namesBoard: some View {
        let screen = BabyNameListViewModel(names: ShotNames())
        screen.names = [BabyNameCard(id: "n1", name: "Elif", gender: "female", meaning: "sıcak", traitNames: ["Sevgi Dolu"])]
        screen.step = "results"
        return BabyNameResultsView(names: screen)
            .frame(width: 390, height: 700)
            .background(YonababyColor.background)
    }

    private func write<V: View>(_ view: V, name: String, folder: URL) throws {
        let renderer = ImageRenderer(content: view)
        renderer.scale = 2
        let image = renderer.uiImage
        let data = try XCTUnwrap(image?.pngData())
        try data.write(to: folder.appendingPathComponent("\(name).png"))
    }
}

private struct LayoutOfflineTransport: HTTPTransport {
    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        throw URLError(.notConnectedToInternet)
    }
}

private struct LayoutProfileTransport: HTTPTransport {
    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let path = request.url?.path ?? ""
        let body = switch path {
        case "/api/v1/me": #"{"id":"u1","email":"ornek@example.com","displayName":"Örnek Kullanıcı","status":"active","emailVerified":false,"hasPassword":true,"hasGoogle":false}"#
        case "/api/v1/pregnancy": #"{"week":14,"day":1,"trimester":2,"dueDate":"2027-06-10"}"#
        case "/api/v1/forum/me/summary": #"{"nickname":"ornekanne","topicCount":3,"replyCount":12,"unreadReplyCount":1}"#
        case "/api/v1/forum/me/replies": #"{"items":[{"id":"r1","topicId":"t1","topicTitle":"Örnek konu başlığı","body":"Örnek yanıt metni burada en fazla üç satır görünür.","author":{"nickname":"örneküye"},"read":false,"createdAt":"2026-12-03T08:00:00Z"}],"page":1,"hasMore":false}"#
        case "/api/v1/daily/categories": #"{"categories":{}}"#
        default: "{}"
        }
        return (Data(body.utf8), HTTPURLResponse(url: request.url!, statusCode: 200, httpVersion: nil, headerFields: nil)!)
    }
}

private struct LayoutInboxTransport: HTTPTransport {
    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let rows: [[String: Any]] = (0..<12).map { index in
            ["id": "layout-\(index)", "type": "SYSTEM", "title": "Ekrana sığması gereken uzun bildirim başlığı", "body": "Satır sonlarına düzgün bölünen uzun bildirim metni. https://example.com/uzun-bir-baglanti", "deepLink": "nur://home", "isRead": false, "createdAt": "2026-10-27T08:00:00Z"]
        }
        return (try JSONSerialization.data(withJSONObject: ["items": rows, "hasNext": false]), HTTPURLResponse(url: request.url!, statusCode: 200, httpVersion: nil, headerFields: nil)!)
    }
}

private func istanbulDate(day: Int, hour: Int) -> Date {
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = TimeZone(identifier: "Europe/Istanbul")!
    return calendar.date(from: DateComponents(year: 2026, month: 10, day: day, hour: hour))!
}

private struct ShotNames: BabyNamesRepositoryProtocol {
    func traits() async throws -> [BabyTrait] { [] }
    func names(_ query: BabyNameQuery) async throws -> BabyNamePage {
        BabyNamePage(items: [], nextCursor: nil, hasMore: false)
    }
    func favorite(id: String, favorite: Bool) async throws -> Bool { favorite }
    func save(name: String) async throws -> PregnancyProfile { PregnancyProfile() }
}
