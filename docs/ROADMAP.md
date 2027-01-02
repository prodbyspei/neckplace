# Neckplace — Android NFC Çift Kolye Uygulaması Yol Haritası

> **Hedef:** Neckplace markasının NFC'li kolyelerini güvenli biçimde uygulamaya kaydeden, klon korumalı ve sevgililerin fiziksel bir takı üzerinden her gün bağ kurabileceği, Android öncelikli, yüksek kaliteli bir mobil uygulama inşa etmek.
>
> **Çalışma Temposu:** Her gün küçük, net ve test edilebilir 1 adım (ortalama 45–90 dk). Her günün sonunda ilgili kutucuk işaretlenir ve repoya temiz bir commit atılır.

---

## 1. Ürün Vizyonu ve Deneyim Sütunları

1. **Doğrulanmış Donanım Deneyimi:** Kolyeyi telefona yaklaştırmak sadece bir link açmak değil; kolyenin orijinalliğini doğrulayan, modelini tanıyan ve dijital sertifikasını oluşturan özel bir ritüel.
2. **Anlık Duygusal Bağ (Fiziksel → Dijital):** Kolyeye dokunarak partnere kalp atışı titreşimi gönderme, ruh hali paylaşma ve gizli not/sesli mesaj bırakma.
3. **Ortak Dijital Hafıza:** Anı zaman tüneli, zaman kapsülleri, özel gün sayaçları, günlük sorular ve ortak hayal panosu.
4. **Android Sistem Derinliği:** App Links (uygulama kapalıyken bile okutma), ana ekran widget'ları (Glance), özel bildirim/titreşim kanalları, biyometrik kilit ve çevrimdışı destek.
5. **Güvenlik ve Gizlilik:** Çift verilerine yalnızca eşleşmiş 2 hesap erişebilir; kayıp/çalıntı kolye koruması ve KVKK/GDPR uyumlu veri kontrolü.

---

## 2. Donanım & NFC Stratejisi

Neckplace gerçek bir marka olduğu için NFC çip seçimi kritik bir karardır:

| Özellik | NTAG213 / 215 / 216 | NTAG 424 DNA *(Önerilen Üretim)* |
| :--- | :--- | :--- |
| **Android Uyumluluğu** | Çok yüksek (Standart NDEF) | Çok yüksek (Standart NDEF + SUN) |
| **Klon Koruması** | Düşük (UID kolay kopyalanabilir) | **Yüksek** (AES-128 dinamik imza / CMAC) |
| **Kullanım Yeri** | Hızlı prototipleme & MVP geliştirme | Gerçek ürün satışı & sahte kolye engelleme |
| **Maliyet** | Çok düşük | Orta |

**Önerilen Hibrit Yaklaşım:**
- **Geliştirme sürecinde:** Tüm ekonomik **`NTAG213 / 215 / 216`** etiketlerle (otomatik kapasite tanıma) + uygulama içindeki **Debug NFC Simülatörü** ile ilerlemek.
- **Üretimde:** `NTAG 424 DNA` çipler veya sunucu tarafında doğrulanan `batchId + serialNo + tek seferlik aktivasyon kodu` (yedek QR ile).
- **App Links:** Etikete `https://neckplace.app/t/{payload}` gibi bir NDEF URI + `Android Application Record (AAR)` yazılarak telefonun kilidi açıkken uygulama kapalı olsa dahi doğrudan Neckplace açılır.

---

## 3. Teknik Mimari Özeti (Android-First)

```mermaid
flowchart TD
    NFC["Fiziksel Neckplace Kolye (NFC)"] --> AppLinks["Android App Links / ReaderMode"]
    AppLinks --> CoreNFC[":core:nfc (Parser & Validator)"]
    CoreNFC --> App["Jetpack Compose UI (MVVM / MVI)"]
    App --> Local["Room + DataStore (Çevrimdışı Önbellek)"]
    App --> Cloud["Backend (Auth + DB + Storage + Functions)"]
    Cloud --> FCM["FCM Push & Özel Titreşim"]
    FCM --> Partner["Partner Cihazı & Glance Widget"]
```

