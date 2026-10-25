import XCTest
@testable import Yonababy

@MainActor
final class CommunityModelTests: XCTestCase {
    func testListLoadingSuccessEmptyAndError() async {
        let repository = FakeCommunityRepository()
        repository.page = ForumTopicPage(items: [sampleTopic()], page: 1, hasMore: false)
        let pause = CommunityPause()
        repository.pause = pause
        let list = CommunityListViewModel(community: repository)
        let started = expectation(description: "liste başladı")
        repository.onTopics = { started.fulfill() }
        let task = Task { await list.load(guest: false) }
        await fulfillment(of: [started], timeout: 1)
        XCTAssertTrue(list.busy)
        XCTAssertTrue(list.items.isEmpty)
        pause.resume()
        await task.value
        XCTAssertEqual(list.items.map(\.title), ["İlk konu"])
        XCTAssertEqual(list.items.first?.author.nickname, "Üye")
        XCTAssertNil(list.notice)

        repository.onTopics = nil
        repository.page = ForumTopicPage(items: [], page: 1, hasMore: false)
        repository.pause = nil
        let empty = CommunityListViewModel(community: repository)
        await empty.load(guest: false)
        XCTAssertTrue(empty.items.isEmpty)
        XCTAssertNil(empty.notice)

        repository.failure = APIFailure(status: 503, message: "alınamadı")
        let failed = CommunityListViewModel(community: repository)
        await failed.load(guest: false)
        XCTAssertTrue(failed.items.isEmpty)
        XCTAssertEqual(failed.notice, "alınamadı")
    }

    func testPaginationAndCategoryChange() async {
        let repository = FakeCommunityRepository()
        repository.pages = [
            1: ForumTopicPage(items: [sampleTopic()], page: 1, hasMore: true),
            2: ForumTopicPage(items: [sampleTopic(id: "t2", title: "İkinci")], page: 2, hasMore: true),
        ]
        let list = CommunityListViewModel(community: repository)
        await list.load(guest: false)
        await list.more(guest: false)
        XCTAssertEqual(list.items.map(\.id), ["t1", "t2"])
        XCTAssertEqual(repository.topicPages, [1, 2])

        repository.failure = APIFailure(status: 500, message: "sonraki yok")
        await list.more(guest: false)
        XCTAssertEqual(list.items.map(\.id), ["t1", "t2"])
        XCTAssertEqual(list.notice, "sonraki yok")

        repository.failure = nil
        repository.topicPages = []
        await list.choose(ForumCategory(id: "c1", slug: "gun", name: "Gün"), guest: false)
        XCTAssertEqual(list.categoryId, "c1")
        XCTAssertEqual(list.tab, .latest)
        XCTAssertEqual(repository.lastSort, "latest")
        XCTAssertEqual(repository.lastCategory, "c1")
        XCTAssertEqual(list.items.map(\.id), ["t1"])

        await list.select(.popular, guest: false)
        XCTAssertNil(list.categoryId)
        XCTAssertEqual(repository.lastSort, "popular")
    }

    func testGuestFollowingDoesNotCallTheEndpoint() async {
        let repository = FakeCommunityRepository()
        let list = CommunityListViewModel(community: repository)
        await list.select(.following, guest: true)
        XCTAssertEqual(repository.followingPages, [])
        XCTAssertEqual(list.notice, CommunityCopy.account)
        XCTAssertTrue(list.items.isEmpty)
    }

    func testCreateKeepsTheDraftAndBlocksASecondSend() async {
        let repository = FakeCommunityRepository()
        let composer = TopicComposerViewModel(community: repository)
        composer.begin(categories: [ForumCategory(id: "c1", slug: "gun", name: "Gün")], selected: "c1")
        let missing = await composer.save()
        XCTAssertNil(missing)
        XCTAssertEqual(repository.creates, 0)
        XCTAssertEqual(composer.notice, "Başlık gerekli.")

        composer.title = "Başlık"
        composer.body = "Metin"
        repository.failure = APIFailure(status: 403, message: CommunityCopy.account)
        let denied = await composer.save()
        XCTAssertNil(denied)
        XCTAssertEqual(composer.title, "Başlık")
        XCTAssertTrue(composer.open)
        XCTAssertEqual(composer.notice, CommunityCopy.account)

        repository.failure = APIFailure(status: 403, message: CommunityCopy.nickname)
        _ = await composer.save()
        XCTAssertTrue(composer.needsNickname)
        composer.nickname = "Ada"
        repository.failure = nil
        repository.created = sampleTopic()
        repository.creates = 0
        let pause = CommunityPause()
        repository.pause = pause
        let started = expectation(description: "konu gönderimi")
        repository.onCreate = { started.fulfill() }
        let first = Task { await composer.save() }
        await fulfillment(of: [started], timeout: 1)
        let second = await composer.save()
        XCTAssertNil(second)
        pause.resume()
        let saved = await first.value
        XCTAssertEqual(saved?.id, "t1")
        XCTAssertEqual(repository.creates, 1)
        XCTAssertEqual(repository.nicknames, ["Ada"])
    }

