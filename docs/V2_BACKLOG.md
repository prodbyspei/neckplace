# Neckplace — V2 Ürün Yol Haritası (Backlog)

`v1.0.0` Android çekirdek deneyimi tamamlandıktan sonra önceliklendirilecek V2 başlıkları:

## 1. Platform Genişletme
- **iOS Uygulaması:** `CoreNFC` + Background Tag Reading ile iPhone desteği (SwiftUI veya `:core:model` / `:core:network` için Kotlin Multiplatform değerlendirmesi).
- **Wear OS Eşlikçi Uygulaması:** Bilekten tek dokunuş kalp atışı titreşimi gönderme/alma ve küçük gün sayacı komplikasyonu.

## 2. Marka & Üretim Altyapısı
- **Web Admin Paneli:** `ProductionBatchManifest` CSV yükleme, stok/seri takibi, kayıp kolye kilitleme ve müşteri destek ekranı.
- **`NTAG 424 DNA` Üretim Doğrulayıcısı:** Cloud Run servisi + Google Secret Manager üzerinden tam AES-128 SUN / CMAC imza doğrulaması.
- **Canlı CameraX + ML Kit QR Tarayıcı:** Davet kodu girişine ek olarak uygulama içi kamera ile QR eşleşme.

## 3. Topluluk & E-Ticaret Ekosistemi
- **Koleksiyon Vitrini & Sipariş Takibi:** Yeni kolye modelleri, bakım kiti hatırlatmaları ve dijital garanti kartı.
- **Özel Medya Depolama:** İsteğe bağlı bütçe açıldığında imzalı/şifreli fotoğraf ve sesli mesaj bulut yüklemesi.
- **Gelişmiş Widget & Kişiselleştirme:** Birden fazla Glance widget boyutu ve özel çift tema paketleri.
