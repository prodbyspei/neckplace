# Changelog

Tüm önemli Neckplace sürümleri bu dosyada kaydedilir.

## [1.0.0] — 2027-01-02 (45 Günlük Yol Haritası Tamamlandı)

### Faz 0 — Planlama & Kurulum (Gün 1–5)
- Kapsam kararları, kullanıcı akışları (`docs/USER_FLOWS.md`), veri modeli / API kontratı (`docs/API_CONTRACT.md`), tasarım sistemi (`docs/DESIGN_SYSTEM.md`), 6 modüllü Gradle iskeleti ve GitHub Actions `Android CI`.

### Faz 1 — Çekirdek Altyapı & NFC Motoru (Gün 6–12 + Tüm NTAG)
- `:core:ui`, `:core:model`, `:core:nfc` okuma/yazma motoru, App Links (`https://neckplace.app/t/{serialNo}` + AAR), Debug NFC Simülatörü, `NTAG 424 DNA` SUN/CMAC sözleşmesi ve **`NTAG213 / 215 / 216 / Generic`** otomatik kapasite sınıflandırması.

### Faz 2 — Kimlik, Kolye Kaydı & Sahiplik (Gün 13–19)
- Ücretsiz Firebase Starter Tier (`utopian-pipe-2tpdm`, `neckplace-db`), Credential Manager Google Sign-In, profil yönetimi, çok adımlı kolye kayıt sihirbazı, Cloud Run doğrulama istemcisi, dijital sertifika & bakım rehberi, kayıp modu ve devir akışı.

### Faz 3 — Çift Eşleştirme & Anlık Bağ (Gün 20–26)
- 6 haneli davet kodu & `/pair?code=` App Link, çift kolye ritüeli & özel tarihler, canlı **Biz** dashboard'u, titreşimli kalp atışı (**Pulse**), FCM bildirim kanalları, canlı ruh hali (**Mood**) ve güvenli bağ koparma / JSON arşiv dışa aktarma.

### Faz 4 — Zengin Çift Deneyimleri (Gün 27–35)
- Sertleştirilmiş `firestore.rules` (`9f4ee93a`, bağımsız denetim `4/5`), NFC ile açılan gizli notlar, fotoğraf & dalga formlu **Media3 ExoPlayer** sesli notlar, tarih/okutma kilitli zaman kapsülleri, ortak anı zaman tüneli & çevrimdışı SQLite önbellek, özel gün hatırlatıcıları, günlük çift sorusu & streak, ortak hayal panosu ve "Günün Şarkımız" / izinli konum pinleri.

### Faz 5 — Android Sistem Derinliği & Cila (Gün 36–40)
- **Jetpack Glance** ana ekran widget'ı, kolye materyaline göre dinamik tema & mikro-animasyonlar (`Altın / Gümüş / Rose Gold / Obsidyen`), `BiometricPrompt` uygulama kilidi & KVKK hesap silme, TR/EN çoklu dil + TalkBack/WCAG 2.1 AA erişilebilirlik ve **WorkManager** çevrimdışı taslak kuyruğu.

### Faz 6 — Test, Üretim Hazırlığı & Yayın (Gün 41–45)
- 179/179 JVM birim testi, derlenen Compose UI testleri (`NeckplaceCoreScreensUiTest`), CI test özeti tablosu (`docs/TESTING.md`).
- Gerçek cihaz & NFC saha testi tanı paneli (`NfcFieldTestSheet`, `docs/FIELD_TEST_GUIDE.md`).
- Üretim toplu CSV/batch doğrulama motoru (`ProductionBatchManifest`), `assetlinks.json` şablonu ve marka rehberi (`docs/PRODUCTION_BRAND_GUIDE.md`).
- R8/ProGuard kuralları (`isMinifyEnabled = true`, `isShrinkResources = true`), opsiyonel release imzalama, gizlilik politikası (`docs/PRIVACY_POLICY.md`) ve Play Store metinleri (`docs/PLAY_STORE_LISTING.md`).
- `v1.0.0` (`versionCode = 2`), Google Play kapalı test rehberi ve V2 backlog planı.
