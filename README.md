# Neckplace — Android NFC Çift Kolye Uygulaması

**Neckplace**, markanın NFC çipli kolyelerini uygulamaya kaydeden, klon korumalı donanım doğrulaması sunan ve sevgililerin fiziksel bir takı üzerinden günlük duygusal bağ kurmasını sağlayan Android öncelikli mobil uygulamadır.

> İlerleme Durumu: **Gün 45 / 45 tamamlandı — `v1.0.0` yayına hazır!** 🎉 (Tüm 7 faz tamamlandı)

## Telefonuna Kur (İndirilebilir Debug APK)

Her push ve PR sonrasında GitHub Actions otomatik olarak kurulabilir bir debug **APK** üretir:
1. GitHub'da **Actions → Android CI** sekmesine gir.
2. Son yeşil çalıştırmayı aç ve **Artifacts → `neckplace-debug-apk`** dosyasını indir.
3. Zip içindeki `app-debug.apk` dosyasını Android telefonunda kur ("Bilinmeyen kaynaklardan yükleme" izniyle).

> **İmzalı Tam Sürüm APK & AAB (GitHub Release Assets):** Release keystore secret'ları eklendiğinde `.github/workflows/release.yml` her `v*` etiketinde (veya manuel **Run workflow** ile `v1.0.0` için) `neckplace-vX.Y.Z-release.apk`, `.aab` ve `mapping.txt` dosyalarını doğrudan Release **Assets** kısmına yükler. Adımlar: [docs/RELEASE_KEYSTORE_GUIDE.md](docs/RELEASE_KEYSTORE_GUIDE.md).

## Kesinleşen Mimari ve Ürün Kararları

| Alan | Karar |
| :--- | :--- |
| **Platform** | Android (Kotlin `2.0.21` + Jetpack Compose + Material 3 + Hilt + Gradle Version Catalog) |
| **Modüller** | `:app`, `:core:model`, `:core:ui`, `:core:nfc`, `:core:database`, `:core:network` |
| **Backend (Ücretsiz)** | Google Cloud Starter Tier / Firebase (`utopian-pipe-2tpdm`, `europe-west2`) — Auth (Google Sign-In), Firestore (`neckplace-db`, free tier), Security Rules, ileride sunucu tarafı doğrulama için Cloud Run |
| **NFC Donanım** | Prototip: `NTAG213 / 215 / 216` (otomatik boyut tanıma) + Debug NFC Simülatörü → Üretim: `NTAG 424 DNA` (SUN / AES-128) |
| **Satış / Kayıt Modeli** | Hem çift seti (iki eş kolye) hem tekli kolye kaydı + sonradan eşleştirme (QR / davet kodu / NFC) |
| **Tasarım Dili** | Lüks & karanlık minimalizm (siyah/obsidyen zemin, şampanya/altın, gümüş vurgular, ince parıltılar) |

## Firebase Kurulum Özeti (Fatura Hesabı Gerekmez)

- **Proje:** `utopian-pipe-2tpdm` (`Starter Tier`, bölge: `europe-west2`)
- **Android Uygulaması:** `com.neckplace.app` (`app/google-services.json` yerel olarak hazır; örnek şablon: [app/google-services.json.example](app/google-services.json.example))
- **Firestore Veritabanı:** `neckplace-db` (Enterprise, `freeTier: true` / `freeTierLimited: true`)
- **Kimlik Doğrulama:** Firebase Auth — Google Sign-In etkin
- **Veri Modeli & Kurallar:** [firebase-blueprint.json](firebase-blueprint.json) ve [firestore.rules](firestore.rules) (bağımsız denetimden `4/5` alarak `neckplace-db` üzerine yayınlandı)

> Not: `prodbyspei/neckplace` herkese açık bir repo olduğu için `app/google-services.json` ve `firebase-applet-config.json` dosyaları git dışında tutulur. CI derlemeleri gizli config olmadan da çalışacak şekilde yapılandırıldı.

## Derleme ve Test

```bash
./gradlew testDebugUnitTest :core:model:test :app:compileDebugAndroidTestKotlin :app:assembleDebug
```

## Dokümantasyon

- [Yol Haritası (45 Günlük Plan)](docs/ROADMAP.md)
- [Gün 1 Kararları & MVP / V2 Kapsamı](docs/DECISIONS.md)
- [Gün 2 Kullanıcı Akışları & Ekran Haritası](docs/USER_FLOWS.md)
- [Gün 3 Veri Modeli İncelemesi & Cloud Run API Kontratı](docs/API_CONTRACT.md)
- [Gün 4 Tasarım Sistemi & Wireframe'ler](docs/DESIGN_SYSTEM.md)
- [Gün 41 Otomatik Test Rehberi](docs/TESTING.md)
- [Gün 42 Gerçek Cihaz & NFC Saha Test Rehberi](docs/FIELD_TEST_GUIDE.md)
- [Gün 43 Üretim & Marka Hazırlığı Rehberi](docs/PRODUCTION_BRAND_GUIDE.md)
- [Gün 44 Gizlilik Politikası (KVKK & GDPR)](docs/PRIVACY_POLICY.md)
- [Gün 44 Google Play Mağaza Hazırlığı](docs/PLAY_STORE_LISTING.md)
- [Gün 44 Release Keystore & R8 Rehberi](docs/RELEASE_KEYSTORE_GUIDE.md)
- [Gün 45 Kapalı Test & V1.0 Çıkış Rehberi](docs/CLOSED_TESTING_AND_V1_RELEASE.md)
- [V2 Ürün Backlog Planı](docs/V2_BACKLOG.md)
- [Sürüm Geçmişi (CHANGELOG)](CHANGELOG.md)

## Çalışma Düzeni

Her gün küçük, odaklı ve test edilebilir 1 adım tamamlanır. Gün sonunda `docs/ROADMAP.md` güncellenir ve ilgili değişiklikler temiz bir commit ile kaydedilir.
