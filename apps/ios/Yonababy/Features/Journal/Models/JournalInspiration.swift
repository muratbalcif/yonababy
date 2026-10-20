import Foundation

enum JournalInspirationCategory: String, CaseIterable, Identifiable {
    case letter, feelings, photo
    var id: String { rawValue }

    var title: String {
        switch self {
        case .letter: return "Bebeğime not"
        case .feelings: return "Bugünkü duygularım"
        case .photo: return "Fotoğrafın hikâyesi"
        }
    }
}

enum JournalInspiration {
    static func suggestion(_ category: JournalInspirationCategory, index: Int) -> String {
        let starters = suggestions(category)
        return starters[max(0, index) % starters.count]
    }

    // Keep every character in the draft. The API counts UTF-16 code units.
    static func append(to body: String, suggestion: String) -> String? {
        guard !suggestion.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return nil }
        let combined = body.isEmpty ? suggestion : body + "\n\n" + suggestion
        return combined.utf16.count <= 4000 ? combined : nil
    }

    private static func suggestions(_ category: JournalInspirationCategory) -> [String] {
        switch category {
        case .letter: return [
            "Bugün sana anlatmak istediğim…",
            "Seni düşününce aklıma gelen ilk şey…",
            "Bir gün bu satırları okuduğunda bilmeni istediğim…",
            "Seninle paylaşmayı hayal ettiğim küçük bir an…",
            "Sana kendimle ilgili anlatmak istediğim…",
            "Birlikte keşfetmek istediğim yer…",
            "Sana söylemek istediğim birkaç kelime…",
            "Bugünden geleceğe sana bırakmak istediğim not…",
            "Sana tanıtmak istediğim bir insan…",
            "Bir gün birlikte dinlemek istediğim şarkı…",
            "Sana aktarmak istediğim bir aile hikâyesi…",
            "Senin için saklamak istediğim küçük bir hatıra…",
            "Sana anlatmak istediğim bir çocukluk anım…",
            "Seni beklerken kendimle ilgili fark ettiğim…",
            "Bu mektuba bugün eklemek istediğim son cümle…",
        ]
        case .feelings: return [
            "Bugün kendimi … hissediyorum. Bunun hakkında yazmak istediğim…",
            "Bugün aklımda en çok yer eden düşünce…",
            "Şu anda ihtiyaç duyduğum şey…",
            "Bugünü tek kelimeyle anlatacak olsam…",
            "Kendime bugün söylemek istediğim…",
            "İçimden geçenleri yargılamadan yazacak olsam…",
            "Bugün bana iyi gelen ya da gelmesini istediğim şey…",
            "Bugünün en çok hatırlamak istediğim ayrıntısı…",
            "Şu sıralar beni düşündüren konu…",
            "Bugün kendime ayırmak istediğim küçük alan…",
            "Birinden duymaya ihtiyaç duyduğum cümle…",
            "Bugün içimde bir arada duran duygular…",
            "Kendime karşı daha anlayışlı olabilmek için…",
            "Bugünden geriye bir düşünce bırakacak olsam…",
            "Şu an anlatmakta zorlandığım ama yazmak istediğim…",
        ]
        case .photo: return [
            "Bu fotoğrafı anılarıma eklemek istememin nedeni…",
            "Bu kareye baktığımda aklıma gelen…",
            "Fotoğrafta görünmeyen ama hatırlamak istediğim ayrıntı…",
            "Bu fotoğrafa bir başlık koyacak olsam…",
            "Bu karenin bende uyandırdığı duygu…",
            "Yıllar sonra bu fotoğrafa bakınca hatırlamak istediğim…",
            "Bu fotoğrafın hikâyesine nereden başlasam…",
            "Bu kareyle birlikte saklamak istediğim birkaç kelime…",
            "Bu görüntünün benim için anlamı…",
            "Bu fotoğrafta dikkatimi en çok çeken ayrıntı…",
            "Bu kareyi bebeğime anlatacak olsam…",
            "Bu fotoğrafın yanına not düşmek istediğim…",
            "Bu anı hatırlatacak bir renk, ses ya da koku…",
            "Bu kare bana … düşündürüyor.",
            "Bu fotoğrafın hikâyesini kendi kelimelerimle anlatırsam…",
        ]
        }
    }
}
