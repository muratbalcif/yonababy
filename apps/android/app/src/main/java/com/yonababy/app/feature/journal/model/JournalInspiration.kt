package com.yonababy.app.feature.journal.model

enum class JournalInspirationCategory { LETTER, FEELINGS, PHOTO }

object JournalInspiration {
    fun suggestion(category: JournalInspirationCategory, index: Int): String {
        val starters = suggestions(category)
        return starters[index.coerceAtLeast(0) % starters.size]
    }

    // Keep every character in the draft. String.length matches the API UTF-16 limit.
    fun append(body: String, suggestion: String): String? {
        if (suggestion.isBlank()) return null
        val combined = if (body.isEmpty()) suggestion else body + "\n\n" + suggestion
        return combined.takeIf { it.length <= 4000 }
    }

    private fun suggestions(category: JournalInspirationCategory): List<String> = when (category) {
        JournalInspirationCategory.LETTER -> listOf(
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
        )
        JournalInspirationCategory.FEELINGS -> listOf(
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
        )
        JournalInspirationCategory.PHOTO -> listOf(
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
        )
    }
}
