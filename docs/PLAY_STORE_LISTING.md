# Neckplace — Google Play Store Mağaza Hazırlığı (Gün 44)

## 1. Mağaza Metinleri (Türkçe)
- **Uygulama Adı (≤30 karakter):** `Neckplace: NFC Çift Kolyesi` *(27 karakter)*
- **Kısa Açıklama (≤80 karakter):** `NFC kolyeni doğrula, dokunuşla kalp atışı ve gizli notlar paylaş.` *(65 karakter)*
- **Tam Açıklama:**
  > Neckplace, fiziksel NFC'li çift kolyeni özel bir dijital bağa dönüştürür. Kolyeni telefonuna yaklaştırarak orijinalliğini doğrula, dijital sertifikanı oluştur ve sevgilinle her an yanında hissedeceğin ortak bir alan kur.
  >
  > **Öne Çıkan Özellikler**
  > - **Dijital Sertifika & Kayıp Modu:** Kolye modeli, okutma sayacı, bakım rehberi ve güvenli "Lost & Found" koruması.
  > - **Anlık Dokunuş (Pulse) & Ruh Hali:** Kalp atışı titreşimleri, push bildirimleri ve canlı ruh hali paylaşımı.
  > - **NFC ile Açılan Gizli Notlar & Zaman Kapsülleri:** Metin, fotoğraf veya sesli sürpriz notlar; tarihe ya da okutma sayısına göre açılan kapsüller.
  > - **Ortak Anılar, Günlük Soru & Hayal Panosu:** Zaman tüneli, seri takibi, özel gün sayaçları ve "Günün Şarkımız".
  > - **Ana Ekran Widget'ı & Gizlilik:** Tek dokunuş widget, biyometrik kilit, TR/EN dil desteği, çevrimdışı senkronizasyon ve KVKK uyumlu veri dışa aktarma/silme.

## 2. Store Listing (English)
- **Title (≤30 chars):** `Neckplace: NFC Couple Pendant` *(29 chars)*
- **Short Description (≤80 chars):** `Verify your NFC necklace and share heartbeats, moods, and secret notes.` *(71 chars)*
- **Full Description:**
  > Neckplace turns your physical NFC necklace into a private shared space for two. Tap your pendant to verify authenticity, keep your digital certificate, send heartbeat haptics, unlock NFC-revealed secret notes, lock time capsules, track milestones, answer daily couple questions, and stay connected with a home-screen widget — protected by strict two-member access control and on-device biometric lock.

## 3. Görsel Varlık Planı
- **Uygulama İkonu:** `512 × 512 px` PNG (obsidyen zemin `#0B0B0E` üzerinde minimal şampanya-altın `#D4AF7A` kolye halkası).
- **Öne Çıkan Görsel (Feature Graphic):** `1024 × 500 px` PNG (karanlık lüks zemin, çift kolye silüeti + `Neckplace` tipografisi).
- **Ekran Görüntüleri (1080 × 1920 px — 6 önerilen kare):**
  1. Karşılama & NFC ritüeli (`OnboardingAuthScreen`)
  2. "Biz" ana ekranı + gün sayacı + canlı ruh hali
  3. Kolye tarama / Dijital sertifika (`CertificateHeroCard`)
  4. NFC ile açılan gizli not & zaman kapsülü
  5. Ortak anı zaman tüneli & günlük çift sorusu
  6. Ana ekran Glance widget'ı & metalik tema seçenekleri

## 4. Play Console Veri Güvenliği (Data Safety) Form Özeti
- **Aktarım sırasında şifreleme:** Evet (TLS/HTTPS).
- **Hesap silme talebi:** Evet (uygulama içi `Ayarlar → Güvenlik, Gizlilik & KVKK`).
- **Toplanan veriler:** Ad/takma ad, e-posta (yalnızca giriş), isteğe bağlı profil fotoğrafı ve kullanıcı tarafından girilen çift içerikleri/opsiyonel konum pinleri.
- **Reklam / üçüncü taraf paylaşımı:** Hayır.
- **İçerik derecelendirmesi (IARC):** Kullanıcı etkileşimli içerik yalnızca eşleşmiş 2 yetişkin/çift arasında özeldir; şiddet/kumar/yetişkin içerik yok (`PEGI 3` / `Everyone` veya `12+` bölgesel inceleme).
