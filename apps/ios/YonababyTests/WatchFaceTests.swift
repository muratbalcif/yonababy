import XCTest
@testable import Yonababy

final class WatchFaceTests: XCTestCase {
    func testSuccessKeepsServerWeekDayAndRemainingDays() {
        let face = sample(userId: "u1", week: 20, day: 3, daysRemaining: 140)
        let disk = WatchFaceRules.receive(current: nil, envelope: WatchEnvelope(userId: "u1", face: face))
        XCTAssertEqual(disk.face?.week, 20)
        XCTAssertEqual(disk.face?.day, 3)
        XCTAssertEqual(WatchFaceRules.remainingLine(disk.face?.daysRemaining), "Doğuma 140 gün kaldı")
        XCTAssertFalse(disk.failed)
    }

    func testEmptyPregnancyShowsNoCountdown() {
        let face = sample(userId: "u1", week: nil, day: nil, daysRemaining: nil)
        let disk = WatchFaceRules.receive(current: nil, envelope: WatchEnvelope(userId: "u1", face: face))
        XCTAssertNil(disk.face?.week)
        XCTAssertNil(WatchFaceRules.remainingLine(disk.face?.daysRemaining))
    }

    func testFailedSyncKeepsThePreviousSnapshotAndTime() {
        let current = sample(userId: "u1", syncedAt: "2026-10-10T10:00:00Z")
        let disk = WatchFaceRules.receive(current: current, envelope: WatchEnvelope(failed: true, userId: "u1"))
        XCTAssertEqual(disk.face?.syncedAt, "2026-10-10T10:00:00Z")
        XCTAssertEqual(disk.face?.week, 20)
        XCTAssertTrue(disk.failed)
    }

    func testUserChangeDropsThePreviousPregnancy() {
        let current = sample(userId: "u1", week: 12)
        let failed = WatchFaceRules.receive(current: current, envelope: WatchEnvelope(failed: true, userId: "u2"))
        XCTAssertEqual(failed.face?.userId, "u1")
        XCTAssertEqual(failed.face?.week, 12)
        XCTAssertTrue(failed.failed)
        let replacement = WatchFaceRules.receive(current: current, envelope: WatchEnvelope(userId: "u2", face: sample(userId: "u2", week: 8)))
        XCTAssertEqual(replacement.face?.userId, "u2")
        XCTAssertEqual(replacement.face?.week, 8)
    }

    func testClearRemovesTheFace() {
        let disk = WatchFaceRules.receive(current: sample(userId: "u1"), envelope: WatchEnvelope(clear: true))
        XCTAssertNil(disk.face)
        XCTAssertFalse(disk.failed)
    }

    func testLongDevelopmentIsClippedAndPayloadHasNoToken() {
        let clipped = WatchFaceRules.clip(String(repeating: "a", count: 500), limit: WatchFaceRules.developmentLimit)
        XCTAssertEqual(clipped.count, 400)
        XCTAssertTrue(clipped.hasSuffix("…"))
        let payload = WatchEnvelope(userId: "u1", face: sample(userId: "u1")).plist()
        let data = try? JSONSerialization.data(withJSONObject: payload)
        let raw = data.flatMap { String(data: $0, encoding: .utf8) } ?? ""
        XCTAssertFalse(raw.contains("accessToken"))
        XCTAssertFalse(raw.contains("refreshToken"))
        XCTAssertFalse(raw.contains("password"))
        let parsed = WatchEnvelope.parse(payload)
        XCTAssertEqual(parsed.face?.week, 20)
        XCTAssertEqual(parsed.face?.daysRemaining, 140)
    }

    func testGuestSnapshotIsKept() {
        let disk = WatchFaceRules.receive(current: nil, envelope: WatchEnvelope(userId: "g1", face: sample(userId: "g1", status: "guest")))
        XCTAssertEqual(disk.face?.accountStatus, "guest")
        XCTAssertEqual(disk.face?.week, 20)
    }