### Önerilen Teknoloji Yığını
- **Dil & UI:** Kotlin, Jetpack Compose, Material 3 (özel Neckplace tasarım sistemi), Lottie / Canvas animasyonları
- **Mimari:** Clean Architecture + MVVM / MVI (`StateFlow`, Unidirectional Data Flow)
- **Modüler Yapı:** `:app`, `:core:ui`, `:core:model`, `:core:nfc`, `:core:network`, `:core:database`, `:feature:auth`, `:feature:necklace`, `:feature:pairing`, `:feature:moments`, `:feature:timeline`, `:feature:capsule`, `:feature:widget`, `:feature:settings`
- **DI & Asenkron:** Hilt, Coroutines / Flow
- **Yerel Veri & Arka Plan:** Room, DataStore, WorkManager
- **Medya & Sistem:** Coil, Media3 (sesli not), BiometricPrompt, Jetpack Glance (widget)
- **Backend Seçenekleri** *(Gün 1'de kesinleştireceğiz)*:
  - **Firebase (Önerilen hızlı başlangıç):** Auth, Cloud Firestore, Cloud Storage, Cloud Functions (NFC imza doğrulama + bildirim tetikleme), FCM, App Check
  - **Supabase + FCM:** PostgreSQL, Auth, Realtime, Storage, Edge Functions
  - **Özel Backend:** Ktor / Spring Boot / Node.js + PostgreSQL
- **Test & CI:** JUnit, Turbine, MockK, Compose UI Test, GitHub Actions

---

## 4. Çekirdek Veri Modeli Taslağı

```mermaid
erDiagram
    USER ||--o{ NECKLACE : "sahip olur"
    USER }o--|| COUPLE : "üyesidir"
    COUPLE ||--o{ PULSE : "gönderir"
    COUPLE ||--o{ NOTE : "bırakır"
    COUPLE ||--o{ CAPSULE : "kilitler"
    COUPLE ||--o{ TIMELINE_ITEM : "paylaşır"
    COUPLE ||--o{ DAILY_ANSWER : "yanıtlar"
    COUPLE ||--o{ WISH_ITEM : "ekler"
```

Temel varlıklar:
- `User`: profil, avatar, çift referansı, bildirim/titreşim tercihleri, son ruh hali, FCM token
- `Necklace`: `serialNo`, `chipType`, `modelCode` (ör. Gümüş Kalp, Altın Ay), `pairGroupId`, `ownerUid`, `status` (`UNCLAIMED`, `ACTIVE`, `LOST`, `LOCKED`), `scanCount`, `firstClaimedAt`, `lostMessage`
- `Couple`: `memberUids` (tam 2 kişi), `anniversaryDate`, `firstMetDate`, `nicknameMap`, `sharedTheme`, `streakCount`
- `Pulse`: gönderen, tip (`HEARTBEAT`, `MISS_YOU`, `HUG`, `THINKING`), zaman, okundu bilgisi
- `Note`: metin / fotoğraf / sesli not, NFC ile açılma zorunluluğu bayrağı, açılma zamanı
- `Capsule`: kilitli mesaj/medya, `unlockType` (`DATE` veya `SCAN_COUNT`), `unlockTarget`
- `TimelineItem`: anı başlığı, açıklama, medya URL'leri, tarih, etiketler, opsiyonel konum
- `DailyQuestion` / `DailyAnswer`: ikisi de yanıtlayınca görünür olan günlük soru-cevap
- `WishItem`: ortak hayal panosu / yapılacaklar listesi

---

## 5. 45 Günlük Adım Adım Yol Haritası (7 Faz)

```mermaid
flowchart LR
    F0["Faz 0: Planlama (Gün 1-5)"] --> F1["Faz 1: NFC & Çekirdek (Gün 6-12)"]
    F1 --> F2["Faz 2: Kimlik & Kolye (Gün 13-19)"]
    F2 --> F3["Faz 3: Çift & Anlık Bağ (Gün 20-26)"]
    F3 --> F4["Faz 4: Zengin Deneyimler (Gün 27-35)"]
    F4 --> F5["Faz 5: Sistem & Cila (Gün 36-40)"]
    F5 --> F6["Faz 6: Test & Yayın (Gün 41-45)"]
```

### Faz 0 — Planlama, Marka ve Temel Kurulum (Gün 1–5)
- [x] **Gün 1 — Kapsam & Kararlar:** MVP (V1) ile ileri sürüm (V2) sınırlarını çiz; backend, çip tipi ve kolye modellerini kesinleştir. *(Tamamlandı — 29 Aralık 2026)*
- [x] **Gün 2 — Kullanıcı Akışları:** İlk indirme, kolye okutma, kayıt, eşleşme, günlük kullanım ve kayıp kolye akış diyagramlarını çıkar. *(Tamamlandı — 29 Aralık 2026, `docs/USER_FLOWS.md`)*
- [x] **Gün 3 — Veri Modeli & Güvenlik Kuralları:** Tüm koleksiyon/tabloları ve "yalnızca eşleşmiş 2 kişi erişebilir" kurallarını dokümante et. *(Tamamlandı — 29 Aralık 2026, `docs/API_CONTRACT.md` & `firestore.rules`)*
- [x] **Gün 4 — Tasarım Sistemi & Ekran Wireframe'leri:** Neckplace renk paleti (koyu/açık + altın/gümüş/rose gold vurguları), tipografi ve ana ekran taslakları. *(Tamamlandı — 29 Aralık 2026, `docs/DESIGN_SYSTEM.md`)*
- [x] **Gün 5 — Android Proje İskeleti:** Repo kurulumu, Gradle Version Catalog, modül yapısı, Hilt, ktlint/detekt, Git branch stratejisi ve ilk GitHub Actions build'i. *(Tamamlandı — 29 Aralık 2026; ktlint/detekt Faz 1'de eklenebilir)*

