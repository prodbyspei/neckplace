# Neckplace — Gerçek Cihaz & NFC Saha Test Rehberi (Gün 42)

Bu rehber, Neckplace'i gerçek Android telefonlarda ve fiziksel **`NTAG213 / 215 / 216`** (üretimde **`NTAG 424 DNA`**) etiketlerle sistematik olarak test etmek için hazırlanmıştır. Uygulama içindeki **Tara → Saha Testi** panelinden aynı kontrol listesini işaretleyip kişisel veri içermeyen (PII-free) raporu doğrudan kopyalayabilir veya GitHub Issue olarak paylaşabilirsiniz.

## 1. Cihaz Matrisi (Hedef Kapsam)

| Segment | Örnek Modeller | Android Sürümü | Öncelikli Kontrol |
| :--- | :--- | :--- | :--- |
| **Samsung (One UI)** | Galaxy A / S serisi | Android 13–15 | "Sınırsız" pil izni, NFC anten hizası |
| **Xiaomi / Redmi / POCO** | HyperOS / MIUI cihazlar | Android 12–14 | Otomatik başlatma, agresif arka plan temizliği |
| **Google Pixel** | Pixel 6–9 serisi | Android 14–15 | Kamera altı merkez anten, App Links varsayılanı |
| **Huawei / Honor** | MagicOS / EMUI | Android 12–14 | Uygulama başlatma manuel izni |

## 2. 10 Adımlı Saha Test Kontrol Listesi

1. **Kılıfsız standart okutma:** Ekran açıkken etiketi NFC antenine 1–2 sn yaklaştır → titreşim ve doğrulama/sertifika ekranı ≤ 2 sn içinde açılmalı.
2. **Kalın kılıf / cüzdan / metal halka:** Günlük kalın silikon veya manyetik halkalı kılıfla 3 açıdan dene; metal yüzeyler NFC sinyalini zayıflattığı için tutma bölgesini not al.
3. **Kilitli ekran davranışı:** Ekran kilitliyken etiket açılmaz (Android güvenlik kuralı); kilit açıldıktan sonra doğrudan algılanmalı.
4. **Uygulama kapalıyken App Link + AAR:** Uygulamayı son uygulamalardan kapatıp ana ekrandayken etiketi okut → Neckplace otomatik açılmalı ve Tara ekranına yönlenmeli.
5. **Pil tasarrufu & Doze:** Pil tasarrufunu açıp 2 dk bekle; pulse/bildirim ve `WorkManager` senkronizasyonunun çalışmasını gözle.
6. **Uçak modunda çevrimdışı kuyruk:** Uçak modunda ruh hali/pulse gönder → kuyruk sayacı artmalı; bağlantı açıldığında otomatik gönderilmeli.
7. **Arka arkaya hızlı dokundurma:** 3 sn içinde aynı etikete 2 kez dokundur → çift ekran veya çökme olmamalı.
8. **Boş / yabancı etiket:** Formatlanmamış boş etiket veya başka bir uygulamaya ait etiket okut → anlaşılır Türkçe uyarı görünmeli.
9. **Biyometrik kilit aktifken NFC:** Biyometrik Kilit açıkken etiketi okut → önce doğrulama ekranı gelmeli, açılınca bekleyen NFC verisi işlenmeli.
10. **`NTAG213` provizyon yazma → okuma döngüsü:** Debug Simülatör'den test seri numarası yaz, ardından geri okuyup URI + AAR bütünlüğünü doğrula.

## 3. Bilinen Donanım & Android Davranış Notları

- **Ekran kapalı / kilitli:** Güvenlik nedeniyle Android, ekran tamamen kapalı veya kilitliyken üçüncü parti App Links açılışını engeller. Kullanıcıya kilit açıldıktan sonra okutması önerilir.
- **Metal kolyeler / takı gövdesi:** NFC etiketi doğrudan çıplak metal yüzeyin üstüne yapıştırılırsa manyetik alan sönümlenir; üretimde mutlaka **on-metal (ferrit katmanlı)** NFC etiketi veya ince yalıtkan ara katman kullanılmalıdır.
- **NTAG213 kapasite sınırı (~137 bayt):** Kısa `https://neckplace.app/t/{serialNo}` URI + `com.neckplace.app` AAR toplamda bu sınıra rahatça sığar; ek uzun sorgu parametreleri eklenmemelidir.

## 4. Hata Bildirimi (GitHub Issue Şablonu)

Uygulama içinde **Tara → Saha Testi → Raporu Kopyala / Paylaş** butonuna basarak otomatik üretilen kişisel veri içermeyen Markdown raporunu doğrudan `prodbyspei/neckplace` üzerinde yeni bir Issue olarak açabilirsiniz.
