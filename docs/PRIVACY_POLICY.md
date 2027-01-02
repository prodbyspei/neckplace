# Neckplace — Gizlilik Politikası (KVKK & GDPR)

**Son Güncelleme:** 2 Ocak 2027  
**Uygulama:** Neckplace (`com.neckplace.app`)  
**İletişim:** `privacy@neckplace.app` *(yayın öncesi gerçek marka e-postası ile güncelleyin)*

## 1. Topladığımız Veriler ve Amaçları
1. **Hesap Bilgileri (Firebase Auth / Google Sign-In):** E-posta adresi, takma ad ve opsiyonel profil fotoğrafı URL'si — yalnızca kimlik doğrulama ve eşleşmiş partnerle temel profil gösterimi için kullanılır.
2. **Kolye & NFC Verileri:** Kolye seri numarası (`serialNo`), çip tipi (`NTAG213 / 215 / 216 / 424 DNA`), model kodu, okutma sayısı ve isteğe bağlı kayıp kolye mesajı.
3. **Çift İçerikleri (yalnızca eşleşmiş 2 hesap erişebilir):** Ruh hali, kalp atışı/pulse geçmişi, gizli notlar, zaman kapsülleri, ortak anılar, günlük sorular, hayal panosu ve isteğe bağlı şarkı/konum pinleri (konum verisi asla arka planda izlenmez; yalnızca kullanıcı eklediğinde saklanır).
4. **Bildirim Anahtarı (FCM Token):** Sadece partnerinizden gelen pulse/not bildirimlerini iletmek için `/users_private/{uid}` altında tutulur.
5. **Cihaz İçi Güvenlik:** Biyometrik kilit (`BiometricPrompt`) doğrulaması tamamen cihaz içinde gerçekleşir; parmak izi veya yüz veriniz Neckplace sunucularına **hiçbir zaman** gönderilmez.

## 2. Veri Güvenliği ve Erişim Sınırları
- Tüm veritabanı trafiği HTTPS/TLS ile şifrelenir.
- Cloud Firestore (`neckplace-db`, `europe-west2`) güvenlik kuralları gereği çift verilerine yalnızca ilgili `couple` belgesinde üye olan **tam 2 kullanıcı** erişebilir.
- Özel e-posta ve FCM token bilgileri ayrı `/users_private/{uid}` koleksiyonunda saklanır ve partner dahil diğer kullanıcılara kapalıdır.

## 3. Kullanıcı Hakları (KVKK Madde 11 & GDPR)
Uygulama içinde **Ayarlar → Güvenlik, Gizlilik & KVKK** menüsünden dilediğiniz an:
- Hesabınıza ve çiftinize ait verileri **JSON formatında dışa aktarabilirsiniz**.
- Eşleşme bağını güvenle **arşivleyip ayırabilirsiniz**.
- Eşleşme kapalıyken `SİL` onayıyla hesabınızı ve ilişkili kullanıcı belgelerinizi **kalıcı olarak silebilirsiniz**.

## 4. Üçüncü Taraf Hizmetler
- **Google Firebase / Cloud Firestore & FCM** (barındırma, kimlik doğrulama ve bildirim altyapısı).
- Üçüncü taraf reklam ağı veya veri komisyoncusu **kullanılmamaktadır**.

---

## English Summary
Neckplace collects only the minimum data required to authenticate via Google Sign-In, verify Neckplace NFC pendants, and sync opt-in couples features (mood, pulse, secret notes, capsules, timeline memories, daily questions, wish board, and optional song/location pins) strictly between the two paired accounts in Firestore (`neckplace-db`, `europe-west2`). Biometric authentication stays entirely on-device. Users can export their data as JSON or permanently delete their account directly from **Settings → Security, Privacy & GDPR** after unpairing. No ads or data brokers are used.
