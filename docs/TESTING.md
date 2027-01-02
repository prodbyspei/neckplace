# Neckplace — Otomatik Test Rehberi (Gün 41)

Bu doküman, Neckplace Android projesindeki birim testleri (`src/test`) ve Compose UI instrumentasyon testlerini (`src/androidTest`) nasıl çalıştıracağınızı ve CI raporlarını nasıl okuyacağınızı özetler.

## 1. Test Katmanları

| Katman | Konum | Çalışma Ortamı | Kapsam |
| :--- | :--- | :--- | :--- |
| **Domain & Sözleşmeler** | `core/model/src/test` | JVM (CI'da çalışır) | Modeller, hata sınıfları, varsayılanlar |
| **NFC Motoru & Parser** | `core/nfc/src/test` | JVM (CI'da çalışır) | `NTAG213/215/216/424`, URI sınır durumları, AAR, App Links, simülatör |
| **Çevrimdışı Depolama & Widget** | `core/database/src/test` | JVM (CI'da çalışır) | SQLite kuyruk politikaları, `MemoryInteractionPolicy` kodlama/çözme, widget |
| **Ağ, Firestore Mapper & KVKK** | `core/network/src/test` | JVM (CI'da çalışır) | Cloud Run JSON, Firestore mapper'lar, erişilebilirlik/WCAG 2.1, güvenlik |
| **Tema & Renk Çözümleyici** | `core/ui/src/test` | JVM (CI'da çalışır) | Materyal vurgu rengi çözümleme (`GOLD/SILVER/ROSE_GOLD/OBSIDIAN`) |
| **Uygulama Akış Politikaları** | `app/src/test` | JVM (CI'da çalışır) | `AuthRoutingPolicy`, `ClaimWizardPolicy`, `LostAndTransferPolicy`, uçtan uca akış |
| **Compose UI Testleri** | `app/src/androidTest` | Android cihaz / emülatör (CI'da derlenir) | `HomeScreen` (eşleşmemiş/eşleşmiş), `BiometricLockOverlay`, `OnboardingAuthScreen` |

## 2. Yerel Komutlar

### Tüm JVM birim testlerini çalıştırma ve UI testlerini derleme
```bash
./gradlew testDebugUnitTest :core:model:test :app:compileDebugAndroidTestKotlin :app:assembleDebug
```

### Compose UI instrumentasyon testlerini bağlı gerçek cihaz veya emülatörde çalıştırma
```bash
./gradlew :app:connectedDebugAndroidTest
```

> Not: `NeckplaceCoreScreensUiTest`, ekran metinlerini doğrudan `R.string.*` kaynaklarından çözdüğü için hem Türkçe hem İngilizce sistem dillerinde çalışır.

## 3. GitHub Actions CI Raporu

Her push ve Pull Request'te `.github/workflows/android-ci.yml`:
1. Tüm modüllerde JVM birim testlerini çalıştırır.
2. `:app:compileDebugAndroidTestKotlin` ile Compose UI testlerinin derlenebilirliğini doğrular.
3. `Publish unit test summary` adımıyla modül bazlı **Tests / Passed / Failures/Errors / Skipped / Time (s)** tablosunu Actions **Summary** sekmesine yazar.
4. `neckplace-debug-apk` artifact'ını üretir ve `apksigner` SHA-1 parmak izini doğrular.

## 4. Bir Sonraki Adım (Gün 42)

Gün 42'de bu Compose UI testleri ve manuel NFC saha senaryoları gerçek Android telefonlarda (farklı kılıf kalınlıkları, kilitli ekran, pil tasarrufu modları) doğrulanacaktır.
