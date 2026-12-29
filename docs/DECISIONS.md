# Neckplace — Gün 1 Kararları & MVP / V2 Kapsamı

**Tarih:** 29 Aralık 2026  
**Durum:** Onaylandı (Kilitlendi)

---

## 1. Onaylanan Teknik & Ürün Kararları

### 1.1 Backend: Firebase
- **Seçim:** Firebase Auth, Cloud Firestore, Cloud Storage, Cloud Functions, Firebase Cloud Messaging (FCM) ve App Check.
- **Gerekçe:** Gerçek zamanlı çift etkileşimi (ruh hali, kalp atışı/dürtme, gizli notlar) için düşük gecikmeli senkronizasyon, Android push bildirimlerinde native FCM entegrasyonu ve Cloud Functions üzerinden güvenli NFC doğrulama imkânı.
- **Güvenlik İlkesi:** Çift verilerine yalnızca ilgili `Couple` belgesinde yer alan 2 kullanıcı UID'si erişebilir; NFC imza doğrulaması ve sahiplik atama işlemleri istemciye güvenmeden sunucu tarafında (Cloud Functions / Firestore transaction) yapılır.

### 1.2 NFC Donanım & Test Stratejisi
- **Prototip / Geliştirme:** Fiziksel etiket henüz mevcut olmadığı için geliştirme süreci uygulama içi **Debug NFC Simülatörü** ile başlayacak; test aşamasında ekonomik `NTAG215` etiketlerle doğrulanacak.
- **Üretim:** `NTAG 424 DNA` (AES-128 / SUN dinamik imza) ile klon koruması sağlanacak.
- **Soyutlama:** `:core:nfc` modülü, çip tipinden bağımsız bir `NecklaceTagPayload` modeli sunacak; böylece `NTAG215` simülasyonundan `NTAG 424 DNA` üretimine geçerken UI ve domain katmanı değişmeyecek.

### 1.3 Kolye Kayıt & Satış Modeli
- **Çift Seti (Paired Set):** Kutudan çıkan iki eş kolye ortak bir `pairGroupId` taşır; ikinci kişi kendi eş kolyesini okuttuğunda hızlı çift eşleşme ritüeli tetiklenir.
- **Tekli Kolye (Single Piece):** Tek başına alınan kolye kullanıcıya kaydedilir; sonradan QR kod, 6 haneli davet kodu veya partnerin kendi kolyesiyle eşleştirilebilir.
- **Sahiplik Durumları:** `UNCLAIMED` → `ACTIVE` → (opsiyonel) `LOST` / `LOCKED`. Kayıp/çalıntı durumunda sahibinin izin verdiği güvenli "Lost & Found" mesajı gösterilir.

### 1.4 Tasarım Dili: Lüks & Karanlık Minimalizm
- **Ana Atmosfer:** Derin obsidyen/siyah arka planlar (`#0B0B0E`–`#14141A`), yumuşak kart katmanları, ince altın/şampanya (`#D4AF7A`) ve fırçalanmış gümüş (`#C9CDD4`) vurguları.
- **Duygusal Dokunuş:** Abartılı renkler yerine kolyeye dokunma, kalp atışı gönderme ve zarf/kapsül açılışlarında sıcak ışık parıltıları (glow) ve hassas titreşim (haptic) geri bildirimleri.
- **Kontrast & Erişilebilirlik:** Koyu temada WCAG AA okunabilirlik standardı korunur.

---

## 2. Kapsam Sınırı: MVP (V1.0) vs. V2

| Özellik Grubu | MVP — V1.0 (İlk 45 Günlük Hedef) | V2 ve Sonrası |
| :--- | :--- | :--- |
| **Platform** | Sadece Android (minSdk 26 / API 26+) | iOS (CoreNFC), Wear OS |
| **Kimlik & Kolye** | E-posta / Google giriş, NFC + simülatör okuma, tekli & çift seti kaydı, dijital sertifika, kayıp modu | Toplu üretim web admin paneli, gelişmiş garanti/servis takibi |
| **Çift Eşleştirme** | Çift kolye ritüeli, QR kod, 6 haneli davet kodu, yıldönümü/özel gün sayacı, güvenli ayrılma | Çok dilli hediye/davetiye kartları |
| **Anlık Etkileşim** | Kalp atışı/dürtme (Pulse + özel titreşim), FCM push, canlı ruh hali (Mood) | Canlı çizim / dokunma ekranı (real-time canvas) |
| **Anı & İçerik** | Gizli not (metin/fotoğraf/sesli not), zaman kapsülü, anı zaman tüneli, günlük soru & streak, ortak istek listesi, şarkı linki, izinli konum anıları | Otomatik yıllık anı videosu/kolajı, Spotify API canlı entegrasyonu |
| **Sistem & Cila** | Glance ana ekran widget'ları, biyometrik kilit, TR/EN dil desteği, çevrimdışı önbellek | E-ticaret / koleksiyon vitrini |

---

## 3. Sıradaki Adım (Gün 2)

- **Gün 2 — Kullanıcı Akışları:** İlk indirme, kolye okutma (uygulama kapalı/açık), tekli ve çift seti kaydı, eşleşme, günlük etkileşim ve kayıp kolye senaryolarının ekran akış diyagramlarını hazırlamak.