    func testPhonePublishUsesBoardFieldsWithoutCountingDays() {
        let board = HomeBoard(
            week: 18,
            day: 4,
            dueDate: "2027-03-01",
            daysRemaining: 90,
            development: String(repeating: "b", count: 450),
            dailyTitle: "Bugün",
            dailySummary: "Kısa bakım",
            intentionTitle: "Niyet"
        )
        let face = WatchSnapshot.make(userId: "u1", status: "guest", board: board, now: Date(timeIntervalSince1970: 1_760_100_000))
        XCTAssertEqual(face.week, 18)
        XCTAssertEqual(face.day, 4)
        XCTAssertEqual(face.daysRemaining, 90)
        XCTAssertEqual(face.weekLine, "18. hafta, 4. gün")
        XCTAssertEqual(face.dueLine, "Tahmini doğum 1 Mart 2027")
        XCTAssertEqual(face.development.count, 400)
        XCTAssertEqual(face.accountStatus, "guest")
        XCTAssertFalse(face.syncedAt.isEmpty)
    }

    func testSummaryUsesServerWeekAndTheSharedScale() {
        let summary = watchSummary(sample(userId: "u1", week: 24, day: 3, daysRemaining: 122))
        XCTAssertEqual(summary.kind, .pregnant)
        XCTAssertEqual(summary.weekTitle, "24. Hafta")
        XCTAssertEqual(summary.detail, "24 hafta 3 gün")
        XCTAssertEqual(summary.progressPercent, 61)
        XCTAssertEqual(summary.mark, "24+3")
        XCTAssertEqual(summary.remaining, "Doğuma 122 gün kaldı")
        XCTAssertNil(summary.length)
        XCTAssertNil(summary.weight)
    }

