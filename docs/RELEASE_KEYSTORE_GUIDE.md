# Neckplace — Release Keystore & R8 Hazırlık Rehberi (Gün 44)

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

Oluşturduktan sonra **2 ayrı güvenli yerde** yedekleyin (ör. şifre yöneticisi + çevrimdışı disk).

## 2. SHA-1 ve SHA-256 Parmak İzlerini Alma

```bash
keytool -list -v -keystore neckplace-upload.jks -alias neckplace-upload | grep -E "SHA1:|SHA256:"
```

- Google Play Console'da **Play App Signing** etkinleştirildiğinde, Google'ın oluşturduğu **App Signing Key SHA-256** değerini de:
  1. Firebase Console (`utopian-pipe-2tpdm`, `com.neckplace.app`) ayarlarına ekleyin (Google Sign-In için zorunlu).
  2. `https://neckplace.app/.well-known/assetlinks.json` dosyasına ekleyin.

## 3. İmzalı Release Bundle (`.aab`) Üretme

1. [app/keystore.properties.example](../app/keystore.properties.example) dosyasını `app/keystore.properties` olarak kopyalayıp kendi yol ve parolalarınızı girin (veya `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` ortam değişkenlerini ayarlayın).
2. Aşağıdaki komutu çalıştırın:
   ```bash
   ./gradlew :app:bundleRelease
   ```
   Çıktı: `app/build/outputs/bundle/release/app-release.aab` (R8 + `isShrinkResources = true` uygulanmış).

## 4. R8 / ProGuard Doğrulama Notları
`app/proguard-rules.pro` şu kritik sınıfları refleksiyon küçültmesine karşı korur:
- Glance `SendThinkingPulseAction` (`<init>()`) & `NeckplaceHomeWidgetReceiver`
- `OfflineSyncWorker` (`Context, WorkerParameters`)
- Hilt `@EntryPoint` arayüzleri (`OfflineSyncEntryPoint`, `NeckplaceWidgetEntryPoint`)
- `NeckplaceMessagingService`, `com.neckplace.core.model.**` enum/modelleri, Biometric & Credential Manager

## 5. Opsiyonel İzleme (Ücretsiz Kalmak İçin)
- Şu an sıfır maliyet hedefiyle **Crashlytics / Analytics SDK eklenmemiştir**.
- Play Console'daki yerleşik **Android Vitals** (ücretsiz çökme/ANR raporları) kapalı test ve V1.0 çıkışında doğrudan kullanılabilir.