    func testReplyBlocksASecondSendAndKeepsTheTextOnFailure() async {
        let repository = FakeCommunityRepository()
        repository.detail = sampleDetail()
        let detail = TopicDetailViewModel(community: repository)
        await detail.load(id: "t1")
        detail.replyText = "   "
        await detail.sendReply()
        XCTAssertEqual(repository.repliesSent, 0)

        detail.replyText = "Katılıyorum"
        repository.failure = APIFailure(status: 403, message: CommunityCopy.account)
        await detail.sendReply()
        XCTAssertEqual(detail.replyText, "Katılıyorum")
        XCTAssertEqual(detail.replies.count, 0)
        XCTAssertEqual(detail.notice, CommunityCopy.account)

        repository.failure = nil
        repository.createdReply = ForumReply(id: "r1", body: "Katılıyorum")
        repository.repliesSent = 0
        let pause = CommunityPause()
        repository.pause = pause
        let started = expectation(description: "yanıt gönderimi")
        repository.onReply = { started.fulfill() }
        let first = Task { await detail.sendReply() }
        await fulfillment(of: [started], timeout: 1)
        await detail.sendReply()
        pause.resume()
        await first.value
        XCTAssertEqual(repository.repliesSent, 1)
        XCTAssertEqual(detail.replies.map(\.id), ["r1"])
        XCTAssertEqual(detail.replyText, "")
    }

    func testDirectReplyStaysUnderItsParentAndFocusOpensThatThread() async {
        let repository = FakeCommunityRepository()
        var page = sampleDetail()
        page.replies = [ForumReply(id: "root", body: "soru", author: ForumAuthor(nickname: "Ali"))]
        page.focus = ForumReply(id: "child", body: "cevap", parentReplyId: "root", targetNickname: "Ali")
        repository.detail = page
        let detail = TopicDetailViewModel(community: repository)
        await detail.load(id: "t1", replyId: "child")
        XCTAssertEqual(detail.highlightReplyId, "child")
        XCTAssertEqual(detail.threads["root"]?.map(\.id), ["child"])
        XCTAssertFalse(detail.replies.contains { $0.id == "child" })

        detail.reply(to: detail.replies[0])
        detail.replyText = "yeni"
        repository.createdReply = ForumReply(id: "next", body: "yeni", parentReplyId: "root")
        await detail.sendReply()
        XCTAssertEqual(repository.lastReply?.parentReplyId, "root")
        XCTAssertEqual(detail.threads["root"]?.map(\.id), ["child", "next"])
        XCTAssertEqual(detail.replies.map(\.id), ["root"])
        XCTAssertNil(detail.replyToId)
    }

    func testLikeUnlikeAndFailedLikeDoesNotStick() async {
        let repository = FakeCommunityRepository()
        repository.detail = sampleDetail()
        let detail = TopicDetailViewModel(community: repository)
        await detail.load(id: "t1")
        repository.likeResult = ForumLikeResult(liked: true, likeCount: 3)
        await detail.toggleLike(type: "topic", id: "t1")
        XCTAssertEqual(detail.topic?.liked, true)
        XCTAssertEqual(detail.topic?.likeCount, 3)
        repository.likeResult = ForumLikeResult(liked: false, likeCount: 2)
        await detail.toggleLike(type: "topic", id: "t1")
        XCTAssertEqual(detail.topic?.liked, false)
        XCTAssertEqual(detail.topic?.likeCount, 2)
        XCTAssertEqual(repository.likes.map(\.targetType), ["topic", "topic"])
        XCTAssertEqual(repository.unlikeCount, 1)
        await detail.toggleFollow()
        XCTAssertEqual(detail.topic?.followed, true)
        repository.failure = APIFailure(status: 403, message: CommunityCopy.account)
        await detail.toggleFollow()
        XCTAssertEqual(detail.topic?.followed, true)
        await detail.toggleLike(type: "topic", id: "t1")
        XCTAssertEqual(detail.topic?.liked, false)
        XCTAssertEqual(detail.topic?.likeCount, 2)
        XCTAssertEqual(detail.notice, CommunityCopy.account)
    }

