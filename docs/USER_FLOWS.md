# Neckplace — Kullanıcı Akışları ve Ekran Haritası (Gün 2)

> İlgili Issue: [#2 — Kullanıcı akış diyagramları ve ekran haritası](https://github.com/prodbyspei/neckplace/issues/2)  
> İlgili Kararlar: [DECISIONS.md](DECISIONS.md) · Güvenlik Modeli: [../firestore.rules](../firestore.rules)

Bu doküman, **Neckplace (Android)** uygulamasındaki tüm çekirdek kullanıcı yolculuklarını, NFC donanım tetiklemelerini, kenar/hata durumlarını ve ekran navigasyon haritasını tanımlar.

---

## 1. Uygulama Haritası & Alt Navigasyon (Bottom Navigation)

Uygulama açılışında oturum ve eşleşme durumuna göre kullanıcı ilgili başlangıç rotasına yönlendirilir:

```mermaid
flowchart TD
    Start["Uygulama Açılışı / App Link"] --> AuthCheck{"Oturum Açık mı?"}
    AuthCheck -- "Hayır" --> Onboarding["Onboarding & Google Sign-In"]
    Onboarding --> ProfileCheck{"Profil Tamamlandı mı?"}
    AuthCheck -- "Evet" --> ProfileCheck
    ProfileCheck -- "Hayır" --> ProfileSetup["Profil Kurulumu (İsim / Avatar / Dil)"]
    ProfileCheck -- "Evet" --> DeepLink{"NFC / Deep Link Geldi mi?"}
    DeepLink -- "Evet" --> NfcRouter["NFC Yönlendirici (Scan Result Handler)"]
    DeepLink -- "Hayır" --> MainNav["Ana Ekran (Alt Menü)"]
    ProfileSetup --> MainNav

    subgraph MainTabs["Alt Menü Sekmeleri"]
        Home["1. Biz (Dashboard)"]
        Necklace["2. Kolyem (Sertifika & Tarama)"]
        Memories["3. Anılar (Zaman Tüneli / Kapsül / İstekler)"]
        Settings["4. Ayarlar (Profil / Güvenlik / Destek)"]
    end

    MainNav --> Home
    MainNav --> Necklace
    MainNav --> Memories
    MainNav --> Settings
```

**Alt Menü Kuralı:**
- Kullanıcı henüz eşleşmemişse (`coupleId == ""`): **Biz** sekmesi çift eşleştirme kartlarını (Çift Kolye Ritüeli, QR Kod, 6 Haneli Davet Kodu) gösterir.
- Kullanıcı eşleşmişse (`status == "ACTIVE"`): **Biz** sekmesi canlı partner durumunu, gün sayacını, tek dokunuşla `Pulse` butonunu ve bekleyen gizli not / kapsül bildirimlerini gösterir.
- **Kolyem** sekmesi her zaman erişilebilirdir; alt ortadaki yüzen eylem butonu (veya öne çıkan parıltılı buton) hızlı **NFC Tarama** ekranını açar.

---

## 2. İlk İndirme, Onboarding ve Google Sign-In

```mermaid
sequenceDiagram
    actor U as Kullanıcı
    participant App as Android Uygulaması
    participant Auth as Firebase Auth
    participant DB as Firestore (neckplace-db)

    U->>App: Uygulamayı ilk kez açar
    App-->>U: 3 slaytlık lüks karanlık Onboarding (Kolye / Anlık Bağ / Anılar)
    U->>App: "Google ile Devam Et"
    App->>Auth: Google Sign-In (Credential Manager)
    Auth-->>App: ID Token + uid + email
    App->>DB: users/{uid} oku
    alt Yeni kullanıcı (belge yok)
        App-->>U: Profil Kurulum Ekranı (Görünen Ad, Avatar, Dil)
        U->>App: Kaydet
        App->>DB: users/{uid} oluştur (coupleId: "", mood: "NONE")
        App->>DB: users_private/{uid} oluştur (email, locale, biometricLockEnabled: false)
        App-->>U: "Kolyeni Tanıt" sihirbazı (veya "Daha Sonra" → Ana Ekran)
    else Mevcut kullanıcı
        App-->>U: Deep Link varsa NFC Router, yoksa "Biz" ekranı
    end
```

**Önemli Detaylar:**
- Uygulama açılışında giriş duvarı yerine kısa bir marka tanıtım akışı (3 slayt) gösterilir; NFC linkiyle gelindiyse kullanıcı oturum açtıktan sonra **bekleyen NFC payload'u kaybolmadan** doğrudan tarama sonucuna aktarılır.
- Kişisel bilgiler (`email`, `fcmToken`, `locale`, `biometricLockEnabled`) yalnızca sahibinin okuyabildiği `/users_private/{uid}` belgesinde tutulur.

---

## 3. NFC Kolye Okutma (Uygulama Kapalıyken & Açıkken)

Tüm Neckplace kolyeleri `https://neckplace.app/t/{payload}` formatında bir NDEF URI kaydı ile birlikte Android Application Record (`AAR: com.neckplace.app`) taşır.

```mermaid
flowchart TD
    Tap["Telefon Kolyeye Yaklaştırılır"] --> AppState{"Uygulama Durumu"}
    AppState -- "Kapalı / Arka Plan" --> AppLink["Android App Link Tetiklenir"]
    AppState -- "Açık (Ön Plan)" --> ReaderMode["enableReaderMode / Foreground Dispatch"]
    AppLink --> SignedIn{"Oturum Açık mı?"}
    SignedIn -- "Hayır" --> HoldPayload["Payload Geçici Saklanır → Giriş Ekranı"]
    HoldPayload --> Verify
    SignedIn -- "Evet" --> Verify["Cloud Run: Etiket Doğrulama"]
    ReaderMode --> Verify

    Verify --> CheckValid{"Orijinal Neckplace Etiketi mi?"}
    CheckValid -- "Hayır" --> InvalidScreen["Geçersiz / Desteklenmeyen Etiket Ekranı"]
    CheckValid -- "Evet" --> Status{"Kolye Durumu (status)"}

    Status -- "UNCLAIMED" --> ClaimWizard["Kolye Kayıt Sihirbazı (Sahiplenme)"]
    Status -- "ACTIVE (Sahibi = Ben)" --> MyActions["Kendi Kolyem Aksiyonları (Not Bırak / Pulse / Sertifika)"]
    Status -- "ACTIVE (Sahibi = Partnerim)" --> PartnerActions["Partner Kolye Ritüeli (Gizli Notları Aç / Pulse Gönder)"]
    Status -- "ACTIVE (Sahibi = Başkası)" --> AlreadyOwned["Başka Hesaba Kayıtlı Uyarı Ekranı"]
    Status -- "LOST" --> LostScreen["Kayıp Kolye (Lost & Found) Mesaj Ekranı"]
    Status -- "LOCKED" --> LockedScreen["Kolyeyi Dondurulmuş / Destek Ekranı"]
```

**Debug / Prototip Modu:**
- Geliştirme derlemelerinde (`BuildConfig.DEBUG`) fiziksel etiket olmadan tüm dalları (`UNCLAIMED`, `PARTNER`, `OTHER_OWNER`, `LOST`, `LOCKED`, `INVALID`, `PAIR_GROUP_MATCH`) test etmek için **Debug NFC Simülatörü** paneli kullanılır.
- Üretimde `NTAG 424 DNA` kullanıldığında `payload` içindeki dinamik `CMAC/SUN` imzası Cloud Run tarafından doğrulanır; kopya/replay istekleri reddedilir.

---

## 4. Kolye Kaydı (Tekli vs. Çift Seti) ve Eşleşme Akışları

### 4.1 Kolye Sahiplenme ve Çift Seti Ritüeli

```mermaid
flowchart TD
    Scan["UNCLAIMED Kolye Okutuldu"] --> ShowModel["Dijital Sertifika Önizleme (Model, Seri No, Materyal)"]
    ShowModel --> ConfirmClaim["Kullanıcı 'Kolyeyi Hesabıma Kaydet' der"]
    ConfirmClaim --> ServerClaim["Cloud Run: POST /v1/nfc/verify-and-claim"]
    ServerClaim --> PairCheck{"pairGroupId var mı?"}
    PairCheck -- "Hayır (Tekli Kolye)" --> SingleDone["Kolyem Sekmesine Ekle (Sertifika Aktif)"]
    SingleDone --> OfferPair["Opsiyonel: QR / Davet Koduyla Partner Eşleştir"]
    PairCheck -- "Evet (Çift Seti)" --> MateCheck{"Eş Kolye Başkasına Kayıtlı mı?"}
    MateCheck -- "Hayır (İlk Kişi)" --> WaitingMate["Bekleme Ekranı: 'Partnerin Eş Kolyeyi Okuttuğunda Bağlanacaksınız'"]
    MateCheck -- "Evet (İkinci Kişi)" --> RitualOffer["'Çift Kolye Ritüeli' Başlasın mı?"]
    RitualOffer -- "Evet" --> PairApi["Cloud Run: POST /v1/couples/pair"]
    PairApi --> Celebration["Altın Parıltı & Kalp Atışı Titreşimi + Yıldönümü Seçimi"]
    Celebration --> Dashboard["Biz (Dashboard) Ekranı (status: ACTIVE)"]
```

### 4.2 QR Kod / 6 Haneli Davet Kodu ile Eşleşme

```mermaid
sequenceDiagram
    actor A as Partner A (Davet Eden)
    actor B as Partner B (Katılan)
    participant AppA as Uygulama A
    participant AppB as Uygulama B
    participant API as Cloud Run (Admin SDK)
    participant DB as Firestore

    A->>AppA: "Partner Ekle" → QR / 6 Haneli Kod Oluştur
    AppA->>DB: couples/{uidA} (status: PENDING) oluştur (veya mevcut)
    AppA->>API: Süreli davet kodu talep et
    API-->>AppA: 6 haneli kod + QR içeriği (TTL: 24 saat)
    A-->>B: Kodu / QR'ı paylaşır
    B->>AppB: QR tara veya 6 haneli kodu gir
    AppB->>API: POST /v1/couples/pair (kod + ID token)
    API->>DB: Atomik transaction: memberIds=[uidA, uidB], status="ACTIVE", users.coupleId güncelle
    API-->>AppB: Başarılı
    API-->>AppA: Anlık dinleyici / bildirim ile "Eşleşildi!"
    AppA-->>A: Yıldönümü & Tema seçimi
    AppB-->>B: "Biz" Dashboard
```

### 4.3 Güvenli Ayrılma / Eşleşme Sonlandırma (`ARCHIVED`)

1. Kullanıcı **Ayarlar → Çift Bağını Yönet → Bağlantıyı Sonlandır** adımına girer.
2. Uyarı ekranı gösterilir: arşivleme sonrası her iki taraf da karşı tarafın profilini ve ortak alt koleksiyonları (`pulses`, `notes`, `capsules`, `timeline`, `wishes`, `daily_answers`) okuyamaz veya yazamaz.
3. Opsiyonel: Ayrılmadan önce **verileri JSON/ZIP olarak dışa aktar** (KVKK).
4. Kullanıcı onayladığında Cloud Run `POST /v1/couples/archive` çağrılır:
   - `couples/{coupleId}.status = "ARCHIVED"` yapılır.
   - Her iki kullanıcının `users/{uid}.coupleId = ""` olarak sıfırlanır.
   - Kolyelerin sahipliği sahiplerinde kalır; istenirse daha sonra yeni bir eşleşmede kullanılabilir.

---

## 5. Günlük Çift Etkileşimi Akışları

### 5.1 Kalp Atışı / Dürtme (`Pulse`) ve Ruh Hali (`Mood`)

```mermaid
flowchart LR
    Trigger["Biz Ekranı Butonu / Widget / Kendi Kolye Dokunuşu"] --> Pick["Pulse Tipi Seç (Kalp Atışı, Özledim, Sarılma, Düşünüyorum)"]
    Pick --> Write["Firestore: /couples/{id}/pulses/{pulseId} oluştur"]
    Write --> HapticLocal["Gönderen cihazda kısa onay titreşimi"]
    Write --> PartnerListen["Partner canlı dinleyici / FCM bildirimi"]
    PartnerListen --> HapticPartner["Partner cihazda özel VibrationEffect kalp atışı ritmi"]
    HapticPartner --> ReadAck["Partner açınca readAt = serverTimestamp (tek seferlik)"]
```

- **Ruh Hali (`Mood`):** Kullanıcı `HAPPY`, `MISSING_YOU`, `HUG`, `TIRED`, `BUSY`, `LOVE` arasından seçim yapar → `users/{uid}.mood` ve `moodUpdatedAt` güncellenir → Partnerin **Biz** ekranı ve **Glance** widget'ı anlık güncellenir.

### 5.2 Gizli Not (`requireNfcReveal`) ve Zaman Kapsülü

```mermaid
stateDiagram-v2
    [*] --> Created: Yazar notu veya kapsülü oluşturur
    Created --> NoteFlow: Gizli Not (requireNfcReveal = true)
    Created --> CapsuleFlow: Zaman Kapsülü (DATE / SCAN_COUNT)

    state "Gizli Not (NFC Kilitli)" as NoteFlow {
        [*] --> AwaitingNfc: payload/content ayrı saklanır
        AwaitingNfc --> NfcVerified: Partner kolyeyi okutur (Cloud Run doğrular)
        NfcVerified --> Opened: nfcUnlockedAt yazılır ve açılır
        Opened --> [*]
    }

    state "Zaman Kapsülü" as CapsuleFlow {
        [*] --> Locked: Sadece başlık ve geri sayım görünür
        Locked --> Unlocked: Tarih veya okutma hedefi doldu
        Unlocked --> Revealed: Partner payload/content okur
        Revealed --> [*]
    }
```

### 5.3 Günlük Soru (`daily_answers` — Blind Reveal) & Ortak Anılar

1. Her gün tek bir ortak soru gösterilir (`questionId` ör. `2026-12-29`).
2. Kullanıcı kendi yanıtını deterministic `{questionId}_{uid}` ID'si ile yazar.
3. Partner henüz yazmadıysa veya kullanıcı kendisi yazmadıysa karşı tarafın yanıtı Firestore kuralları gereği **gizlidir** (`PERMISSION_DENIED` durumu UI'da *"Partnerinin cevabı kilitli — önce sen yanıtla"* şeklinde nazikçe gösterilir).
4. İki taraf da yanıtladığında iki cevap birden altın bir açılış animasyonuyla görünür olur ve `streakCount` sunucu tarafından güncellenir.
5. **Ortak Zaman Tüneli (`timeline`):** Başlık, açıklama, fotoğraf URL listesi (en fazla 10), etiket (en fazla 10) ve şarkı bağlantısı.
6. **Hayal Panosu (`wishes`):** Her iki partner yeni madde ekleyebilir ve mevcut maddeleri tamamlandı (`completed`) olarak işaretleyebilir; başlık/not düzenleme ve silme yalnızca ekleyen kişiye aittir.

---

## 6. Kayıp / Çalıntı Kolye Modu (`Lost & Found`)

```mermaid
flowchart TD
    OwnerMenu["Kolyem → Kayıp Modu"] --> Toggle["'Kolyem Kayıp' Anahtarını Aç"]
    Toggle --> Msg["Güvenli Mesaj Gir (ör. 'Bulan lütfen şu e-postaya yazsın')"]
    Msg --> Save["Firestore: lostModeEnabled=true, lostMessage güncelle"]
    Save --> Finder["Başka Biri Kolyeyi Okutur"]
    Finder --> FinderView["Lost & Found Ekranı (Sahibin mesajı + Neckplace Destek Linki)"]
    FinderView --> Privacy["Sahibin özel bilgileri (email/isim/partner) ASLA gösterilmez"]
    OwnerMenu --> Recover["Kolye Bulundu → Kayıp Modunu Kapat (status: ACTIVE)"]
```

- Eğer kolye üretici/destek tarafından çalıntı olarak işaretlenirse `status = "LOCKED"` yapılır; sahibi dahil istemci tarafından hiçbir alan değiştirilemez.

---

## 7. Hata & Kenar Durumları Matrisi

| Durum | Algılama Noktası | Kullanıcıya Gösterilen Deneyim |
| :--- | :--- | :--- |
| **Cihazda NFC donanımı yok** | `NfcAdapter.getDefaultAdapter() == null` | Bilgilendirme kartı; QR kod, davet kodu ve tüm çift özellikleri kullanılabilir kalır |
| **NFC ayarlardan kapalı** | `!nfcAdapter.isEnabled` | Tek dokunuşla Android NFC ayarlarını açan (`ACTION_NFC_SETTINGS`) şık uyarı ekranı |
| **Okuma yarıda kesildi** | NFC TagLostException | "Kolyeyi 1 saniye daha sabit tut" mikro animasyonu + hafif uyarı titreşimi |
| **İnternet yok** | Network callback / offline state | Anılar ve önbellekteki notlar çevrimdışı açılır; taslaklar `WorkManager` kuyruğuna alınır; NFC doğrulama internet gelince tekrarlanır |
| **Sahte / yabancı NFC etiketi** | Cloud Run imza/seri kontrolü | "Bu etiket doğrulanmış bir Neckplace kolyesi değil" uyarısı + destek bağlantısı |
| **Başkasına kayıtlı kolye** | Cloud Run `ALREADY_CLAIMED` | Sahip bilgisi paylaşılmadan güvenli uyarı + hediye/devir destek rehberi |
| **Partner henüz günlük soruyu yanıtlamadı** | `daily_answers` `PERMISSION_DENIED` | Hata değil normal akış olarak "Partnerin yanıtladığında açılacak" kartı |
| **Kilitli kapsül henüz açılmadı** | `unlockAt` / `totalScanCount` | Geri sayım halkası veya "X okutma kaldı" ilerleme çubuğu |
| **Arşivlenmiş çift** | `status == "ARCHIVED"` | Kullanıcı tekli moda döner; yeni eşleştirme seçenekleri gösterilir |

---

## 8. Ekran Envanteri (MVP V1.0)

| Grup | Ekranlar |
| :--- | :--- |
| **Giriş & Kurulum** | Splash, Onboarding (3 slayt), Giriş (`Google Sign-In`), Profil Kurulumu |
| **NFC & Kolye** | NFC Tarama (animasyonlu), Debug NFC Simülatörü *(yalnızca debug)*, Kolye Kayıt / Sertifika Önizleme, Kolyem (Dijital Sertifika & Bakım), Kayıp Modu Ayarları, Lost & Found Görünümü, Hata/Geçersiz Etiket Ekranı |
| **Çift & Eşleştirme** | Eşleşme Merkezi (Ritüel / QR / Davet Kodu), QR Tarayıcı, Yıldönümü & Tema Kurulumu, **Biz** Ana Dashboard |
| **Anlık Bağ & Anılar** | Pulse Gönder/Al Modalı, Ruh Hali Seçici, Gizli Not Listesi & Oluşturucu, Zarf/NFC Reveal Ekranı, Zaman Kapsülleri, Anı Zaman Tüneli & Detay, Günlük Soru, Hayal Panosu / İstek Listesi |
| **Ayarlar & Sistem** | Hesap & Profil, Bildirim & Titreşim Kanalları, Güvenlik & Biyometrik Kilit, Dil (TR/EN), Bağlantıyı Sonlandır / Veri Dışa Aktar / Hesap Silme, Ana Ekran Widget Ayarları |

---

## 9. Sıradaki Adım (Gün 3)

- **Issue #3:** Bu akışlardaki tüm sunucu çağrıları için açık Cloud Run API kontratını (`docs/API_CONTRACT.md`) hazırlamak ve `NTAG215` → `NTAG 424 DNA` genişleme noktasını kesinleştirmek.