    func testSyncedSizeIsShownAndAMissingSizeStaysBlank() {
        var measured = sample(userId: "u1")
        measured.length = "16,5 cm"
        measured.weight = "300 g"
        let summary = watchSummary(measured)
        XCTAssertEqual(summary.length, "16,5 cm")
        XCTAssertEqual(summary.weight, "300 g")
        var raw = measured.plist()
        raw.removeValue(forKey: "weight")
        let decoded = WatchFace.parse(raw)
        XCTAssertEqual(decoded?.length, "16,5 cm")
        XCTAssertNil(decoded?.weight)
        let board = HomeBoard(week: 8, day: 2, daysRemaining: 200, development: "Not", dailyTitle: "Bugün", dailySummary: "", intentionTitle: "Niyet", weekPage: WeekPayload(week: 8, currentWeek: 8, timing: "current", content: nil, size: WeekSize(comparisonName: "Limon", length: WeekLength(value: 6.5, unit: "cm", measurementType: "crown_rump"), weight: nil)))
        let face = WatchSnapshot.make(userId: "u1", status: "registered", board: board)
        XCTAssertEqual(face.length, "6,5 cm")
        XCTAssertNil(face.weight)
        XCTAssertEqual(face.week, 8)
        XCTAssertEqual(face.daysRemaining, 200)
        let verse = SpiritCard(id: "v", title: "Ayet", summary: "", body: "", type: "ayet", quranVerse: SpiritVerseCard(translationText: "Meal"))
        let journey = JourneyPage(date: "2026-10-12", intention: SpiritCard(id: "i", title: "Niyet", summary: "Sabır"), reading: verse)
        var withSpirit = board
        withSpirit.journey = journey
        let synced = WatchSnapshot.make(userId: "u1", status: "registered", board: withSpirit)
        XCTAssertEqual(synced.spiritDay, "2026-10-12")
        XCTAssertEqual(synced.intention, "Niyet. Sabır")
        XCTAssertEqual(synced.verse, "Ayet. Meal")
        let marked = SpiritCard(id: "v2", title: "Hadis", summary: nil, body: #"Metin quran sura="24" ["aya_start"="15" aya_end="15"] bitti."#, type: "hadis")
        XCTAssertEqual(watchSpiritCard(marked), "Hadis. Metin bitti.")
        XCTAssertFalse(watchSpiritCard(marked).contains("aya_start"))
        XCTAssertEqual(synced.intentionId, "i")
        var stepped = withSpirit
        var page = stepped.journey
        page?.babyPrompt = SpiritCard(id: "s1", title: "Küçük Adım", summary: nil, body: "Bir cümle", type: nil, arabicText: nil, quranVerse: nil)
        stepped.journey = page
        let withStep = WatchSnapshot.make(userId: "u1", status: "registered", board: stepped)
        XCTAssertEqual(withStep.step, "Küçük Adım. Bir cümle")
        XCTAssertEqual(withStep.stepId, "s1")
        var today = withStep
        today.spiritDay = WatchFaceRules.istanbulDay(now: Date())
        let lines = WatchFaceRules.spiritLines(today)
        XCTAssertEqual(lines.map(\.title), ["Niyet", "Ayet", "Küçük Adım"])
        today.spiritDay = "2000-01-01"
        XCTAssertTrue(WatchFaceRules.spiritLines(today).isEmpty)
        withSpirit.spiritEnabled = false
        XCTAssertEqual(WatchSnapshot.make(userId: "u1", status: "registered", board: withSpirit).spiritDay, "")
    }

    func testBornAndMissingDateAreDifferentStates() {
        var born = sample(userId: "u1", week: 40, day: 1)
        born.pregnancyStatus = "born"
        let bornSummary = watchSummary(born)
        XCTAssertEqual(bornSummary.kind, .born)
        XCTAssertNil(bornSummary.weekNumber)
        XCTAssertNil(bornSummary.daysRemaining)
        XCTAssertNil(watchSummary(sample(userId: "u1", week: nil, day: nil, daysRemaining: nil)).weekNumber)
        XCTAssertNil(watchSummary(nil).weekNumber)
        let overdue = watchSummary(sample(userId: "u1", week: 41, day: 6, daysRemaining: -13))
        XCTAssertEqual(overdue.progressPercent, 100)
        XCTAssertEqual(overdue.remaining, "Tahmini doğum tarihi geçti")
        XCTAssertEqual(overdue.daysRemaining, -13)
    }

    func testSameStoryIgnoresOnlyTheSyncStamp() {
        let first = sample(userId: "u1")
        var stamped = first
        stamped.syncedAt = "later"
        stamped.syncedLabel = "Son güncelleme 11 Eki 09:00"
        XCTAssertTrue(WatchFaceRules.sameStory(first, stamped))
        var changed = first
        changed.week = 21
        XCTAssertFalse(WatchFaceRules.sameStory(first, changed))
    }

    func testPayloadWithoutPregnancyStatusStillDecodes() {
        var raw = sample(userId: "u1").plist()
        raw.removeValue(forKey: "pregnancyStatus")
        let decoded = WatchFace.parse(raw)
        XCTAssertNil(decoded?.pregnancyStatus)
        XCTAssertEqual(decoded?.week, 20)
    }

    func testDhikrReplayDoesNotDoubleCount() {
        let phone = DhikrClock(userId: "u", sessionId: "1", name: "Subhanallah", target: 33, haptic: true, slots: ["phone": 2], updatedAt: 10)
        let watch = DhikrClock(userId: "u", sessionId: "1", name: "Subhanallah", target: 33, haptic: true, slots: ["watch": 3], updatedAt: 12)
        let once = DhikrClockRules.accept(local: phone, remote: watch)
        let twice = DhikrClockRules.accept(local: once, remote: watch)
        XCTAssertEqual(once?.count, 5)
        XCTAssertEqual(twice?.count, 5)
        XCTAssertEqual(once?.slots["phone"], 2)
        XCTAssertEqual(once?.slots["watch"], 3)
    }

    private func sample(
        userId: String,
        status: String = "registered",
        week: Int? = 20,
        day: Int? = 3,
        daysRemaining: Int? = 140,
        syncedAt: String = "2026-10-10T10:00:00Z"
    ) -> WatchFace {
        WatchFace(
            userId: userId,
            accountStatus: status,
            week: week,
            day: day,
            weekLine: week.flatMap { week in day.map { "\(week). hafta, \($0). gün" } },
            dueLine: "Tahmini doğum 1 Mart 2027",
            daysRemaining: daysRemaining,
            development: "",
            developmentMissing: true,
            dailyTitle: "",
            dailySummary: "",
            dailyMissing: true,
            syncedAt: syncedAt,
            syncedLabel: "Son güncelleme 10 Eki 13:00"
        )
    }
}
