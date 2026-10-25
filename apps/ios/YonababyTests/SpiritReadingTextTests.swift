import XCTest
@testable import Yonababy

final class SpiritReadingTextTests: XCTestCase {
    func testPlainKeepsArabicDiacriticsAndTurkish() {
        let arabic = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        let turkish = "Allah'ın elçisi şöyle buyurdu: Rahmet geniştir."
        XCTAssertEqual(SpiritReadingText.plain(arabic), arabic)
        XCTAssertEqual(SpiritReadingText.plain(turkish), turkish)
        XCTAssertEqual(SpiritReadingText.plain("Sahih al-Bukhari"), "Sahih al-Bukhari")
        XCTAssertEqual(SpiritReadingText.plain("Bu hadis 15. sıradadır."), "Bu hadis 15. sıradadır.")
    }

    func testPlainRemovesQuranCitationMarkup() {
        let raw = """
        Sahih al-Bukhari
        بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ
        quran sura="24"
        ["aya_start"="15" aya_end="15"]
        Allah'ın rahmeti geniştir.
        """
        let cleaned = SpiritReadingText.plain(raw)
        XCTAssertFalse(cleaned.contains("quran"))
        XCTAssertFalse(cleaned.contains("sura"))
        XCTAssertFalse(cleaned.contains("aya_start"))
        XCTAssertFalse(cleaned.contains("aya_end"))
        XCTAssertTrue(cleaned.contains("Sahih al-Bukhari"))
        XCTAssertTrue(cleaned.contains("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"))
        XCTAssertTrue(cleaned.contains("Allah'ın rahmeti geniştir."))
    }

    func testPlainRemovesInlineCitationWithoutJoiningWords() {
        let raw = #"Metin quran sura="24" devam ["aya_start"="15" aya_end="15"] bitti."#
        XCTAssertEqual(SpiritReadingText.plain(raw), "Metin devam bitti.")
        let block = #"[quran sura="24" aya_start="15" aya_end="15"] Sahih al-Bukhari"#
        XCTAssertEqual(SpiritReadingText.plain(block), "Sahih al-Bukhari")
    }

    func testVerseCitationNamesTheSurahAndSkipsABareNumber() {
        XCTAssertEqual(SpiritReadingText.verseCitation(chapter: "Nur", verse: 15), "Nur Suresi, 15. ayet")
        XCTAssertEqual(SpiritReadingText.verseCitation(chapter: "Nur Suresi", verse: 15), "Nur Suresi, 15. ayet")
        XCTAssertNil(SpiritReadingText.verseCitation(chapter: nil, verse: 15))
        XCTAssertNil(SpiritReadingText.verseCitation(chapter: "  ", verse: 15))
        XCTAssertNil(SpiritReadingText.verseCitation(chapter: "Nur", verse: nil))
    }
}
