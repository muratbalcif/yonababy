# Veri Modeli

İlk analizde tanımlanan çekirdek varlıklar:

| Varlık | Önemli alanlar | Amaç |
|---|---|---|
| User | id, email, displayName, avatarUrl, status, createdAt, updatedAt | Hesap. E-posta misafir kayıtta boş kalabilir. Parola bu tabloda değildir |
| IdentityProviderAccount | id, userId, provider, providerSubject, passwordHash, emailVerified | E-posta/parola veya Google kimliği. Parola yalnızca hash olarak durur |
| RefreshSession | id, userId, tokenHash, expiresAt, revokedAt, replacedById | Yenileme oturumu. Düz metin refresh token saklanmaz |
| PasswordResetToken | id, userId, tokenHash, expiresAt, usedAt, createdAt | Parola sıfırlama. Düz metin token saklanmaz. API postası Cloudflare’a bağlıdır; varsayılan kapalıdır |
| AccountDeletionRequest | id, userId, status, requestedAt, completedAt, processedAt, processedBy, internalNote | Silme talebi. Durumlar pending, in_progress, completed, rejected, cancelled. internalNote kullanıcıya dönmez |
| Pregnancy | id, userId, dueDate, startDate, status, closedAt, babyName, setupCompletedAt, spouseReminderDueAt, spouseReminderStatus, spouseReminderSentAt, spouseReminderSkipReason, spouseReminderClaimedAt | Aktif veya kapatılmış gebelik. `closedAt` yalnız kapatılınca doludur. Kapanış nedeni yoktur. Kullanıcı başına tek aktif satır kısmi benzersiz indekstir. `babyName` seçilen isim metnidir; ayrı bebek varlığı yoktur. `setupCompletedAt` ilk kurulumda yazılır ve tarih güncellemesinde değişmez. Eş hatırlatması kullanıcı başına bir kezdir |
| BabyName | id, name, normalizedName, gender, origin, meaning, description, isActive, createdAt, updatedAt | İsim kataloğu. `normalizedName` tektir. Türkçe harfler İngilizceye katlanmaz. Anlam veya köken doğrulanmadıysa boş kalır. İçe aktarılan satır `isActive` false başlar |
| BabyNameTrait | id, key, name, description, createdAt, updatedAt | Karakter. `key` tektir |
| BabyNameTraitLink | babyNameId, traitId | İsim ve karakter. Bir isimde birden fazla karakter olabilir |
| BabyNameSource | id, babyNameId, sourceName, sourceUrl, sourceNameId, sourceMeaning, sourceOrigin, sourceGender, importedAt | Kaynak izi. Kullanıcıya kaynak sitesinin metni gösterilmez |
| BabyNameFavorite | userId, babyNameId | İsim favorisi. Misafir de sunucu kullanıcısıdır |
| UserPreference | userId, key, enabled, value | İçerik tercihi. `spiritTheme` anahtarının `value` alanı kategori kısa adıdır. Bildirim kaydı değildir |
| Content | id, title, body, type, status, version, week, summary, babyDevelopment, motherChanges, comparisonName, lengthValue, lengthUnit, lengthMeasurementType, weightValue, weightUnit, imageKey, reviewedAt, authorId, approvedById, publishedAt, updatedAt | Haftalık not `type = week_development`. Boyut `type = week_size`. Yeni ölçü sütunları null olabilir. Mevcut not satırları null kalır. Türüne göre zorunlu alan veritabanında değil, okuma sırasında doğrulanır |
| ContentSource | id, contentId, sourceType, reference, title, url, organization, publishedOn, accessedOn | Kaynak |
| StaffPermission | userId, permission | Doğrudan izin. Satır yoksa rol izni veya super-admin aranır |
| Role | key, name, system | Rol. `super-admin` sistem rolüdür ve izin satırı taşımaz |
| RolePermission | roleId, permission | Rolün izinleri |
| UserRole | userId, roleId, assignedBy, reason | Kullanıcıya atanmış rol |
| DailyContent | id, contentId, publishDate | Günlük içerik |
| JournalEntry | id, userId, title, body, entryDate, pregnancyWeek, pregnancyDay, mood, entryType, createdAt, updatedAt | Özel kayıt. Başlık boş olabilir. Hafta ve gün kayıt anının anlık görüntüsüdür. `entryType` günlük, mektup veya duygudur; eski türler durur. Fotoğraf gövdesi bu satırda durmaz |
| JournalMedia | id, entryId, storageKey, mimeType, sizeBytes, width, height, createdAt, updatedAt, deletedAt | Anıya bağlı özel medya. Dosya gövdesi tutulmaz. `storageKey` tektir. `deletedAt` doluysa listelenmez. Fotoğraf ve ultrason aynı 3 sınırına girer |
| JournalPhotoDay | userId, localDate, freeUsed | İstanbul gününde ücretsiz fotoğraf hakkı. Silinen fotoğraf hakkı geri vermez |
| JournalPhotoReward | id, userId, challengeId, transactionId, status, mediaId, createdAt, consumedAt | Doğrulanmış ödüllü reklam. `challengeId` ve `transactionId` tektir. Bir satır bir fotoğraftır |
| Favorite | id, userId, contentId | Favori ilişkisi. Misafir de sunucu kullanıcısıdır |
| SpiritTheme | id, slug, label, kind, active | Tematik kategori. Sonuç vaadi değildir |
| SpiritMeta | contentId, lineageId, arabicText, transliteration, mealSource, surahName, surahNumber, ayahNumber, weekStart, weekEnd, purpose, priority, publishDate, themeId, quranVerseId, createdAt | Ayet ve dua ayrıntısı. `purpose` günlük rolü tutar; boşsa türden türetilir. Sürüm `lineageId` ile bağlanır. `quranVerseId` isteğe bağlıdır |
| DailyIntention | id, title, text, publishDate, status, priority, source, createdById, updatedById, createdAt, updatedAt | Bugünün niyeti. `publishDate` boşsa genel havuz, doluysa yalnız o İstanbul günü. Aynı günde birden fazla kayıt olabilir. Eski `purpose=intention` satırları silinmez; kimlikleri bu tabloya kopyalanır |
| QuranVerse | id, verseKey, chapterNumber, verseNumber, chapterName, arabicText, translationText, translationId, translationName, source, sourceVersion, rawPayload | Quran Foundation eşitlemesinin uygulama kaydı. `verseKey` tektir. Mobil bu tabloyu doğrudan okumaz |
| SpiritDailyAssignment | id, userId, localDate, role, contentId | Kullanıcı, İstanbul günü ve rol benzersizdir. Günlük yazı atamasından ayrıdır |
| ContentView | userId, contentId, seenAt | Son 30 okuma |
| NotificationPreference | userId, type, enabled, time | Tür satırı. API bunu tek tercih cevabına katlar. Güvenlik ve hesap kapatılmaz. Kişisel hatırlatmadan ayrıdır |
| Notification | userId, deduplicationKey, type, referenceId, title, body, deepLink, isRead, source, createdById | Gelen kutusu. Aynı kullanıcı ve `deduplicationKey` bir kez yazılır. `deepLink` `nur://` ile başlar. `source` `SYSTEM`, `USER_EVENT` veya `ADMIN` olur. Zamanlama durumu teslim satırından ayrıdır |
| PushDevice | userId, token, installationId, platform, isActive | FCM cihazı. Jeton tektir. Aynı kurulum tek satırdır. Platform `ANDROID` veya `IOS` |
| NotificationDelivery | notificationId, deviceId, status, attemptCount, nextRetryAt, provider, providerMessageId, lastErrorCode | Cihaz başına FCM denemesi. `attemptCount` FCM çağrısı başlamadan artar. Varsayılan tavan 3’tür ve yönetimde 1–5 arasında değişir. Tavan dolunca geçici hata da kapanır. On dakikadır `SENDING` kalan kayıt sayacı artmadan `RETRYING` olur. `SENT` ve `FAILED` yeniden açılmaz. Kullanıcı veya yönetici türü kapatırsa yeniden deneme `FAILED` olur; ayrı `CANCELLED` durumu yoktur. Hata kullanıcı yanıtına çıkmaz |
| NotificationSystemConfig | pushEnabled, retryEnabled, maxAttempts, retry gecikmeleri, sessiz saat, spouseInviteDelayHours | Tek satır. Firebase hata sınıfı burada tutulmaz. Eş hatırlatma gecikmesi 1–168 saattir; varsayılan 24 |
| AdPlacementConfig | reklam anahtarı, geçiş ve ödüllü sıklık, yerel konum, forum banner, oturum zaman aşımı | Tek `default` satırı. Premium, yaş ve onay burada tutulmaz |
| AdminNotificationSend | actorId, idempotencyKey, result | Aynı yönetici ve anahtar ikinci bildirimi yazmaz. Jeton tutulmaz |
| NotificationTypeConfig | type, enabled | Yönetici tür anahtarı. Satır yoksa tür açıktır. Kullanıcı tercihi ayrıdır |
| NotificationSchedule | time, type, title, body, enabled, priority | Gün içi program. Saat `HH:mm` ve `Europe/Istanbul`. Aynı saat ve tür tektir. Kullanıcıya özel saat yoktur |
| NotificationEvent | notificationId, name | created, sent, failed, opened |
| Reminder | id, userId, title, description, type, time, recurrenceType, recurrenceDays, onceDate, startDate, endDate, isEnabled, createdAt, updatedAt | Kişisel hatırlatma. Alarm kimliği bu tabloda yoktur |
| HospitalBagCategory | id, code, nameTr, nameEn, descriptionTr, descriptionEn, icon, sortOrder, isActive | Hazır doğum çantası kategorisi. Kod tektir |
| HospitalBagItem | id, categoryId, code, nameTr, nameEn, quantity, unit, priority, sortOrder, isActive | Hazır ürün. Miktar öneridir, tıbbi zorunluluk değildir. Kod tektir |
| UserHospitalBagItem | id, userId, pregnancyId, templateItemId, categoryId, customName, customQuantity, status, note, removed | Kullanıcının hazırlık kaydı. Aynı gebelikte aynı hazır ürün bir kez durur. Özel üründe ad zorunludur. Başka gebeliğin satırı sıfırlanmaz |
| PrenatalTestDefinition | id, code, titleTr, titleEn, descriptionTr, descriptionEn, startDay, endDay, category, testKind, recommendationType, screeningGroup, sourceName, sourceUrl, guidelineVersion, isActive, sortOrder | Katalog tanımı. Aralık gebelik günüdür. Kod tektir |
| UserPrenatalTest | id, userId, pregnancyId, definitionId, customTitle, status, appointmentAt, completedAt, doctorName, hospitalName, notes, reminderEnabled, reminderAt, reminderSentAt | Kişisel plan. Gebelik tarihi değişince satır yeniden yazılmaz. Aynı gebelikte aynı tanım bir kez durur |
| PrenatalTestAttachment | id, userTestId, storageKey, originalFileName, mimeType, size, createdAt | Sonuç belgesi. Gövde veritabanında durmaz. Herkese açık adres yoktur |
| BlogCategory | id, slug, titleTr, titleEn, description, sortOrder, isActive | Gebelik Rehberi kategorisi. Slug tektir |
| BlogArticle | id, slug, categoryId, titleTr, summaryTr, bodyTr, coverImageKey, minPregnancyDay, maxPregnancyDay, readingMinutes, status, publishedAt, reviewedAt, reviewedById, authorId, version, sortOrder | Taslak mobil listeye girmez. İngilizce gövde yoktur. Slug tektir |
| BlogArticleSource | id, articleId, sourceTitle, publisher, sourceUrl, publicationYear, publicationNumber, sourcePageStart, sourcePageEnd, verifiedAt | Sayfa aralığı zorunludur |
| BlogArticleRevision | id, articleId, version, bodyTr, summaryTr | Kayıt önceki gövdeyi tutar. Seed mevcut slug’ı yeniden yazmaz |
| BlogBookmark | userId, articleId | Yayımlanmış yazı kaydı. Kullanıcı sağlık verisi taşımaz |
| HospitalBagTemplate | id, code, titleTr, titleEn, descriptionTr, descriptionEn, sortOrder, isActive | Hazır liste paketi. Kod tektir. Kullanıcı satırını silmez |
| HospitalBagTemplateItem | id, templateId, itemId, sortOrder | Paketteki hazır ürün. Aynı pakette aynı ürün bir kez durur |
| HospitalBagGuide | id, code, titleTr, titleEn, bodyTr, bodyEn, sortOrder, isActive | Doğum çantası önerisi. Tıbbi zorunluluk değildir |
| CoupleSharing | id, ownerUserId, partnerUserId, pregnancyId, status, createdAt, updatedAt, endedAt | Tek açık paylaşım. `pending` veya `active` gebelik başına bir satır |
| CoupleInvitation | id, sharingId, invitedEmail, tokenHash, message, status, expiresAt, acceptedAt, createdAt, revokedAt | Ham token saklanmaz |
| CoupleMemory | id, sharingId, createdByUserId, title, body, memoryDate, createdAt, updatedAt | Ortak anı. Sahibin kişisel anısından ayrıdır |
| CoupleReminder | id, sharingId, createdByUserId, title, description, time, recurrenceType, recurrenceDays, onceDate, isEnabled, createdAt, updatedAt | Ortak hatırlatma. Kişisel hatırlatmadan ayrıdır |
| ForumCategory | id, slug, name, description, sortOrder, active | Pasife alınır, silinmez |
| ForumQuestionTemplate | id, categoryId, question, description, sortOrder, isActive, isFeatured, createdAt, updatedAt | Hazır soru. Forum konusu değildir. Silme `isActive=false` yapar |
| ForumDailyQuestion | id, day, templateId, createdAt | `day` tarih alanıdır. Günde en fazla bir atama. İstanbul takvim günü kullanılır |
| ForumProfile | userId, nickname, nicknameKey | Rumuz. Görünen ad değildir |
| ForumTopic | id, categoryId, authorUserId, title, body, status, replyCount, likeCount, pinned, resolved, lastActivityAt | `visible`, `hidden`, `deleted`. Görüntülenme sayacı yoktur. `pinned` ve `resolved` yalnız `forum.moderate` ile değişir. Başlık ve metin `pg_trgm` GIN indeksleri şemada tanımlıdır. `forum_search_fold` Türkçe `tr-TR-x-icu` katlamasıdır; Prisma fonksiyonu modellemez ve şema farkı bu fonksiyonu silmez |
| ForumReply | id, topicId, authorUserId, parentReplyId, targetUserId, targetNickname, body, status, likeCount | Ana yorumda `parentReplyId` boştur. Alt yanıt aynı konudadır. Yanıta verilen yanıt aynı ana yorumun altında durur. Hedef kullanıcı ile görünen rumuz ayrıdır. Silinen ana yorumun altındaki yanıtlar durur |
| ForumLike | id, userId, targetType, targetId | Kullanıcı, tür ve hedef benzersizdir. Hedef türü polimorfiktir |
| ForumTopicFollow | id, userId, topicId, createdAt | Kullanıcı ve konu birlikte benzersizdir. Kullanıcı veya konu satırı silinirse takip kaydı da silinir. Konu durumu `deleted` olunca satır durur, liste onu göstermez |
| ForumReport | id, reporterUserId, targetType, targetId, reason, note, status | Aynı hedefe ikinci şikâyet yoktur |
| Subscription | id, userId, plan, status, expiresAt | Abonelik hakkı |
| PurchaseTransaction | id, subscriptionId, store, transactionId, status | Mağaza işlemi |
| StoryBookPurchase | id, userId, pregnancyId, store, productId, transactionId, status, createdAt | Tek seferlik anı kitabı PDF hakkı. Premium abonelik değildir. `(store, transactionId)` benzersizdir. Gebelik ve anı satırlarını silmez |
| AuditLog | id, actorId, action, targetType, targetId, note, createdAt | İçerik işlemleri, hesap silme talebi, gebelik tarih değişikliği ve kapatma |

