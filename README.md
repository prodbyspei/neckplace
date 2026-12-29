# Neckplace — Android NFC Çift Kolye Uygulaması

**Neckplace**, markanın NFC çipli kolyelerini uygulamaya kaydeden, klon korumalı donanım doğrulaması sunan ve sevgililerin fiziksel bir takı üzerinden günlük duygusal bağ kurmasını sağlayan Android öncelikli mobil uygulamadır.

> İlerleme Durumu: **Gün 1 / 45 tamamlandı** (Faz 0 — Planlama, Marka ve Temel Kurulum)

## Kesinleşen Mimari ve Ürün Kararları

| Alan | Karar |
| :--- | :--- |
| **Platform** | Android (Kotlin + Jetpack Compose + Material 3 + Clean Architecture / MVVM-MVI) |
| **Backend** | Firebase (Auth, Cloud Firestore, Cloud Storage, Cloud Functions, FCM, App Check) |
| **NFC Donanım** | Prototip: `NTAG215` + uygulama içi Debug NFC Simülatörü → Üretim: `NTAG 424 DNA` (SUN / AES-128) |
| **Satış / Kayıt Modeli** | Hem çift seti (iki eş kolye) hem tekli kolye kaydı + sonradan eşleştirme (QR / davet kodu / NFC) |
| **Tasarım Dili** | Lüks & karanlık minimalizm (siyah/obsidyen zemin, şampanya/altın, gümüş vurgular, ince parıltılar) |

## Dokümantasyon

- [Yol Haritası (45 Günlük Plan)](docs/ROADMAP.md)
- [Gün 1 Kararları & MVP / V2 Kapsamı](docs/DECISIONS.md)

## Çalışma Düzeni

Her gün küçük, odaklı ve test edilebilir 1 adım tamamlanır. Gün sonunda `docs/ROADMAP.md` güncellenir ve ilgili değişiklikler temiz bir commit ile kaydedilir.