### Faz 1 — Çekirdek Altyapı & NFC Motoru (Gün 6–12)
- [x] **Gün 6 — `:core:ui` & Navigasyon:** Material 3 teması, ortak buton/kart bileşenleri, bottom navigation iskeleti ve geçiş animasyonları. *(Tamamlandı — 29 Aralık 2026, indirilebilir debug APK artifact eklendi)*
- [x] **Gün 7 — `:core:model` & Sözleşmeler:** Domain modelleri, `Result`/hata sınıfları ve repository arayüzleri. *(Tamamlandı — 29 Aralık 2026)*
- [x] **Gün 8 — `:core:nfc` Okuma Motoru:** `NfcAdapter`, `enableReaderMode`, Foreground Dispatch, cihazda NFC yok/kapalı durum ekranları. *(Tamamlandı — 29 Aralık 2026)*
- [x] **Gün 9 — App Links & Payload Parser:** `intent-filter`, `https://neckplace.app/t/...` URL ve NDEF çözümleyici, hatalı/yabancı etiket yönetimi. *(Tamamlandı — 29 Aralık 2026)*
- [x] **Gün 10 — Debug NFC Simülatörü:** Fiziksel etiket olmadan emülatörde sanal kolye okutma (geçerli, sahte, kayıtlı, eş kolye senaryoları) + gerçek etiket testi. *(Tamamlandı — 29 Aralık 2026; gerçek etiket testi etiket temin edilince yapılacak)*
- [x] **Gün 11 — Dahili NFC Yazma/Provizyon Aracı:** Geliştirici ekranından test etiketlerine NDEF URI + AAR yazabilme ve okutma doğrulaması. *(Tamamlandı — 29 Aralık 2026)*
- [x] **Gün 12 — NFC Güvenlik Sözleşmesi:** UID/HMAC ve üretim için `NTAG 424 DNA` SUN doğrulama akışının istemci–sunucu arayüzünü tanımlama. *(Tamamlandı — 29 Aralık 2026)*