    func testReportUsesTheServerResult() async {
        let repository = FakeCommunityRepository()
        repository.detail = sampleDetail()
        let detail = TopicDetailViewModel(community: repository)
        await detail.load(id: "t1")
        detail.beginReport(type: "topic", id: "t1")
        detail.reason = "health"
        detail.note = "kısa"
        repository.failure = APIFailure(status: 409, message: "Bu içerik zaten şikâyet edildi.")
        await detail.sendReport()
        XCTAssertFalse(detail.reported)
        XCTAssertTrue(detail.reportOpen)
        XCTAssertEqual(detail.notice, "Bu içerik zaten şikâyet edildi.")

        repository.failure = nil
        await detail.sendReport()
        XCTAssertTrue(detail.reported)
        XCTAssertFalse(detail.reportOpen)
        XCTAssertEqual(repository.reports.first?.reason, "health")
        XCTAssertEqual(repository.reports.first?.note, "kısa")
    }

    func testTopicEditKeepsTheDraftAndBlocksASecondSave() async {
        let repository = FakeCommunityRepository()
        repository.detail = sampleDetail()
        repository.mine = ForumSelf(nickname: "Ada", topics: [sampleTopic()])
        let detail = TopicDetailViewModel(community: repository)
        await detail.load(id: "t1")
        XCTAssertTrue(detail.ownsTopic)
        detail.beginEditTopic()
        XCTAssertEqual(detail.editTitle, "İlk konu")
        XCTAssertEqual(detail.editBody, "tam metin")
        detail.editTitle = "Yeni başlık"
        repository.failure = APIFailure(status: 404, message: "Konu bulunamadı.")
        await detail.saveTopic()
        XCTAssertEqual(detail.editTitle, "Yeni başlık")
        XCTAssertEqual(detail.editBody, "tam metin")
        XCTAssertEqual(detail.topic?.title, "İlk konu")
        XCTAssertTrue(detail.editingTopic)

        repository.failure = nil
        repository.updateCount = 0
        let pause = CommunityPause()
        repository.updatePause = pause
        let started = expectation(description: "konu kaydı")
        repository.onUpdate = { started.fulfill() }
        let first = Task { await detail.saveTopic() }
        await fulfillment(of: [started], timeout: 1)
        await detail.saveTopic()
        pause.resume()
        await first.value
        XCTAssertEqual(repository.updateCount, 1)
        XCTAssertEqual(detail.topic?.title, "Yeni başlık")
        XCTAssertFalse(detail.editingTopic)
        XCTAssertEqual(detail.changedTopic?.title, "Yeni başlık")
        XCTAssertFalse(repository.patches[0].title.isEmpty)
    }

    func testTopicDeleteRequiresOwnershipAndKeepsTheTopicOnFailure() async {
        let repository = FakeCommunityRepository()
        repository.detail = sampleDetail()
        let stranger = TopicDetailViewModel(community: repository)
        await stranger.load(id: "t1")
        XCTAssertFalse(stranger.ownsTopic)
        stranger.confirmDeleteTopic = true
        await stranger.deleteTopic()
        XCTAssertEqual(repository.deleteCount, 0)
        XCTAssertNotNil(stranger.topic)

        let guest = TopicDetailViewModel(community: repository)
        repository.mine = ForumSelf(nickname: "Ada", topics: [sampleTopic()])
        await guest.load(id: "t1", guest: true)
        XCTAssertFalse(guest.ownsTopic)
        await guest.deleteTopic()
        XCTAssertEqual(repository.deleteCount, 0)

        let owner = TopicDetailViewModel(community: repository)
        await owner.load(id: "t1")
        repository.failure = APIFailure(status: 404, message: "Konu bulunamadı.")
        await owner.deleteTopic()
        XCTAssertEqual(repository.deleteCount, 1)
        XCTAssertNil(owner.removedTopicId)
        XCTAssertEqual(owner.topic?.id, "t1")

        repository.failure = nil
        await owner.deleteTopic()
        XCTAssertEqual(owner.removedTopicId, "t1")
        XCTAssertEqual(owner.topic?.id, "t1")
    }

    func testReplyEditAndDeleteStayWithTheAuthor() async {
        let repository = FakeCommunityRepository()
        let reply = ForumReply(id: "r1", body: "Eski yanıt")
        repository.detail = ForumTopicDetail(topic: sampleTopic(), replies: [reply], page: 1, hasMore: false)
        repository.mine = ForumSelf(nickname: "Ada", replies: [reply])
        let detail = TopicDetailViewModel(community: repository)
        await detail.load(id: "t1")
        XCTAssertTrue(detail.ownsReply("r1"))
        detail.beginEditReply("r1")
        detail.editReplyText = "Yeni yanıt"
        repository.failure = APIFailure(status: 404, message: "Yanıt bulunamadı.")
        await detail.saveReply()
        XCTAssertEqual(detail.replies.first?.body, "Eski yanıt")
        XCTAssertEqual(detail.editReplyText, "Yeni yanıt")

        repository.failure = nil
        await detail.saveReply()
        XCTAssertEqual(detail.replies.first?.body, "Yeni yanıt")
        XCTAssertNil(detail.editingReplyId)

        detail.askDeleteReply("r1")
        repository.failure = APIFailure(status: 404, message: "Yanıt bulunamadı.")
        await detail.deleteReply()
        XCTAssertEqual(detail.replies.map(\.id), ["r1"])
        XCTAssertEqual(detail.topic?.replyCount, 1)

        repository.failure = nil
        await detail.deleteReply()
        XCTAssertTrue(detail.replies.isEmpty)
        XCTAssertEqual(detail.topic?.replyCount, 0)
        XCTAssertEqual(detail.changedTopic?.replyCount, 0)
    }

