# Neckplace — Kapalı Test & V1.0 Çıkış Rehberi (Gün 45)

Bu doküman, **`v1.0.0` (`versionCode = 2`)** sürümünü Google Play Console üzerinden **Internal / Closed Testing** kanalına dağıtmak ve üretime taşımak için gereken son kontrol listesidir.

## 1. Yayın Öncesi Sıfır Maliyet Doğrulama Listesi
- [x] `app/build.gradle.kts` sürümü `versionName = "1.0.0"`, `versionCode = 2`.
- [x] R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) ve `app/proguard-rules.pro` CI üzerinde `:app:assembleRelease` ile doğrulandı.
- [x] 179/179 birim testi geçti ve Compose UI testleri (`:app:compileDebugAndroidTestKotlin`) derlendi.
- [x] Canlı `firestore.rules` (`neckplace-db`, ruleset `9f4ee93a`) bağımsız güvenlik denetiminden **`4/5`** ile geçti.
- [ ] Kişisel yükleme anahtarı (`neckplace-upload.jks`) yerel bilgisayarda oluşturuldu ve 2 yerde yedeklendi (`docs/RELEASE_KEYSTORE_GUIDE.md`).
- [ ] Google Play App Signing **SHA-256** değeri Firebase (`utopian-pipe-2tpdm`) ve `https://neckplace.app/.well-known/assetlinks.json` dosyasına eklendi.
- [ ] Gizlilik politikası (`docs/PRIVACY_POLICY.md`) herkese açık HTTPS URL'de yayınlandı (ör. GitHub Pages / Cloudflare Pages).

## 2. Google Play Internal & Closed Testing Dağıtımı

1. İmzalı `.aab` dosyasını üretin:
   ```bash
   ./gradlew :app:bundleRelease
   ```
   Çıktı: `app/build/outputs/bundle/release/app-release.aab`
2. **Play Console → Testing → Internal Testing** kanalında ilk sürümü oluşturun ve çekirdek ekiple smoke-test yapın.
3. Ardından **Closed Testing** kanalına yükseltin. *(Bireysel Google Play geliştirici hesaplarında üretim erişimi açılmadan önce en az **12 test kullanıcısının 14 gün boyunca** kesintisiz katılımı gerekir.)*
4. **Android Vitals** (ücretsiz) sekmesinden çökme ve ANR oranlarını izleyin; hedef: `< %1` çökme, `< %0.47` ANR.

## 3. Yayın Günü Smoke-Test Listesi (Gerçek Cihaz)
- [ ] Google Sign-In giriş ve çıkış sorunsuz.
- [ ] Fiziksel `NTAG213` etiketi okutma → doğrulama / dijital sertifika açılıyor.
- [ ] İki hesap davet kodu / `/pair?code=` ile eşleşiyor ve **Biz** ekranı canlı güncelleniyor.
- [ ] Pulse (titreşim + bildirim) ve Ruh Hali (Mood) karşı cihaza ulaşıyor.
- [ ] NFC ile açılan gizli not, zaman kapsülü ve zaman tüneli çalışıyor.
- [ ] Ana ekran Glance widget'ı "Seni Düşünüyorum" butonu R8 release derlemesinde çökmeden çalışıyor.
- [ ] Biyometrik kilit arka plana atıp dönünce aktif oluyor.
- [ ] Uçak modunda kuyruğa alınan taslak bağlantı gelince otomatik gönderiliyor.

## 4. Geri Alma (Rollback) & Hotfix Prosedürü
- Kritik sorun görülürse Play Console'da **Halt Rollout** ile kademeli yayını hemen durdurun.
- `main` üzerinden hotfix branch açın, `versionCode` değerini `+1` artırın (`3`), CI + R8 doğrulamasından geçirip yeni `.aab` yükleyin.