### Faz 2 — Kimlik, Kolye Kaydı & Sahiplik (Gün 13–19)
- [x] **Gün 13 — Backend Kurulumu:** Seçilen backend ortamlarının (`dev`/`prod`) bağlanması, Auth ve veritabanı güvenlik kurallarının yüklenmesi. *(Tamamlandı — 30 Aralık 2026, Firebase BoM `33.7.0` + `neckplace-db` + safe `LOCAL_PREVIEW` fallback)*
- [x] **Gün 14 — Onboarding & Auth:** Karşılama ekranları, E-posta / Google ile giriş, kayıt ve oturum yönetimi. *(Tamamlandı — 30 Aralık 2026, Splash + 3 slaytlık Onboarding + Credential Manager Google Sign-In + `FirebaseAuthRepository` + giriş sonrası bekleyen NFC yönlendirme)*
- [x] **Gün 15 — Profil Yönetimi:** Takma ad, profil fotoğrafı yükleme/sıkıştırma ve temel hesap ayarları. *(Tamamlandı — 30 Aralık 2026, monogram + opsiyonel HTTPS avatar, TR/EN dil, ruh hali, `/users` + `/users_private` atomic WriteBatch senkronu)*
- [x] **Gün 16 — Kolye Kayıt Sihirbazı:** Animasyonlu "Kolyeni telefona yaklaştır" ekranı, titreşim ve anlık tarama geri bildirimi. *(Tamamlandı — 30 Aralık 2026, çok adımlı `NecklaceClaimWizardSheet`, NTAG213/215/216/424, tekli ve çift seti `pairGroupId` desteği)*
- [x] **Gün 17 — Doğrulama & Sahiplik Atama:** Sunucu taraflı kolye doğrulama (`boş`, `sana ait`, `başkasına kayıtlı`, `geçersiz/sahte`). *(Tamamlandı — 30 Aralık 2026, `CloudRunTagVerificationService`, saf Kotlin `NecklaceApiJsonCodec`, Bearer ID token + `Idempotency-Key` + tüm hata kodları)*
- [x] **Gün 18 — Dijital Sertifika & "Kolyem":** Kolye modeli, seri numarası, üretim/kayıt tarihi, toplam okutma sayısı, hediye notu ve bakım rehberi ekranı. *(Tamamlandı — 30 Aralık 2026, `FirestoreNecklaceRepository`, çoklu kolye seçici, takma ad düzenleyici ve takı/NFC bakım rehberi)*
- [x] **Gün 19 — Kayıp / Çalıntı Modu & Devir:** Kolyeyi dondurma, bulan kişinin görebileceği güvenli "Lost & Found" mesajı ve hediye/sıfırlama akışı. *(Tamamlandı — 30 Aralık 2026 — Faz 2 tamamlandı!)*

