# Neckplace — Tasarım Sistemi ve Ekran Wireframe'leri (Gün 4)

> İlgili Issue: [#4 — Lüks karanlık minimalist tasarım sistemi ve temel wireframe'ler](https://github.com/prodbyspei/neckplace/issues/4)  
> İlgili Dokümanlar: [DECISIONS.md](DECISIONS.md) · [USER_FLOWS.md](USER_FLOWS.md)

**Estetik Yön:** *Obsidyen & Değerli Metal* — İnce takı işçiliğini yansıtan derin karanlık yüzeyler, `1dp` metalik saç teli çerçeveler, zarif serif vurgu başlıkları ve kolyeye dokunulduğunda canlanan sıcak parıltılar.

---

## 1. Renk Token'ları ve 3 Dinamik Tema Varyantı

Tüm temalar `Couple.sharedTheme` enum değerleriyle birebir eşleşir ve koyu zemin üzerinde okunabilirlik önceliklendirilir.

### 1.1 Ortak Yüzey & Metin Token'ları

| Token (`:core:ui`) | Hex | Kullanım |
| :--- | :--- | :--- |
| `ObsidianVoid` | `#070709` | Tam ekran parıltı/tarama arkası |
| `ObsidianBackground` | `#0B0B0E` | Ana ekran zemini |
| `ObsidianSurface` | `#14141A` | Kart, bottom sheet ve liste yüzeyleri |
| `ObsidianSurfaceElevated` | `#1C1C24` | Seçili kart, modal ve chip yüzeyleri |
| `HairlineSubtle` | `#262630` | Standart ince ayraç / çerçeve (`1dp`) |
| `IvoryPrimary` | `#F5F2EB` | Ana başlıklar ve gövde metni |
| `StoneSecondary` | `#A8A39A` | İkincil açıklamalar, zaman bilgisi |
| `AshMuted` | `#8C8880` | İpucu / pasif etiketler |
| `SuccessSage` | `#7CC4A4` | Doğrulandı rozeti, aktif bağlantı |
| `ErrorCrimson` | `#E56B6F` | Hata, kilitli / geçersiz etiket uyarısı |

### 1.2 Tema Vurgu Varyantları (`sharedTheme`)

| Varyant | `primary` | `primaryContainer` | `glow` | `borderAccent` | Karakter |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`OBSIDIAN_GOLD`** *(Varsayılan)* | `#D4AF7A` | `#2B2318` | `#D4AF7A` (`28%`) | `#6B583B` | Şampanya altın, sıcak lüks |
| **`SILVER_MOON`** | `#C9CDD4` | `#202329` | `#C9CDD4` (`24%`) | `#5A606B` | Fırçalanmış gümüş, sakin modern |
| **`ROSE_QUARTZ`** | `#E0A8B8` | `#2B1F24` | `#E0A8B8` (`26%`) | `#6E4E58` | Romantik rose gold, yumuşak parıltı |

### 1.3 Ölçülmüş WCAG AA/AAA Kontrast Doğrulaması

| Ön Plan / Arka Plan | Kontrast | Sonuç |
| :--- | :---: | :---: |
| `#F5F2EB` on `#0B0B0E` (ana metin) | **17.6:1** | AAA |
| `#C9CDD4` on `#0B0B0E` (Silver Moon vurgu) | **12.3:1** | AAA |
| `#E0A8B8` on `#0B0B0E` (Rose Quartz vurgu) | **9.8:1** | AAA |
| `#D4AF7A` on `#0B0B0E` (Obsidian Gold vurgu) | **9.6:1** | AAA |
| `#0B0B0E` on `#D4AF7A` (ana buton metni) | **9.6:1** | AAA |
| `#7CC4A4` on `#0B0B0E` (başarı rozeti) | **9.6:1** | AAA |
| `#D4AF7A` on `#14141A` (kart içi altın vurgu) | **8.9:1** | AAA |
| `#A8A39A` on `#0B0B0E` (ikincil metin) | **7.8:1** | AAA |
| `#A8A39A` on `#14141A` (kart içi ikincil metin) | **7.3:1** | AAA |
| `#E56B6F` on `#0B0B0E` (hata / uyarı) | **6.2:1** | AA+ |
| `#8C8880` on `#14141A` (pasif etiket) | **5.2:1** | AA |

---

## 2. Tipografi Ölçeği (Jetpack Compose `Typography`)

- **Editorial Serif** (`Cormorant Garamond` / sistem yedeği `FontFamily.Serif`): Yalnızca marka adı, ekran başlığı ve büyük gün sayacında kullanılır.
- **UI Sans** (`Inter` / sistem yedeği `FontFamily.SansSerif`): Okunabilir gövde metinleri, sertifika verileri, butonlar ve listeler.

| Stil | Font | Boyut / Satır Yüksekliği | Ağırlık | Harf Aralığı | Kullanım |
| :--- | :--- | :---: | :---: | :---: | :--- |
| `displayLarge` | Serif | `48sp / 54sp` | Regular | `-0.5sp` | "342 Gün" büyük sayaç |
| `headlineLarge` | Serif | `30sp / 36sp` | Medium | `0.2sp` | Ekran başlığı ("Kolyem", "Biz") |
| `titleMedium` | Sans | `18sp / 24sp` | SemiBold | `0.1sp` | Kart başlıkları, modal başlığı |
| `bodyLarge` | Sans | `16sp / 24sp` | Regular | `0.15sp` | Ana gövde metni, gizli notlar |
| `bodyMedium` | Sans | `14sp / 20sp` | Regular | `0.2sp` | Liste alt başlığı, sertifika satırı |
| `labelLarge` | Sans | `14sp / 20sp` | Medium | `0.6sp` | Birincil buton metni |
| `labelSmall` | Sans | `11sp / 14sp` | Medium | `1.2sp` | Üst büyük harf etiket (`NECKPLACE`) |

---

## 3. Boşluk, Köşe Yarıçapı ve Çerçeve Token'ları

- **Boşluk Ölçeği (4dp tabanlı):** `xs=4dp`, `sm=8dp`, `md=12dp`, `lg=16dp`, `xl=24dp`, `xxl=32dp`, `section=40dp`.
- **Köşe Yarıçapları:** `Chip=999dp`, `Button=14dp`, `Card=20dp`, `CertificateCard=24dp`, `BottomSheet=28dp`.
- **Ekran Kenar Boşluğu:** Standart `20dp` yatay padding; alt menü güvenli alanı + `16dp` nefes boşluğu.
- **Derinlik İlkesi:** Ağır gölge kullanılmaz; katman ayrımı `ObsidianBackground` → `ObsidianSurface` → `1dp HairlineSubtle` (ve seçili/öne çıkan kartlarda `1dp borderAccent`) ile sağlanır.

---

## 4. Hareket & Dokunsal (Haptic) Geri Bildirim Sistemi

| Etkileşim | Animasyon | Android `VibrationEffect` (ms / genlik) |
| :--- | :--- | :--- |
| **NFC Tarama Bekleme** | 3 eş merkezli ince metalik halka, `2400ms` yumuşak nefes/büyüme döngüsü | Yok |
| **NFC Başarılı Okutma** | Halka altın parıltıya toplanır (`320ms`, `FastOutSlowIn`) | Tek tok dokunuş (`[0, 35]`, genlik `180`) |
| **Kalp Atışı (`Pulse`)** | Buton etrafında çift dalga yayılımı (`900ms`) | Çift vuruş: `[0, 60, 90, 90]` (`0, 220, 0, 170`) |
| **Kapsül / Gizli Not Açılışı** | Işık sızıntılı zarf açılışı + metin fade-in (`650ms`) | Hafif yükselen titreşim (`[0, 25, 60, 45]`) |
| **Hata / Geçersiz Etiket** | `4dp` yatay sarsılma (`220ms`) | Kısa çift uyarı (`[0, 40, 60, 40]`) |

---

## 5. Temel Bileşen Envanteri (`:core:ui`)

| Bileşen | Açıklama |
| :--- | :--- |
| `NeckplacePrimaryButton` | Dolu metalik vurgu rengi (`primary`), koyu metin (`#0B0B0E`), `54dp` yükseklik |
| `NeckplaceSecondaryButton` | Şeffaf zemin, `1dp borderAccent` çerçeve, vurgu rengi metin |
| `NeckplaceMetalCard` | `ObsidianSurface` zemin, `20dp` köşe, ince `1dp` metalik hairline sınır |
| `PulseGlowRing` | `Compose Canvas` ile çizilen konsantrik parıltı ve kalp atışı dalga bileşeni |
| `CertificateHeroCard` | Kolye silueti, seri no ve "Verified" rozetli saten metal dijital sertifika |
| `MoodChip` | Partner veya kullanıcı ruh halini gösteren küçük nokta + metin rozeti |
| `CountdownArc` | Zaman kapsülü veya yıldönümü için ince dairesel ilerleme yayı |
| `NeckplaceBottomBar` | 4 sekme (`Biz`, `Kolyem`, `Anılar`, `Ayarlar`) + ince üst çizgi |

---

## 6. Ana 5 Ekran Wireframe'leri (MVP V1.0)

### 6.1 Biz (Ana Dashboard)
```text
+--------------------------------------+
| NECKPLACE                             |
| Biz                         [Bell]   |
+--------------------------------------+
|                                      |
|             342 Gün                  |  <- displayLarge (Serif, Gold)
|       Birlikte Geçen Zaman           |
|          ( • Özledim )               |  <- MoodChip (partner canlı)
|                                      |
|              (~~~)                   |
|             ( /\/ )                  |  <- PulseGlowRing (dokun -> Pulse)
|              (~~~)                   |
|       "Seni düşünüyorum gönder"      |
|                                      |
|  +---------------+ +---------------+ |
|  | Son Bağlantı  | | Bekleyen Not  | |
|  | 12 dk önce    | | 1 NFC kilitli | |
|  +---------------+ +---------------+ |
|                                      |
|  +---------------------------------+ |
|  | Günün Sorusu          Seri: 14  | |
|  | "İlk buluşmamızda ne hissettin?"| |
|  | [ Yanıtla -> ]                  | |
|  +---------------------------------+ |
+--------------------------------------+
| [Biz*]  [Kolyem]  [Anılar]  [Ayarlar]|
+--------------------------------------+
```

### 6.2 NFC Tarama (Tam Ekran Ritüel)
```text
+--------------------------------------+
| [X]         Neckplace          [?]   |
|             NFC CONNECT              |
|                                      |
|            . - ~ ~ - .               |
|         . '   (o)     ' .            |  <- Konsantrik altın halkalar
|        :     / V \       :           |     + minimalist kolye çizgisi
|         ' .   \_/     . '            |
|            ' - _ _ - '               |
|                                      |
|       Kolyeni telefona               |  <- headlineLarge (Serif)
|           yaklaştır                  |
|   Telefonun üst arka kısmına dokun   |
|                                      |
|          ( • Taranıyor... )          |
|                                      |
|   [ Debug Simülatör (yalnız DEBUG) ] |
+--------------------------------------+
```

### 6.3 Kolyem (Dijital Sertifika & Kayıp Modu)
```text
+--------------------------------------+
| Kolyem                    [Tara +]   |
| Dijital Sertifika                    |
+--------------------------------------+
| +----------------------------------+ |
| |        [Kolye Silueti]           | |  <- CertificateHeroCard
| |      NECKPLACE OFFICIAL           | |
| +----------------------------------+ |
|                                      |
| Model                Silver Heart v1 |
| Seri Numarası        NP-2026-000123  |
| Çip Türü                   NTAG 424  |
| Orijinallik            [✓ Doğrulandı]|
| Toplam Okutma                     42 |
| ------------------------------------ |
| [ Kayıp Modu              (   o ) ]  |  <- lostModeEnabled toggle
|   Bulan kişiye güvenli mesaj göster  |
| ------------------------------------ |
| [ Not Bırak ]       [ Bakım Rehberi ]|
+--------------------------------------+
| [Biz]  [Kolyem*]  [Anılar]  [Ayarlar]|
+--------------------------------------+
```

### 6.4 Anılar (Zaman Tüneli / Kapsüller / Hayal Panosu)
```text
+--------------------------------------+
| Anılar                      [Ekle +] |
| [Tünel*]  [Kapsüller]  [İstekler]    |  <- İnce alt çizgili sekme
+--------------------------------------+
| +----------------------------------+ |
| | [Fotoğraf Kapak]                 | |
| | Kapadokya Gün Doğumu             | |
| | 14 Eyl 2026 · #seyahat           | |
| | [♫ Günün şarkısı]                | |
| +----------------------------------+ |
|                                      |
| +----------------------------------+ |
| | 🔒 Kilitli Kapsül (14 Şub 2027)  | |
| | "Yıldönümümüz için..."  [47 gün] | |
| +----------------------------------+ |
|                                      |
| +----------------------------------+ |
| | ✉ NFC Kilitli Gizli Not          | |
| | Açmak için kolyeni okut ->       | |
| +----------------------------------+ |
+--------------------------------------+
| [Biz]  [Kolyem]  [Anılar*]  [Ayarlar]|
+--------------------------------------+
```

### 6.5 Ayarlar (Profil, Tema, Güvenlik, Gizlilik)
```text
+--------------------------------------+
| Ayarlar                              |
+--------------------------------------+
| [Avatar]  Deniz                      |
|           Çift Bağı: Aktif           |
+--------------------------------------+
| GÖRÜNÜM                              |
|  Tema        [Obsidian Gold >]       |  <- 3 metalik tema seçici
|  Dil                  [TR / EN]      |
|                                      |
| BİLDİRİM & GÜVENLİK                  |
|  Kalp Atışı Titreşimi    [ •=== ]    |
|  Biyometrik Kilit        [ ===• ]    |
|  Widget Ayarları            [ > ]    |
|                                      |
| ÇİFT & GİZLİLİK                      |
|  Özel Günleri Düzenle       [ > ]    |
|  Verilerimi Dışa Aktar      [ > ]    |
|  Bağlantıyı Sonlandır       [ > ]    |
|  Hesabı Sil (KVKK)          [ > ]    |
+--------------------------------------+
| [Biz]  [Kolyem]  [Anılar]  [Ayarlar*]|
+--------------------------------------+
```

---

## 7. Sıradaki Adım (Gün 5)

- **Issue #5:** Bu tasarım token'larını barındıracak modüler Android proje iskeletini (`gradle/libs.versions.toml`, `:app`, `:core:ui`, `:core:model`, `:core:nfc`, `:core:database`, `:core:network`, Hilt ve GitHub Actions CI) kurmak.