    func testSearchResetsPagingAndIgnoresAStaleResponse() async {
        let repository = FakeCommunityRepository()
        repository.pages = [
            1: ForumTopicPage(items: [sampleTopic(id: "old")], page: 1, hasMore: true),
            2: ForumTopicPage(items: [sampleTopic(id: "next")], page: 2, hasMore: false),
        ]
        repository.pagesByQuery = [
            "alfa": ForumTopicPage(items: [sampleTopic(id: "a", title: "Alfa")], page: 1, hasMore: true),
            "beta": ForumTopicPage(items: [sampleTopic(id: "b", title: "Beta")], page: 1, hasMore: false),
        ]
        let list = CommunityListViewModel(community: repository)
        await list.load(guest: false)
        await list.more(guest: false)
        XCTAssertEqual(list.items.map(\.id), ["old", "next"])

        let callsBeforeShortQuery = repository.topicPages.count
        await list.search("a", guest: false)
        XCTAssertEqual(list.searchNotice, CommunityCopy.shortQuery)
        XCTAssertEqual(repository.topicPages.count, callsBeforeShortQuery)
        XCTAssertEqual(list.items.map(\.id), ["old", "next"])

        await list.search("  alfa  ", guest: false)
        XCTAssertEqual(list.page, 1)
        XCTAssertEqual(list.items.map(\.id), ["a"])
        XCTAssertEqual(repository.lastQuery, "alfa")
        XCTAssertEqual(repository.lastSort, "latest")
        await list.choose(ForumCategory(id: "c1", slug: "gun", name: "Gün"), guest: false)
        XCTAssertEqual(repository.lastCategory, "c1")
        XCTAssertEqual(repository.lastQuery, "alfa")
        await list.more(guest: false)
        XCTAssertEqual(repository.lastQuery, "alfa")
        XCTAssertEqual(repository.lastCategory, "c1")

        await list.select(.popular, guest: false)
        XCTAssertEqual(repository.lastSort, "popular")
        XCTAssertEqual(repository.lastQuery, "alfa")
        await list.select(.following, guest: false)
        XCTAssertEqual(repository.followingPages.last, 1)
        XCTAssertEqual(repository.lastQuery, "alfa")

        repository.page = ForumTopicPage(items: [], page: 1, hasMore: false)
        await list.search("yok", guest: false)
        XCTAssertTrue(list.items.isEmpty)
        XCTAssertNil(list.notice)

        let pause = CommunityPause()
        repository.pause = pause
        let beforeStale = repository.topicPages.count
        let first = Task { await list.search("alfa", guest: false) }
        for _ in 0..<50 where repository.topicPages.count < beforeStale + 1 {
            try? await Task.sleep(nanoseconds: 10_000_000)
        }
        let second = Task { await list.search("beta", guest: false) }
        for _ in 0..<50 where repository.topicPages.count < beforeStale + 2 {
            try? await Task.sleep(nanoseconds: 10_000_000)
        }
        pause.resume()
        pause.resume()
        await first.value
        await second.value
        XCTAssertEqual(list.items.map(\.id), ["b"])
    }

    func testListReplaceAndRemoveFollowTheDetail() {
        let list = CommunityListViewModel(community: FakeCommunityRepository())
        list.items = [sampleTopic()]
        var edited = sampleTopic()
        edited.title = "Güncel"
        edited.body = "yeni metin"
        edited.replyCount = 3
        list.replace(edited)
        XCTAssertEqual(list.items.first?.title, "Güncel")
        XCTAssertEqual(list.items.first?.preview, "yeni metin")
        XCTAssertEqual(list.items.first?.replyCount, 3)
        list.opened = "t1"
        list.remove("t1")
        XCTAssertTrue(list.items.isEmpty)
        XCTAssertNil(list.opened)
    }
}

