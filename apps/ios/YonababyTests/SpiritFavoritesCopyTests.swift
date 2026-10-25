import XCTest
@testable import Yonababy

final class SpiritFavoritesCopyTests: XCTestCase {
    func testVisibleListFollowsTheFilterWithoutDroppingOtherRows() {
        let items = [
            card("1", "dua", "Dua", "Dua metni"),
            card("2", "ayet", "Ayet", "Meal"),
            card("3", "editorial", "Yazı", "Yazı metni"),
            card("4", "zikir", "Zikir", "Sübhanallah"),
        ]
        XCTAssertEqual(SpiritFavoritesCopy.visible(items, filter: "Tümü").map(\.id), ["1", "2", "3", "4"])
        XCTAssertEqual(SpiritFavoritesCopy.visible(items, filter: "Ayetler").map(\.id), ["2"])
        XCTAssertEqual(SpiritFavoritesCopy.visible(items, filter: "Yazılar").map(\.id), ["3"])
        XCTAssertTrue(SpiritFavoritesCopy.visible(items, filter: "zikir").allSatisfy { $0.type == "zikir" })
    }

    func testEmptyCopyFollowsTheSelectedKind() {
        XCTAssertEqual(SpiritFavoritesCopy.emptyTitle(""), "Henüz kaydettiğin bir içerik yok")
        XCTAssertEqual(SpiritFavoritesCopy.emptyBody("Tümü"), "Beğendiğin içerikleri kalp simgesine dokunarak buraya ekleyebilirsin.")
        XCTAssertEqual(SpiritFavoritesCopy.emptyTitle("Dualar"), "Henüz kaydettiğin bir dua yok")
        XCTAssertEqual(SpiritFavoritesCopy.emptyTitle("ayet"), "Henüz kaydettiğin bir ayet yok")
        XCTAssertEqual(SpiritFavoritesCopy.emptyTitle("editorial"), "Henüz kaydettiğin bir yazı yok")
        XCTAssertEqual(SpiritFavoritesCopy.emptyTitle("Zikirler"), "Henüz kaydettiğin bir zikir yok")
    }

    func testPreviewKeepsTheTextAndDropsCitationMarks() {
        var verse = card("2", "ayet", "Nur", "Gövde")
        verse.quranVerse = SpiritVerseCard(arabicText: "بِسْمِ", translationText: #"Meal quran sura="24" ["aya_start"="15" aya_end="15"]"#, chapterName: "Nur", verseNumber: 15)
        XCTAssertEqual(SpiritFavoritesCopy.preview(verse), "Meal")
        XCTAssertEqual(SpiritFavoritesCopy.kind("hadis"), "Hadis")
        XCTAssertEqual(SpiritFavoritesCopy.preview(card("1", "dua", "Sabah", "Allah'ın rahmeti geniştir.")), "Allah'ın rahmeti geniştir.")
    }

    private func card(_ id: String, _ type: String, _ title: String, _ body: String) -> SpiritCard {
        SpiritCard(id: id, title: title, summary: nil, body: body, type: type, arabicText: nil, quranVerse: nil)
    }
}