### Faz 3 — Çift Eşleştirme & Anlık Bağ (Gün 20–26)
- [x] **Gün 20 — Davet Kodu & QR Eşleşme:** 6 haneli kod üretme/girme ve CameraX/ML Kit ile QR tarayarak çift olma. *(Tamamlandı — 30 Aralık 2026, 6 haneli kod + `/pair?code=` App Link + paylaşım kartı + `CloudRunPairingService`; canlı CameraX tarama ileride opsiyonel)*
- [x] **Gün 21 — "Çift Kolye Ritüeli":** İki eş kolyeyi okutarak bağ kurma, yıldönümü ve tanışma tarihlerini tanımlama. *(Tamamlandı — 30 Aralık 2026, `PairRitualSheet`, `RelationshipDatesSheet`, `FirestoreCoupleRepository` & canlı gün sayacı)*
- [x] **Gün 22 — Ana Ekran ("Biz" Dashboard):** Birlikte geçen gün sayacı, partner kartı, son dokunuş zamanı ve hızlı aksiyon alanı. *(Tamamlandı — 30 Aralık 2026, `CoupleDashboardMapper`, canlı partner profil dinleyicisi, partner kartı & hızlı aksiyonlar)*
- [x] **Gün 23 — Kalp Atışı / Dürtme (Pulse):** `VibrationEffect` ile özel titreşim desenleri (kalp atışı, çift dokunuş) ve partnere gönderme. *(Tamamlandı — 30 Aralık 2026, `PulseDocumentMapper`, `PulseHapticPlayer`, `FirestorePulseRepository` & son dokunuş geçmişi)*
- [x] **Gün 24 — Push Bildirimleri (FCM):** Özel bildirim kanalları, ses/titreşim ayarları ve bildirime tıklayınca ilgili ekrana derin link. *(Tamamlandı — 30 Aralık 2026, `NotificationContract`, `NeckplaceNotificationManager`, `NeckplaceMessagingService`, `/users_private.fcmToken` senkronu & izin akışı)*
- [x] **Gün 25 — Anlık Ruh Hali (Mood):** Partnerlerin birbirinin güncel modunu (özledim, mutluyum, sarılmak istiyorum, meşgulüm) canlı görmesi. *(Tamamlandı — 30 Aralık 2026, `MoodSyncMapper`, `MoodQuickPickerSheet`, `FirestoreUserRepository.updateMood` & canlı zaman damgalı partner modu)*
- [x] **Gün 26 — Bağ Koparma & Arşiv:** Güvenli ayrılma onayı, paylaşılan veriyi dışa aktarma veya temizleme, kolyeyi yeni eşleşmeye hazır hale getirme. *(Tamamlandı — 30 Aralık 2026 — Faz 3 tamamlandı!)*

### Faz 4 — Zengin Çift Deneyimleri (Gün 27–35)
- [x] **Gün 27 — Gizli Mesaj (NFC Reveal):** Partnerin kolyeyi okutunca açabileceği sürpriz metin notları ve zarf/ışık açılış animasyonu. *(Tamamlandı — 30 Aralık 2026, `SecretNoteDocumentMapper`, `FirestoreNoteRepository`, `CreateSecretNoteSheet`, animasyonlu `RevealSecretNoteSheet` & canlı ruleset `9f4ee93a`)*
- [x] **Gün 28 — Fotoğraf & Sesli Notlar:** Kayıt/yükleme, depolama optimizasyonu, dalga formlu Media3 ses oynatıcı. *(Tamamlandı — 30 Aralık 2026, `MediaNotePolicy`, `createMediaNote`, `WaveformAudioPlayerCard` (Media3 ExoPlayer) & `PhotoNotePreviewCard`)*
- [x] **Gün 29 — Zaman Kapsülü:** Belirli tarihte (yıldönümü/doğum günü) veya belirli okutma sayısında kilidi açılan mesajlar. *(Tamamlandı — 30 Aralık 2026, `TimeCapsuleDocumentMapper`, `FirestoreCapsuleRepository`, `TimeCapsulesSection`, `CreateTimeCapsuleSheet` & `ViewTimeCapsuleSheet`)*
- [x] **Gün 30 — Ortak Anı Zaman Tüneli:** Kronolojik anı listesi, fotoğraf galerisi, kategori filtreleri ve yeni anı ekleme. *(Tamamlandı — 30 Aralık 2026, `TimelineDocumentMapper`, `FirestoreTimelineRepository`, `TimelineSection` & `CreateTimelineMemorySheet`)*
- [x] **Gün 31 — Anı Detay & Çevrimdışı Önbellek:** Anıya tepki/yorum ekleme ve Room ile internetsiz görüntüleme. *(Tamamlandı — 30 Aralık 2026, `SqliteTimelineOfflineCache`, `MemoryInteractionPolicy` & `MemoryDetailSheet`)*
- [x] **Gün 32 — Özel Günler & Hatırlatmalar:** Aylık/yıllık dönüm sayaçları, doğum günü ve akıllı geri sayım bildirimleri. *(Tamamlandı — 30 Aralık 2026, `MilestonesCalculator`, `MilestoneReminderPreferences`, `MilestoneReminderScheduler`, `UpcomingMilestoneCard` & `MilestonesAndRemindersSheet`)*
- [x] **Gün 33 — Günlük Çift Sorusu & Streak:** Her gün 1 ortak soru; iki taraf da yanıtlayınca açılan cevaplar ve seri takibi. *(Tamamlandı — 30 Aralık 2026, `DailyQuestionDocumentMapper`, `FirestoreDailyQuestionRepository`, `DailyQuestionCard` & Blind Reveal `DailyQuestionSheet`)*
- [x] **Gün 34 — Ortak Hayal Panosu & İstek Listesi:** Gidilecek yerler, izlenecek filmler, yapılacak aktiviteler (tamamlandı işaretleme ile). *(Tamamlandı — 30 Aralık 2026, `WishDocumentMapper`, `FirestoreWishRepository`, `WishBoardSection` & `CreateWishSheet`)*
- [x] **Gün 35 — "Günün Şarkımız" & Konum Anıları:** Müzik bağlantısı paylaşımı ve tamamen izinli/opsiyonel anı haritası pinleri. *(Tamamlandı — 30 Aralık 2026 — Faz 4 tamamlandı!)*

