# Neckplace — Release Keystore, GitHub Release & R8 Rehberi (Gün 44)

> **Güvenlik Uyarısı:** Üretim `*.jks` / `*.keystore` ve `keystore.properties` dosyalarını **asla** GitHub reposuna yüklemeyin (`.gitignore` içinde engellenmiştir).

## 1. Upload Keystore Oluşturma (Yerel Bilgisayar)

```bash
keytool -genkeypair -v \
  -keystore neckplace-upload.jks \
  -storetype JKS \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias neckplace-upload
```

Oluşturduktan sonra **2 ayrı güvenli yerde** yedekleyin (ör. şifre yöneticisi + çevrimdışı disk). Kaybolursa mevcut kullanıcıların ve Play Store uygulamasının güncelleme anahtarı kaybedilebilir.

## 2. SHA-1 ve SHA-256 Parmak İzlerini Alma (Firebase & App Links İçin)

```bash
keytool -list -v -keystore neckplace-upload.jks -alias neckplace-upload | grep -E "SHA1:|SHA256:"
```

Bu parmak izlerini şu 2 yere ekleyin:
1. **Firebase Console** (`utopian-pipe-2tpdm` → `com.neckplace.app` → *SHA certificate fingerprints*): Google Sign-In'in **imzalı tam sürüm APK'da** çalışması için **SHA-1 ve SHA-256** zorunludur.
2. **Google Play App Signing & `assetlinks.json`:** Play Console'da **Play App Signing** etkinse, Google'ın ürettiği **App Signing Key SHA-256** değerini de Firebase'e ve `https://neckplace.app/.well-known/assetlinks.json` dosyasına ekleyin.

## 3. GitHub Actions ile Otomatik İmzalı APK & AAB Yayınlama

[.github/workflows/release.yml](../.github/workflows/release.yml) dosyası her `v*` etiketinde (veya manuel çalıştırmada) imzalı **`neckplace-vX.Y.Z-release.apk`**, **`neckplace-vX.Y.Z-release.aab`** ve **`neckplace-vX.Y.Z-mapping.txt`** dosyalarını doğrudan GitHub Release **Assets** bölümüne yükler.

### Keystore'u tek satır Base64'e çevirme
- **macOS / Linux:**
  ```bash
  base64 -w 0 neckplace-upload.jks   # macOS'ta: base64 -i neckplace-upload.jks | tr -d '\n'
  ```
- **Windows (PowerShell):**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("neckplace-upload.jks")) | Set-Clipboard
  ```

### Eklenecek GitHub Secrets
GitHub reposunda **Settings → Secrets and variables → Actions → New repository secret**:

| Secret Adı | Değer |
| :--- | :--- |
| `GOOGLE_SERVICES_JSON_BASE64` | *(Mevcut — zaten tanımlı)* |
| `RELEASE_KEYSTORE_BASE64` | `neckplace-upload.jks` dosyasının tek satır Base64 çıktısı |
| `RELEASE_KEYSTORE_PASSWORD` | Keystore parolası (`storePassword`) |
| `RELEASE_KEY_ALIAS` | Anahtar adı (yukarıdaki örnekte: `neckplace-upload`) |
| `RELEASE_KEY_PASSWORD` | Anahtar parolası (`keyPassword`) |

### `v1.0.0` Assets Kısmına İmzalı Tam Sürüm APK Yükleme
1. Yukarıdaki 4 secret'ı ekleyin ve SHA-1/SHA-256'yı Firebase'e kaydedin.
2. GitHub'da **Actions → Signed Release APK & AAB → Run workflow** butonuna basın.
3. `tag` alanında **`v1.0.0`** bırakıp çalıştırın.
4. İş bitince **`v1.0.0` Release → Assets** altında şu 3 dosya hazır olur:
   - `neckplace-v1.0.0-release.apk` *(doğrudan telefona kurulabilir imzalı tam sürüm)*
   - `neckplace-v1.0.0-release.aab` *(Google Play Console'a yüklenecek paket)*
   - `neckplace-v1.0.0-mapping.txt` *(Android Vitals çökme çözümleme dosyası)*

## 4. Yerel Bilgisayarda İmzalı Bundle (`.aab`) Üretme

1. [app/keystore.properties.example](../app/keystore.properties.example) dosyasını `app/keystore.properties` olarak kopyalayıp kendi yol ve parolalarınızı girin.
2. Çalıştırın:
   ```bash
   ./gradlew :app:bundleRelease
   ```
   Çıktı: `app/build/outputs/bundle/release/app-release.aab` (R8 + `isShrinkResources = true` uygulanmış).

## 5. R8 / ProGuard Doğrulama Notları
`app/proguard-rules.pro` şu kritik sınıfları refleksiyon küçültmesine karşı korur:
- Glance `SendThinkingPulseAction` (`<init>()`) & `NeckplaceHomeWidgetReceiver`
- `OfflineSyncWorker` (`Context, WorkerParameters`)
- Hilt `@EntryPoint` arayüzleri (`OfflineSyncEntryPoint`, `NeckplaceWidgetEntryPoint`)
- `NeckplaceMessagingService`, `com.neckplace.core.model.**` enum/modelleri, Biometric & Credential Manager

## 6. Opsiyonel İzleme (Ücretsiz Kalmak İçin)
- Şu an sıfır maliyet hedefiyle **Crashlytics / Analytics SDK eklenmemiştir**.
- Play Console'daki yerleşik **Android Vitals** (ücretsiz çökme/ANR raporları) kapalı test ve V1.0 çıkışında doğrudan kullanılabilir.
