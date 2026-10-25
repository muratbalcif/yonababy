import Foundation

enum SettingsCatalog {
    static let menu = [
        "Hesap ve güvenlik",
        "Bildirimler",
        "Uygulama tercihleri",
        "Gizlilik",
        "Yardım ve destek",
        "Hakkında",
    ]

    static let guestAccount = "Misafir oturumu açık. E-posta, parola, Google veya Apple kaydı bu oturumda yok."
    static let missingEmail = "E-posta kayıtlı değil"
    static let googleLinked = "Google ile giriş bu hesapta kayıtlı. Ayırma işlemi yok."
    static let noPassword = "Bu hesapta parola yok."
    static let passwordUpdated = "Parola güncellendi. Bu cihazdaki oturum yenilendi."
    static let googleLinkedNotice = "Google hesabı bağlandı."
    static let accountsNotMerged = "Hesaplar birleştirilmedi."
    static let preferenceIntro = "Uygulama dili Türkçedir. Aydınlık tema kullanılır. Ayrı dil veya tema seçeneği yoktur."
    static let privacyIntro = "Hesap silme bir taleptir; hesap bu ekrandan silinmez."
    static let privacyPolicy = "Gizlilik politikası"
    static let privacyPolicyURL = "https://yonababy.com/gizlilik-politikasi"
    static let adPrivacy = "Reklam gizlilik seçenekleri"
    static let supportIntro = "yonababy kullanımı ve gebelik yolculuğunla ilgili sık sorulan soruların cevapları."
    static let aboutName = "yonababy"
    static let aboutDisclaimer = "Sağlık hizmeti veya dinî otorite değildir."
    static let noticeIntro = "Uygulama izni ile kayıtlı tercih ayrıdır. Sessiz saat 22:00–08:00 arasındadır."
    static let noticeSafety = "Güvenlik ve hesap bildirimleri açık kalır."
    static let dailyReadings = "Günlük içerikler"
    static let saveNoticeTime = "Bildirim saatini kaydet"
    static let categoryNote = "Kategorilerin hepsi kapalı olsa da genel karşılama ana sayfada kalır."
    static let inbox = "Gelen bildirimler"
    static let otherSessions = "Diğer cihazlardaki oturumlar kapanır. Bu cihazdaki oturum yenilenir."
    static let resetReply = "İstek, kayıtlı adres için aynı genel yanıtı verir. E-posta göndericisi yoksa bağlantı iletilmez."

    static let preferences = [
        ("growth", "Gelişim"),
        ("spirit", "Manevi içerik"),
        ("care", "Bakım"),
        ("journal", "Anı defteri"),
    ]

    static let dailyCategories = [
        ("message", "Günün mesajı"),
        ("growth", "Gebelik ve bebek gelişimi"),
        ("advice", "Anne adayına öneriler"),
        ("care", "Beslenme ve sağlıklı yaşam"),
        ("spirit", "Manevi içerikler"),
        ("motivation", "Günlük motivasyon"),
        ("rest", "Kendine zaman"),
        ("caution", "Dikkat edilmesi gerekenler"),
    ]

    static let noticeTypes = [
        ("push", "Bildirimler"),
        ("WEEKLY_PREGNANCY", "Haftalık gebelik"),
        ("SPIRITUAL", "Manevi yolculuk"),
        ("CARE", "Bakım"),
        ("FORUM_REPLY", "Forum cevapları"),
        ("FORUM_MENTION", "Bahsetmeler"),
        ("FORUM_FOLLOWING", "Takip edilen konular"),
        ("FORUM_LIKE", "Beğeniler"),
        ("SUBSCRIPTION", "Abonelik"),
        ("SYSTEM", "Sistem"),
        ("SPOUSE_INVITE_REMINDER", "Eş hatırlatması"),
    ]

    static let questions: [(String, String)] = [
        ("Gebelik haftam nasıl hesaplanıyor?", "Gebelik haftası, uygulamaya girdiğin gebelik tarihine göre hesaplanır. Hafta ve gün bilgisi ana ekranda ve profilindeki gebelik kartında gösterilir."),
        ("Tahmini doğum tarihi nasıl belirleniyor?", "Tahmini doğum tarihi, gebelik bilgilerindeki tarihten hesaplanır ve profilindeki gebelik yolculuğu kartında gösterilir."),
        ("Misafir olarak uygulamayı kullanabilir miyim?", "Evet. Hesap oluşturmadan misafir olarak devam edebilir ve temel gebelik deneyimini kullanabilirsin. Daha sonra hesap oluşturabilirsin."),
        ("Gebelik bilgilerimi değiştirebilir miyim?", "Evet. Profil ekranındaki Gebelik bilgileri bölümünden mevcut gebelik bilgilerini düzenleyebilirsin."),
        ("İçerik tercihlerini değiştirebilir miyim?", "Evet. Ayarlar > Uygulama tercihleri bölümünden gelişim, manevi içerik, bakım ve anı defteri tercihlerini değiştirebilirsin."),
        ("Manevi içerikleri kapatabilir miyim?", "Evet. Uygulama tercihleri bölümündeki Manevi içerik seçeneğini kapatarak bu içerikleri kişiselleştirebilirsin."),
        ("Eşimi nasıl davet ederim?", "Profil ekranındaki Eşini davet et alanından eş paylaşımı akışına ulaşabilirsin. Bu özellik yalnızca eş paylaşımı için tasarlanmıştır."),
        ("Hesabımı nasıl silebilirim?", "Ayarlar > Hesap ve güvenlik bölümündeki Hesap silme talebi üzerinden silme talebi oluşturabilirsin. Hesap bu ekrandan doğrudan silinmez."),
        ("Bildirimleri kapatabilir miyim?", "Evet. Ayarlar > Bildirimler bölümünden günlük içerik bildirimini kapatabilir veya bildirim saatini değiştirebilirsin."),
        ("yonababy tıbbi danışmanlık verir mi?", "Hayır. yonababy bir sağlık hizmeti veya dinî otorite değildir. Uygulamadaki bilgiler profesyonel sağlık hizmetinin yerine geçmez."),
    ]

    static func verification(_ verified: Bool?) -> String? {
        switch verified {
        case true: "E-posta doğrulandı."
        case false: "E-posta doğrulama adımı bu sürümde yok. Adres değiştirilmez."
        case nil: nil
        }
    }

    static func versionLine(_ version: String) -> String {
        let trimmed = version.trimmingCharacters(in: .whitespacesAndNewlines)
        return "Sürüm \(trimmed.isEmpty ? "—" : trimmed)"
    }

    static func inboxTitle(unread: Int) -> String {
        unread > 0 ? "\(inbox) (\(unread))" : inbox
    }

    static func passwordChangeError(current: String, next: String, again: String) -> String? {
        if current.isEmpty { return "Mevcut parolayı yaz." }
        let strong = (12...128).contains(next.count) && next.contains(where: \.isLetter) && next.contains(where: \.isNumber)
        if !strong { return "Parola en az 12 karakter olmalı ve harf ile rakam içermelidir." }
        if next != again { return "Yeni parolalar aynı değil." }
        if next == current { return "Yeni parola mevcut paroladan farklı olmalı." }
        return nil
    }

    static func httpsPolicyURL(_ raw: String) -> URL? {
        let value = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard value.hasPrefix("https://"), let url = URL(string: value) else { return nil }
        return url
    }
}