### Faz 5 — Android Sistem Derinliği & Cila (Gün 36–40)
- [x] **Gün 36 — Ana Ekran Widget'ları (Glance):** Gün sayacı, partner ruh hali ve tek dokunuşla "Seni Düşünüyorum" butonu. *(Tamamlandı — 30 Aralık 2026, `CoupleWidgetPolicy`, `CoupleWidgetPreferences`, `NeckplaceHomeWidget`, `SendThinkingPulseAction` & Ayarlar'dan tek dokunuş ekleme)*
- [x] **Gün 37 — Dinamik Tema & Mikro-Animasyonlar:** Kolye materyaline göre vurgu rengi (altın/gümüş/rose gold/obsidyen) ve dokunsal (haptic) cila. *(Tamamlandı — 30 Aralık 2026, `NecklaceMaterialThemeResolver`, animasyonlu `NeckplaceTheme`, `CertificateHeroCard` metalik parıltı ve `PulseHapticPlayer` UI dokunuşları)*
- [x] **Gün 38 — Güvenlik, Gizlilik & KVKK:** Biyometrik uygulama kilidi (`BiometricPrompt`), veri indirme ve kalıcı hesap silme akışı. *(Tamamlandı — 30 Aralık 2026, `BiometricLockHelper`, `SecurityPrivacyPreferences`, `SecurityAndPrivacyPolicy`, `SecurityAndPrivacySheet` & `deleteUserDocuments`)*
- [x] **Gün 39 — Çoklu Dil & Erişilebilirlik:** Türkçe/İngilizce string altyapısı, TalkBack etiketleri ve kontrast/font ölçeklendirme kontrolü. *(Tamamlandı — 31 Aralık 2026, `locales_config.xml`, TR/EN `strings.xml`, `LocalizationPolicy`, WCAG 2.1 testleri ve TalkBack/minHeight iyileştirmeleri)*
- [x] **Gün 40 — Çevrimdışı Senkronizasyon:** Ağ kopmalarında taslak kuyruğu ve `WorkManager` ile otomatik yeniden gönderim. *(Tamamlandı — 31 Aralık 2026 — Faz 5 tamamlandı!)*