final class CommunityRepositoryTests: XCTestCase {
    func testReadsWritesAndEmptyStayOnTheForumContract() async throws {
        let transport = CommunityTransport()
        transport.handlers["GET /api/v1/forum/categories"] = (Data(#"{"notice":"deneyim","categories":[]}"#.utf8), 200)
        transport.handlers["GET /api/v1/forum/topics?page=1&limit=20&sort=latest"] = (Data(#"{"items":[],"page":1,"limit":20,"hasMore":false}"#.utf8), 200)
        transport.handlers["GET /api/v1/forum/topics?page=1&limit=20&sort=popular&categoryId=c1"] = (Data(topicPageJSON.utf8), 200)
        transport.handlers["GET /api/v1/forum/topics/t1?page=1&limit=20&roots=true"] = (Data(detailJSON.utf8), 200)
        transport.handlers["POST /api/v1/forum/topics"] = (Data(topicJSON.utf8), 201)
        transport.handlers["POST /api/v1/forum/topics/t1/replies"] = (Data(#"{"id":"r1","body":"Katılıyorum","author":{"nickname":"Üye"},"likeCount":0,"liked":false}"#.utf8), 201)
        transport.handlers["POST /api/v1/forum/likes"] = (Data(#"{"liked":true,"likeCount":1}"#.utf8), 200)
        transport.handlers["DELETE /api/v1/forum/likes"] = (Data(#"{"liked":false,"likeCount":0}"#.utf8), 200)
        transport.handlers["POST /api/v1/forum/reports"] = (Data(#"{"status":"open"}"#.utf8), 201)
        let repository = CommunityRepository(api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { "token" }))
        let empty = try await repository.categories()
        XCTAssertTrue(empty.categories.isEmpty)
        let none = try await repository.topics(page: 1, categoryId: nil, sort: "latest", query: nil)
        XCTAssertTrue(none.items.isEmpty)
        let popular = try await repository.topics(page: 1, categoryId: "c1", sort: "popular", query: nil)
        XCTAssertEqual(popular.items.first?.preview, "kısa")
        XCTAssertNil(popular.items.first?.body)
        let detail = try await repository.topic(id: "t1", page: 1)
        XCTAssertEqual(detail.topic.body, "tam metin")
        XCTAssertEqual(detail.topic.author.nickname, "Üye")
        XCTAssertFalse(detail.topic.author.editorial)
        let marked = #"{"id":"t2","title":"Işık","author":{"nickname":"Yonababy Editör","editorial":true},"replyCount":2,"likeCount":0,"liked":false,"pinned":false,"resolved":false,"followed":false}"#
        let editorial = try JSONDecoder().decode(ForumTopic.self, from: Data(marked.utf8))
        XCTAssertEqual(editorial.author.nickname, "Yonababy Editör")
        XCTAssertTrue(editorial.author.editorial)
        XCTAssertEqual(CommunityCopy.editorial, "Rehber")
        _ = try await repository.createTopic(ForumTopicBody(categoryId: "c1", title: "Başlık", body: "Metin"))
        _ = try await repository.createReply(topicId: "t1", body: ForumReplyBody(body: "Katılıyorum"))
        let liked = try await repository.like(ForumTargetBody(targetType: "topic", targetId: "t1"))
        XCTAssertTrue(liked.liked)
        let removed = try await repository.unlike(ForumTargetBody(targetType: "topic", targetId: "t1"))
        XCTAssertFalse(removed.liked)
        let report = try await repository.report(ForumReportBody(targetType: "reply", targetId: "r1", reason: "spam", note: nil))
        XCTAssertEqual(report.status, "open")
        XCTAssertFalse(transport.calls.contains { $0.contains("/api/v1/home") })
        let unlike = transport.bodies["DELETE /api/v1/forum/likes"] ?? ""
        XCTAssertTrue(unlike.contains("targetType"))
        XCTAssertTrue(unlike.contains("topic"))
    }

    func testSearchEditAndDeleteUseTheForumContract() async throws {
        let transport = CommunityTransport()
        transport.handlers["GET /api/v1/forum/topics?page=1&limit=20&sort=latest"] = (Data(topicPageJSON.utf8), 200)
        transport.handlers["GET /api/v1/forum/topics?page=1&limit=20&sort=latest&q=uyku"] = (Data(topicPageJSON.utf8), 200)
        transport.handlers["GET /api/v1/forum/following?page=1&limit=20&q=uyku"] = (Data(topicPageJSON.utf8), 200)
        transport.handlers["GET /api/v1/forum/me?page=1&limit=20"] = (Data(#"{"nickname":"Ada","topics":[],"replies":[]}"#.utf8), 200)
        transport.handlers["PATCH /api/v1/forum/topics/t1"] = (Data(topicJSON.utf8), 200)
        transport.handlers["DELETE /api/v1/forum/topics/t1"] = (Data(), 204)
        transport.handlers["PATCH /api/v1/forum/replies/r1"] = (Data(#"{"id":"r1","body":"Güncel","author":{"nickname":"Üye"},"likeCount":0,"liked":false}"#.utf8), 200)
        transport.handlers["DELETE /api/v1/forum/replies/r1"] = (Data(), 204)
        let repository = CommunityRepository(api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { "token" }))
        let found = try await repository.topics(page: 1, categoryId: nil, sort: "latest", query: "uyku")
        XCTAssertEqual(found.items.first?.id, "t1")
        _ = try await repository.following(page: 1, query: "uyku")
        _ = try await repository.topics(page: 1, categoryId: nil, sort: "latest", query: "a")
        XCTAssertTrue(transport.calls.contains("GET /api/v1/forum/following?page=1&limit=20&q=uyku"))
        XCTAssertFalse(transport.calls.contains { $0.contains("q=a") })
        let saved = try await repository.updateTopic(id: "t1", body: ForumTopicPatch(title: "Yeni", body: "Metin"))
        XCTAssertEqual(saved.id, "t1")
        try await repository.deleteTopic(id: "t1")
        let reply = try await repository.updateReply(id: "r1", body: ForumReplyBody(body: "Güncel"))
        XCTAssertEqual(reply.body, "Güncel")
        try await repository.deleteReply(id: "r1")
        let mine = try await repository.ownPosts()
        XCTAssertEqual(mine.nickname, "Ada")
        let patch = transport.bodies["PATCH /api/v1/forum/topics/t1"] ?? ""
        XCTAssertFalse(patch.contains("categoryId"))
    }

    func testUnauthorizedAndMissingTopicStayErrors() async {
        let transport = CommunityTransport()
        transport.handlers["POST /api/v1/forum/topics"] = (Data(#"{"message":"Yazmak için hesap gerekir. Okuma misafir oturumuyla sürebilir."}"#.utf8), 403)
        transport.handlers["GET /api/v1/forum/topics/missing?page=1&limit=20&roots=true"] = (Data(#"{"message":"Konu bulunamadı."}"#.utf8), 404)
        let repository = CommunityRepository(api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { "token" }))
        do {
            _ = try await repository.createTopic(ForumTopicBody(categoryId: "c1", title: "Başlık", body: "Metin"))
            XCTFail("Misafir konu açtı")
        } catch let failure as APIFailure {
            XCTAssertEqual(failure.status, 403)
            XCTAssertEqual(failure.message, CommunityCopy.account)
        } catch {
            XCTFail("Beklenmeyen hata \(error)")
        }
        do {
            _ = try await repository.topic(id: "missing", page: 1)
            XCTFail("Olmayan konu döndü")
        } catch let failure as APIFailure {
            XCTAssertEqual(failure.status, 404)
            XCTAssertEqual(failure.message, "Konu bulunamadı.")
        } catch {
            XCTFail("Beklenmeyen hata \(error)")
        }
    }

    @MainActor
    func testPromptCacheSkipsSameDayAndDropsStaleDaily() async {
        let store = UserDefaults(suiteName: "forum-prompts-\(UUID().uuidString)")!
        let repository = FakeCommunityRepository()
        let prompt = ForumPrompt(id: "q1", categoryId: "c1", categoryName: "Belirtiler", question: "İlk belirtiler?", description: nil, sortOrder: 1)
        repository.promptPayload = ForumPromptPayload(date: "2026-10-13", item: prompt, items: [prompt])
        let list = CommunityListViewModel(community: repository, promptStore: store)
        list.forumToday = { "2026-10-13" }
        await list.load(guest: true)
        await list.load(guest: true)
        XCTAssertEqual(repository.promptCalls, 1)
        XCTAssertEqual(list.dailyPrompt?.id, "q1")
        list.hold(prompt)
        XCTAssertTrue(list.accountPrompt)
        XCTAssertEqual(list.pendingPrompt?.categoryId, "c1")
        repository.failure = URLError(.notConnectedToInternet)
        list.forumToday = { "2026-10-14" }
        await list.load(guest: false)
        XCTAssertNil(list.dailyPrompt)
        XCTAssertEqual(list.prompts.map(\.id), ["q1"])
    }

    @MainActor
    func testComposerKeepsPromptTitleAndEmptyBody() {
        let composer = TopicComposerViewModel(community: FakeCommunityRepository())
        composer.begin(categories: [ForumCategory(id: "c1", slug: "gun", name: "Gün")], selected: "c1", title: "Soru")
        XCTAssertEqual(composer.title, "Soru")
        XCTAssertEqual(composer.categoryId, "c1")
        XCTAssertEqual(composer.body, "")
        XCTAssertTrue(composer.open)
    }

    func testIstanbulDayBoundary() {
        let parser = ISO8601DateFormatter()
        let early = parser.date(from: "2026-10-13T20:30:00Z")!
        let late = parser.date(from: "2026-10-13T21:30:00Z")!
        XCTAssertEqual(ForumPromptCache.istanbulDay(early), "2026-10-13")
        XCTAssertEqual(ForumPromptCache.istanbulDay(late), "2026-10-14")
    }
}

private func sampleTopic(id: String = "t1", title: String = "İlk konu") -> ForumTopic {
    ForumTopic(id: id, title: title, preview: "kısa", author: ForumAuthor(nickname: "Üye"), replyCount: 1, likeCount: 2)
}

private func sampleDetail() -> ForumTopicDetail {
    ForumTopicDetail(
        notice: "deneyim",
        topic: ForumTopic(id: "t1", title: "İlk konu", body: "tam metin", author: ForumAuthor(nickname: "Üye")),
        replies: [],
        page: 1,
        hasMore: false
    )
}

private let topicJSON = #"{"id":"t1","title":"İlk konu","preview":"kısa","author":{"nickname":"Üye"},"replyCount":0,"likeCount":0,"liked":false,"pinned":false,"resolved":false,"followed":false}"#
private let topicPageJSON = #"{"items":[\#(topicJSON)],"page":1,"limit":20,"hasMore":false}"#
private let detailJSON = #"{"notice":"deneyim","topic":{"id":"t1","title":"İlk konu","preview":"kısa","body":"tam metin","author":{"nickname":"Üye"},"replyCount":0,"likeCount":0,"liked":false,"pinned":false,"resolved":false,"followed":false},"replies":[],"page":1,"limit":20,"hasMore":false}"#

private final class FakeCommunityRepository: CommunityRepositoryProtocol, @unchecked Sendable {
    var catalog = ForumCatalog(notice: "deneyim", categories: [ForumCategory(id: "c1", slug: "gun", name: "Gün")])
    var page = ForumTopicPage(items: [], page: 1, hasMore: false)
    var pages: [Int: ForumTopicPage] = [:]
    var detail = sampleDetail()
    var created = sampleTopic()
    var createdReply = ForumReply(id: "r1", body: "Katılıyorum")
    var likeResult = ForumLikeResult(liked: true, likeCount: 1)
    var failure: Error?
    var creates = 0
    var repliesSent = 0
    var lastReply: ForumReplyBody?
    var unlikeCount = 0
    var likes: [ForumTargetBody] = []
    var reports: [ForumReportBody] = []
    var nicknames: [String] = []
    var topicPages: [Int] = []
    var followingPages: [Int] = []
    var queries: [String?] = []
    var lastSort = ""
    var lastCategory: String?
    var lastQuery: String?
    var pagesByQuery: [String: ForumTopicPage] = [:]
    var pause: CommunityPause?
    var updatePause: CommunityPause?
    var onTopics: (@Sendable () -> Void)?
    var onCreate: (@Sendable () -> Void)?
    var onReply: (@Sendable () -> Void)?
    var onUpdate: (@Sendable () -> Void)?
    var updateCount = 0
    var deleteCount = 0
    var replyUpdateCount = 0
    var replyDeleteCount = 0
    var patches: [ForumTopicPatch] = []
    var replyPatches: [ForumReplyBody] = []
    var mine = ForumSelf(nickname: nil)
    var promptPayload = ForumPromptPayload(date: "2026-10-13", item: nil, items: [])
    var promptCalls = 0

    func categories() async throws -> ForumCatalog { catalog }

    func questionTemplates() async throws -> ForumPromptPayload {
        promptCalls += 1
        if let failure { throw failure }
        return promptPayload
    }

    func topics(page: Int, categoryId: String?, sort: String, query: String?) async throws -> ForumTopicPage {
        onTopics?()
        topicPages.append(page)
        queries.append(query)
        lastSort = sort
        lastCategory = categoryId
        lastQuery = query
        await pause?.wait()
        if let failure { throw failure }
        if let query, let match = pagesByQuery[query] { return match }
        return pages[page] ?? self.page
    }

    func following(page: Int, query: String?) async throws -> ForumTopicPage {
        followingPages.append(page)
        queries.append(query)
        lastQuery = query
        await pause?.wait()
        if let failure { throw failure }
        if let query, let match = pagesByQuery[query] { return match }
        return self.page
    }

    func topic(id: String, page: Int) async throws -> ForumTopicDetail {
        if let failure { throw failure }
        return detail
    }

    func replies(topicId: String, page: Int) async throws -> ForumReplyPage {
        ForumReplyPage(items: [], page: page, hasMore: false)
    }

    func createTopic(_ body: ForumTopicBody) async throws -> ForumTopic {
        creates += 1
        onCreate?()
        await pause?.wait()
        if let failure { throw failure }
        return created
    }

    func updateTopic(id: String, body: ForumTopicPatch) async throws -> ForumTopic {
        updateCount += 1
        patches.append(body)
        onUpdate?()
        await updatePause?.wait()
        if let failure { throw failure }
        var next = detail.topic
        next.id = id
        next.title = body.title
        next.body = body.body
        return next
    }

    func deleteTopic(id: String) async throws {
        deleteCount += 1
        await updatePause?.wait()
        if let failure { throw failure }
    }

    func createReply(topicId: String, body: ForumReplyBody) async throws -> ForumReply {
        repliesSent += 1
        lastReply = body
        onReply?()
        await pause?.wait()
        if let failure { throw failure }
        return createdReply
    }

    func updateReply(id: String, body: ForumReplyBody) async throws -> ForumReply {
        replyUpdateCount += 1
        replyPatches.append(body)
        onUpdate?()
        await updatePause?.wait()
        if let failure { throw failure }
        return ForumReply(id: id, body: body.body, author: createdReply.author, likeCount: createdReply.likeCount, liked: createdReply.liked)
    }

    func deleteReply(id: String) async throws {
        replyDeleteCount += 1
        await updatePause?.wait()
        if let failure { throw failure }
    }

    func like(_ body: ForumTargetBody) async throws -> ForumLikeResult {
        likes.append(body)
        if let failure { throw failure }
        return likeResult
    }

    func unlike(_ body: ForumTargetBody) async throws -> ForumLikeResult {
        likes.append(body)
        unlikeCount += 1
        if let failure { throw failure }
        return likeResult
    }

    func report(_ body: ForumReportBody) async throws -> ForumReportResult {
        reports.append(body)
        if let failure { throw failure }
        return ForumReportResult(status: "open")
    }

    func follow(topicId: String) async throws -> ForumFollowResult {
        if let failure { throw failure }
        return ForumFollowResult(following: true)
    }

    func unfollow(topicId: String) async throws -> ForumFollowResult {
        if let failure { throw failure }
        return ForumFollowResult(following: false)
    }
    func profile() async throws -> ForumSelf { ForumSelf(nickname: nil) }

    func ownPosts() async throws -> ForumSelf {
        mine
    }

    func saveNickname(_ body: ForumNicknameBody) async throws -> ForumSelf {
        nicknames.append(body.nickname)
        if let failure { throw failure }
        return ForumSelf(nickname: body.nickname)
    }

    var summary = ForumActivitySummary(nickname: "Defne", topicCount: 1, replyCount: 2, unreadReplyCount: 1)
    var direct = ForumReplyPage(items: [], page: 1, hasMore: false)

    func activitySummary() async throws -> ForumActivitySummary { summary }
    func myTopics(page: Int) async throws -> ForumTopicPage { ForumTopicPage(items: [sampleTopic()], page: page, hasMore: false) }
    func myComments(page: Int) async throws -> ForumReplyPage { ForumReplyPage(items: [createdReply], page: page, hasMore: false) }
    func directReplies(page: Int) async throws -> ForumReplyPage { direct }
    func myFollowing(page: Int) async throws -> ForumTopicPage { ForumTopicPage(items: [], page: page, hasMore: false) }
}

@MainActor
final class ProfileActivityModelTests: XCTestCase {
    func testGuestSkipsPrivateActivityAndMemberSeesOwnCounts() async {
        let repository = FakeCommunityRepository()
        let model = ProfileActivityModel(community: repository)
        await model.open(guest: true, userId: "guest")
        XCTAssertTrue(model.guest)
        XCTAssertFalse(model.ready)
        XCTAssertEqual(model.topicCount, 0)

        await model.open(guest: false, userId: "member")
        XCTAssertEqual(model.nickname, "Defne")
        XCTAssertEqual(model.topicCount, 1)
        XCTAssertEqual(model.replyCount, 2)
        XCTAssertEqual(model.unreadReplyCount, 1)
        XCTAssertTrue(model.replies.isEmpty)

        await model.select(.topics)
        XCTAssertEqual(model.topics.map(\.id), ["t1"])
        await model.select(.comments)
        XCTAssertEqual(model.comments.map(\.id), ["r1"])
    }
}

private final class CommunityPause: @unchecked Sendable {
    private let lock = NSLock()
    private var waiters: [CheckedContinuation<Void, Never>] = []

    func wait() async {
        await withCheckedContinuation { continuation in
            lock.lock()
            waiters.append(continuation)
            lock.unlock()
        }
    }

    func resume() {
        lock.lock()
        let next = waiters.isEmpty ? nil : waiters.removeFirst()
        lock.unlock()
        next?.resume()
    }
}

private final class CommunityTransport: HTTPTransport, @unchecked Sendable {
    var calls: [String] = []
    var bodies: [String: String] = [:]
    var handlers: [String: (Data, Int)] = [:]

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let path = request.url?.path ?? ""
        let query = request.url?.query.map { "?\($0)" } ?? ""
        let key = (request.httpMethod ?? "GET") + " " + path + query
        calls.append(key)
        if let body = request.httpBody {
            bodies[key] = String(data: body, encoding: .utf8)
        }
        let (data, status) = handlers[key] ?? (Data(), 404)
        let response = HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!
        return (data, response)
    }
}
