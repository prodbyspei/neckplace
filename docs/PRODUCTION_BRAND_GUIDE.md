# Neckplace — Üretim & Marka Hazırlığı Rehberi (Gün 43)

Bu rehber, fiziksel Neckplace kolyelerini seri üretime almadan önce gereken **toplu NFC etiket kayıt formatını**, **admin doğrulama sözleşmesini** ve **Android App Links (`assetlinks.json`)** yayın adımlarını sıfır maliyetli araçlarla açıklar.

## 1. Toplu NFC Etiket Kayıt Formatı (CSV / Batch)

Üreticiden veya kendi kodlama istasyonunuzdan çıkan her kolye partisi `ProductionBatchManifest` şemasıyla doğrulanır ([örnek CSV](production/batch_sample.csv)):

```csv
serialNo,batchId,modelCode,chipType,pairGroupId,manufacturedDateIso,activationCodeHash
NP-2027-000001,BATCH-2027-01,PAIR_SET_GOLD_V1,NTAG424_DNA,PG-2027-001,2027-01-02,
NP-2027-000002,BATCH-2027-01,PAIR_SET_GOLD_V1,NTAG424_DNA,PG-2027-001,2027-01-02,
NP-2027-000003,BATCH-2027-01,SILVER_HEART_V1,NTAG213,,2027-01-02,
```

### Otomatik Doğrulama Kuralları (`ProductionBatchManifest`)
- **`serialNo`:** `3–64` karakter (`A-Z`, `a-z`, `0-9`, `_`, `-`), parti içinde benzersiz.
- **`chipType`:** `NTAG213`, `NTAG215`, `NTAG216`, `NTAG_GENERIC` veya `NTAG424_DNA` (`SIMULATOR` reddedilir).
- **`pairGroupId`:** Boşsa tekli kolye; doluysa **tam olarak 2 kolye** aynı `pairGroupId` değerini paylaşmalıdır (yetim veya 3'lü set hatalarını üretim öncesi engeller).
- **`activationCodeHash`:** Opsiyonel yedek QR/aktivasyon kodu yalnızca **64 karakter hex SHA-256** olarak saklanır; düz metin kod CSV'ye yazılmaz.
- **NDEF İçeriği:** Her etikete `https://neckplace.app/t/{serialNo}` URI kaydı + `com.neckplace.app` Android Application Record (AAR) yazılır.

## 2. Admin Doğrulama & İçe Aktarım Sözleşmesi

Güvenlik kuralları (`firestore.rules`) gereği istemci uygulaması `/necklaces/{serialNo}` koleksiyonuna **yeni kolye ekleyemez** veya kritik alanları değiştiremez.
1. `ProductionBatchManifest.buildAdminSeedJson(records)` çıktısı yalnızca yetkili sunucu ortamında (**Cloud Run Admin SDK**) içe aktarılır.
2. Her kayıt Firestore'a `status: "UNCLAIMED"`, `lostModeEnabled: false`, `scanCount: 0` ile yazılır.
3. Üretimde `NTAG 424 DNA` çiplerde **AES-128 SUN / CMAC** anahtarları yalnızca Google Secret Manager veya Cloud Run ortam değişkenlerinde tutulur; Android APK veya GitHub reposunda **asla** bulunmaz.
4. Kayıp/çalıntı bildirimi veya fabrika iadesi için admin tarafında `status: "LOCKED"` durumuna geçiş desteklenir.

## 3. Android App Links (`assetlinks.json`) Yayını

Uygulama `AndroidManifest.xml` içinde `https://neckplace.app/t/` ve `https://neckplace.app/pair` için `autoVerify="true"` ile yapılandırılmıştır. Tarayıcı seçimi çıkmadan doğrudan Neckplace'in açılması için:

1. [assetlinks.json.example](production/assetlinks.json.example) dosyasını kopyalayın.
2. **Google Play Console → App Integrity → App Signing** ekranındaki **SHA-256** parmak izini ekleyin (gerekirse yerel test için debug SHA-256'yı ikinci eleman olarak tutun).
3. Dosyayı `https://neckplace.app/.well-known/assetlinks.json` adresinde `Content-Type: application/json`, HTTP `200`, yönlendirme (`301/302`) **olmadan** yayınlayın (ücretsiz seçenekler: **Cloudflare Pages**, **GitHub Pages** veya **Firebase Hosting Free Tier**).
4. Doğrulama komutları:
   ```bash
   curl -i https://neckplace.app/.well-known/assetlinks.json
   adb shell pm verify-app-links --re-verify com.neckplace.app
   adb shell pm get-app-links com.neckplace.app
   ```
   Çıktıda `neckplace.app: verified` görünmelidir.

## 4. Fiziksel Sipariş Öncesi Marka Kontrol Listesi
- [ ] On-metal (ferrit katmanlı) `NTAG213` prototip veya `NTAG 424 DNA` üretim etiketi numunesi takı gövdesinde test edildi.
- [ ] Kutu içi QR kart / bakım kartı baskısı `https://neckplace.app/t/{serialNo}` ve yedek aktivasyon akışına göre hazırlandı.
- [ ] `https://neckplace.app/.well-known/assetlinks.json` yayında ve `verified` durumunda.
- [ ] İlk parti CSV `ProductionBatchManifest.parseAndValidateCsv` ile sıfır hatayla doğrulandı.