## Veri bütünlüğü
- Kullanıcıya ait kayıtlar kullanıcı sahipliğiyle sorgulanır.
- `Pregnancy` üzerinde `status = 'active'` koşuluyla kullanıcı başına tek satır zorlanır. Geçmiş kapatılmış satırlar kalır.
- Favori ve mağaza işlem tekrarları benzersiz/idempotent kurallarla korunur.
- İçerik sürüm ve onay geçmişi tutulur.
- Günlük medyası özel depolamada tutulur.
- Hesap silme; veri türü, yedek ve yasal saklama koşullarını dikkate alan prosedürle uygulanır. İlk sürümde `AccountDeletionRequest` yalnızca talep kaydıdır. Satır silinmez. Operasyonel tamamlama, anonimleştirme ve saklama süresi henüz uygulanmaz.

Kimlik tablolarının ayrıntısı `docs/03-architecture/IDENTITY.md` içindedir. Oradaki süre ve bağlama seçimleri ürün kararı değildir.

Bu model çekirdek başlangıç modelidir. Uygulama seviyesinde kolon tipleri, indeksler, ilişkiler ve kısıtlar Prisma şeması ve migration tasarımında ayrıntılandırılır.

## Alan kurallarının veriye yansıması
Haftalık içerik `Content` satırında kalır. `authorId` ve `approvedById` gerçek kullanıcıyı gösterir. İnceleyen kişinin operasyonel ataması hâlâ açıktır; veritabanına örnek inceleyen konmaz. Yetkiler `StaffPermission` satırıdır.

`docs/01-business/BUSINESS_MODEL.md` abonelik kaydının yenileme, iptal, grace period, iade, revoke ve restore ile uyumlu olmasını gerektirir. `Subscription.status` bu ayrımları taşıyabilmelidir. Ekran bazında ücretsiz/premium sınırı karar değildir.