### Faz 6 — Test, Üretim Hazırlığı & Yayın (Gün 41–45)
- [x] **Gün 41 — Otomatik Testler:** ViewModel, UseCase, NFC parser birim testleri ve temel akışlarda Compose UI testleri. *(Tamamlandı — 2 Ocak 2027, `NecklaceUriParserEdgeCasesTest`, `OfflineSyncPayloadRoundTripTest`, `NeckplaceCoreFlowsTest`, `NeckplaceCoreScreensUiTest`, CI XML test özeti & `docs/TESTING.md`)*
- [x] **Gün 42 — Gerçek Cihaz & NFC Saha Testi:** Farklı Android modelleri, kılıf kalınlıkları, kilitli ekran ve pil tasarrufu senaryoları. *(Tamamlandı — 2 Ocak 2027, `NfcFieldDiagnostics`, `NfcFieldDiagnosticsTest`, `NfcFieldTestSheet` & `docs/FIELD_TEST_GUIDE.md`)*
- [x] **Gün 43 — Üretim & Marka Hazırlığı:** Toplu NFC etiket kayıt formatı (CSV/batch), admin doğrulama temeli ve `assetlinks.json` yayını. *(Tamamlandı — 2 Ocak 2027, `ProductionBatchManifest`, `ProductionBatchManifestTest`, `batch_sample.csv`, `assetlinks.json.example` & `docs/PRODUCTION_BRAND_GUIDE.md`)*
- [x] **Gün 44 — Release & Mağaza Hazırlığı:** Keystore, R8/ProGuard, Crashlytics/Analytics, Play Store ekran görüntüleri ve gizlilik politikası. *(Tamamlandı — 2 Ocak 2027, `proguard-rules.pro`, R8 + `isShrinkResources`, opsiyonel release signing, `PRIVACY_POLICY.md`, `PLAY_STORE_LISTING.md` & `RELEASE_KEYSTORE_GUIDE.md`; ücretsiz kalmak için Android Vitals tercih edildi)*
- [x] **Gün 45 — Kapalı Test & V1.0 Çıkışı:** Google Play Internal/Closed Testing dağıtımı, son düzeltmeler ve V2 backlog planı (iOS, web admin paneli, e-ticaret). *(Tamamlandı — 2 Ocak 2027, `v1.0.0` / `versionCode = 2`, `CHANGELOG.md`, `CLOSED_TESTING_AND_V1_RELEASE.md` & `V2_BACKLOG.md` — 45/45 tamamlandı!)*

---

## 6. Gün 1'de Kesinleştirilen Kararlar *(29 Aralık 2026)*

1. **Backend tercihi:** **Firebase** (Auth, Cloud Firestore, Cloud Storage, Cloud Functions, FCM ve App Check).
2. **NFC donanım durumu:** Geliştirme/prototip aşamasında **NTAG215 + Debug NFC Simülatörü**; üretimde **NTAG 424 DNA** (AES-128 / SUN klon koruması).
3. **Kolye satış modeli:** **Hem çift seti** (iki eş kolye) **hem tekli kolye kaydı** + sonradan eşleştirme (QR / davet kodu / NFC).
4. **Tasarım hissiyatı:** **Lüks & karanlık minimalizm** (siyah/obsidyen zemin, şampanya/altın, gümüş vurgular, ince parıltılar).

---

## 7. V2 Gelecek Fikirleri (V1 Sonrası)
- **iOS Uygulaması** (CoreNFC + Background Tag Reading — Kotlin Multiplatform veya native SwiftUI)
- **Neckplace Web Admin Paneli** (batch üretimi, stok/seri takibi, kayıp kolye bloklama, destek)
- **Wear OS** desteği (bilekten kalp atışı titreşimi alma/gönderme)
- **Koleksiyon Vitrini & Bakım/Sipariş Takibi** (uygulama içi marka ekosistemi)
