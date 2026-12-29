# Neckplace — Veri Modeli İncelemesi ve Cloud Run API Kontratı (Gün 3)

> İlgili Issue: [#3 — Veri modeli gözden geçirmesi ve Cloud Run API kontratı](https://github.com/prodbyspei/neckplace/issues/3)  
> İlgili Dokümanlar: [DECISIONS.md](DECISIONS.md) · [USER_FLOWS.md](USER_FLOWS.md) · [../firebase-blueprint.json](../firebase-blueprint.json) · [../firestore.rules](../firestore.rules)

Bu doküman, **ücretsiz Google Cloud Starter Tier** üzerindeki **Cloud Run (Firebase Admin SDK)** servisinin sorumluluklarını, istemciye kapalı veri alanlarını, tüm HTTP API uç noktalarını ve `NTAG215` → `NTAG 424 DNA` doğrulama mimarisini tanımlar.

---

## 1. Mimari & Yetki Ayrımı

```mermaid
flowchart LR
    Android["Android Uygulaması"] -- "ID Token (Bearer)" --> CloudRun["Cloud Run API (europe-west2)"]
    Android -- "Okuma / İzinli Yazma" --> Firestore["Firestore (neckplace-db)"]
    CloudRun -- "Admin SDK (Transaction)" --> Firestore
    CloudRun -- "Token Doğrulama" --> Auth["Firebase Auth"]
```

### İstemci vs. Sunucu Yazma Sorumluluk Tablosu

| Koleksiyon / Alan | İstemci (Android) | Sunucu (Cloud Run Admin SDK) |
| :--- | :--- | :--- |
| `/users/{uid}` | Profil alanları (`displayName`, `photoUrl`, `mood`, `moodUpdatedAt`) | `coupleId` atama / temizleme, eşleşmiş kullanıcı silme |
| `/users_private/{uid}` | Sahibi okur / yazar (`email`, `fcmToken`, `locale`, `biometricLockEnabled`) | Hesap silme temizliği |
| `/necklaces/{serialNo}` | Yalnızca sahip okur; `ACTIVE`/`LOST` iken `nickname`, `lostModeEnabled`, `lostMessage` günceller | Kayıt/sahiplenme (`ownerUid`, `firstClaimedAt`), `status` (`LOCKED`/`ACTIVE`/`LOST`), `scanCount` |
| `/couples/{coupleId}` | `PENDING` oluşturma (`coupleId == auth.uid`); `ACTIVE` iken `anniversaryDate`, `firstMetDate`, `sharedTheme` | `memberIds` eşleştirme, `status` geçişleri (`ACTIVE` / `ARCHIVED`), `streakCount`, `totalScanCount` |
| `/couples/{id}/notes/{noteId}` | Yazar oluşturur/siler; partner `openedAt` işaretler | `nfcUnlockedAt` (fiziksel NFC tarama doğrulandıktan sonra yazılır) |
| `/couples/{id}/pulses`, `capsules`, `timeline`, `wishes`, `daily_answers` | Doğrudan Firestore (`ACTIVE` çift kuralları altında) | `streakCount` hesaplama / arşivleme |
| `/nfc_registry/{serialNo}` *(Yeni — Sunucu-yalnız)* | **Erişim yok** (default-deny) | Üretim seri no, `chipType`, `batchId`, `keyRef`, `lastReadCounter` |
| `/pair_invites/{codeHash}` *(Yeni — Sunucu-yalnız)* | **Erişim yok** (default-deny) | 6 haneli davet kodunun SHA-256 özeti, `creatorUid`, `expiresAt`, `usedAt` |

> **Güvenlik Notu:** `nfc_registry` ve `pair_invites` koleksiyonları istemciye tamamen kapalıdır (`firestore.rules` default-deny). İstemci asla AES anahtarlarını veya başka kullanıcıların davet kodlarını göremez.

---

## 2. Ortak API Kuralları

- **Base URL (örnek):** `https://<cloud-run-service>.run.app/v1`
- **Kimlik Doğrulama:** `GET /v1/health` hariç tüm uç noktalar `Authorization: Bearer <FIREBASE_ID_TOKEN>` başlığı ister. Cloud Run, token'ı Firebase Admin SDK `verifyIdToken()` ile doğrular ve `uid`'yi yalnızca token'dan alır (istek gövdesindeki `uid` alanına asla güvenilmez).
- **Content-Type:** `application/json; charset=utf-8`
- **Idempotency:** Sahiplenme ve eşleşme istekleri opsiyonel `Idempotency-Key` (UUID) başlığı destekler; çift tıklama/ağ tekrarı ikinci kez yan etki üretmez.
- **Rate Limiting:** IP ve `uid` bazlı koruma (ör. `/v1/nfc/scan`: dakikada 30 istek, `/v1/couples/pair`: dakikada 10 hatalı deneme).

### Standart Hata Zarfı

```json
{
  "error": {
    "code": "ALREADY_CLAIMED",
    "message": "Bu kolye başka bir hesaba kayıtlı.",
    "requestId": "req_01JXYZ..."
  }
}
```

---

## 3. Uç Noktalar (Endpoints)

### 3.1 `GET /v1/health`
Cloud Run canlılık kontrolü (auth gerekmez).
```json
{ "status": "ok", "service": "neckplace-api", "version": "1.0.0" }
```

### 3.2 `POST /v1/nfc/scan`
Her NFC okutmada çağrılır (uygulama kapalı App Link veya ön plan `enableReaderMode`). Kolyeyi doğrular, sahibine göre yönlendirme aksiyonunu döner; `ACTIVE` partner/kendi okutmasında sayaçları ve bekleyen NFC notlarını günceller.

**Request:**
```json
{
  "rawUrl": "https://neckplace.app/t/NP-2026-000123?picc=...&cmac=...",
  "source": "APP_LINK",
  "tagHint": {
    "chipType": "NTAG215",
    "uidHex": "04AABBCCDDEE80"
  }
}
```
*(Debug/simülatör modunda yalnızca geliştirme ortamında `chipType: "SIMULATOR"` kabul edilir; üretim ortamında kesinlikle kapatılır.)*

**Response (`200 OK`):**
```json
{
  "action": "PARTNER_ACTIONS",
  "necklace": {
    "serialNo": "NP-2026-000123",
    "modelCode": "SILVER_HEART_V1",
    "chipType": "NTAG215",
    "status": "ACTIVE",
    "hasPairGroup": true
  },
  "scanUpdate": {
    "scanCount": 42,
    "coupleTotalScanCount": 87,
    "unlockedNoteIds": ["note_abc123"]
  },
  "lostFound": null
}
```

**Olası `action` Değerleri:**
| `action` | Anlamı |
| :--- | :--- |
| `CLAIM_WIZARD` | `UNCLAIMED` kolye; kullanıcı sahiplenebilir |
| `SELF_ACTIONS` | Kullanıcının kendi `ACTIVE` kolyesi (not bırak, pulse, sertifika) |
| `PARTNER_ACTIONS` | Eşleşmiş partnerin kolyesi (`nfcUnlockedAt` işaretlenen notlar döner) |
| `PAIR_RITUAL` | Eş kolye (`pairGroupId`) eşleşmiş partner adayına ait; eşleşme ritüeli önerilir |
| `ALREADY_OWNED` | Başkasına ait kolye (sahip kimliği **dönülmez**) |
| `LOST_FOUND` | `LOST` kolye (`lostFound.message` döner; özel bilgi **dönülmez**) |
| `LOCKED` | Üretici/destek tarafından dondurulmuş kolye |

**Atomik Sunucu İşlemleri (yalnızca `SELF_ACTIONS` ve `PARTNER_ACTIONS` için):**
1. `TagVerifier` ile etiket doğrulaması + `NTAG 424 DNA` için `lastReadCounter` replay kontrolü.
2. Firestore transaction: `necklaces/{serialNo}.scanCount += 1`; kullanıcı `ACTIVE` bir çifte üyeyse `couples/{coupleId}.totalScanCount += 1`.
3. `PARTNER_ACTIONS` ise partner tarafından bırakılmış, `requireNfcReveal == true` ve henüz `nfcUnlockedAt` olmayan notların `nfcUnlockedAt = serverTimestamp` olarak işaretlenmesi (en fazla son 20 bekleyen not).

### 3.3 `POST /v1/nfc/verify-and-claim`
`UNCLAIMED` kolyeyi doğrulayıp çağıran kullanıcıya (`uid`) kaydeder.

**Request:**
```json
{
  "rawUrl": "https://neckplace.app/t/NP-2026-000123",
  "nickname": "İlk Hediyem",
  "activationCode": "OPTIONAL_QR_BACKUP_CODE"
}
```

**Response (`201 Created`):**
```json
{
  "necklace": {
    "serialNo": "NP-2026-000123",
    "modelCode": "SILVER_HEART_V1",
    "chipType": "NTAG215",
    "status": "ACTIVE",
    "ownerUid": "uid_abc",
    "pairGroupId": "PG-2026-0042",
    "scanCount": 1
  },
  "pairCandidate": {
    "mateClaimed": true,
    "canStartPairRitual": true
  }
}
```
*(Güvenlik notu: `pairCandidate` yalnızca `mateClaimed` / `canStartPairRitual` boolean bilgisini döner; eş kolyenin sahibine dair e-posta/isim/UID bilgisi eşleşme onaylanana kadar paylaşılmaz.)*

**Transaction Kuralları:**
- `nfc_registry/{serialNo}` doğrulanır ve `status == "UNCLAIMED"` olmalıdır.
- `necklaces/{serialNo}` atomik olarak `ownerUid = uid`, `status = "ACTIVE"`, `firstClaimedAt = now`, `scanCount = 1` yapılır.
- Zaten sahiplenilmişse `409 ALREADY_CLAIMED` döner.

### 3.4 `POST /v1/couples/invite`
Tek kullanımlık 6 haneli davet kodu ve QR içeriği üretir (TTL: 24 saat).

**Request:** `{}` (kimlik Bearer token'dan alınır)

**Response (`201 Created`):**
```json
{
  "inviteCode": "482913",
  "qrPayload": "https://neckplace.app/pair?code=482913",
  "expiresAt": "2026-12-30T19:40:00Z"
}
```
- Firestore `/pair_invites/{sha256(code)}` içinde yalnızca kodun hash'i saklanır; düz kod asla veritabanına yazılmaz.
- Kullanıcının zaten aktif bir `coupleId`'si varsa `409 ALREADY_PAIRED` döner.
- Önceki süresi dolmamış davet kodları otomatik geçersiz kılınır.

### 3.5 `POST /v1/couples/pair`
İki kullanıcıyı atomik olarak tek bir `ACTIVE` çift kaydında birleştirir. İki yöntemi destekler: `INVITE_CODE` veya `PAIR_GROUP`.

**Request (Seçenek A — Davet Kodu / QR):**
```json
{
  "method": "INVITE_CODE",
  "inviteCode": "482913"
}
```

**Request (Seçenek B — Çift Kolye Ritüeli):**
```json
{
  "method": "PAIR_GROUP",
  "serialNo": "NP-2026-000124",
  "rawUrl": "https://neckplace.app/t/NP-2026-000124"
}
```

**Response (`200 OK`):**
```json
{
  "couple": {
    "coupleId": "cpl_01JXYZ...",
    "memberIds": ["uid_a", "uid_b"],
    "status": "ACTIVE",
    "sharedTheme": "OBSIDIAN_GOLD",
    "streakCount": 0,
    "totalScanCount": 0
  }
}
```

**Transaction Kuralları:**
- Her iki kullanıcının `users/{uid}.coupleId` değeri boş (`""`) olmalıdır; ikisi aynı kişi olamaz (`400 SELF_PAIR_NOT_ALLOWED`).
- `INVITE_CODE`: kod hash'i geçerli, süresi dolmamış ve `usedAt` boş olmalıdır.
- `PAIR_GROUP`: her iki eş kolyenin aynı `pairGroupId`'ye sahip ve farklı 2 kullanıcıya kayıtlı olduğu doğrulanır.
- Atomik yazma: `couples/{coupleId}` (`status = "ACTIVE"`, `memberIds = [uidA, uidB]`, `streakCount = 0`, `totalScanCount = 0`), her iki `users/{uid}.coupleId = coupleId`, varsa davet kodunun `usedAt = now`.

### 3.6 `POST /v1/couples/archive`
Güvenli ayrılma / eşleşme sonlandırma.

**Request:**
```json
{
  "coupleId": "cpl_01JXYZ...",
  "confirm": true
}
```

**Response (`200 OK`):**
```json
{ "status": "ARCHIVED", "archivedAt": "2026-12-29T19:45:00Z" }
```
- Yalnızca ilgili `coupleId` içindeki üyelerden biri çağırabilir.
- `couples/{coupleId}.status = "ARCHIVED"` yapılır ve **her iki** üyenin `users/{uid}.coupleId = ""` olarak sıfırlanır.
- Kolye sahiplikleri sahiplerinde kalır.

### 3.7 `POST /v1/account/delete`
KVKK/GDPR uyumlu kalıcı hesap silme.

**Request:**
```json
{
  "confirm": true,
  "releaseNecklaces": false
}
```
*(Varsayılan `releaseNecklaces: false`: kullanıcının kolyeleri `LOCKED` yerine yeniden aktivasyon destek kodu gerektiren güvenli duruma veya destek incelemesine alınır; `true` seçilirse kolye `UNCLAIMED` olarak boşa çıkarılır.)*

**Atomik Temizlik Adımları:**
1. Kullanıcı `ACTIVE` bir çifte üyeyse önce çift `ARCHIVED` yapılır ve partnerin `users/{partnerUid}.coupleId` değeri `""` yapılır.
2. Kullanıcıya ait `PENDING` çift belgesi (`/couples/{uid}`) silinir.
3. `/users_private/{uid}` ve `/users/{uid}` belgeleri silinir.
4. Firebase Auth kullanıcı kaydı silinir (`auth().deleteUser(uid)`).

---

## 4. Hata Kodları Kataloğu

| HTTP | `error.code` | Açıklama |
| :---: | :--- | :--- |
| `400` | `INVALID_REQUEST` | Eksik/geçersiz JSON alanı veya `confirm: false` |
| `400` | `SELF_PAIR_NOT_ALLOWED` | Kullanıcı kendisiyle eşleşemez |
| `401` | `UNAUTHENTICATED` | Eksik veya geçersiz Firebase ID Token |
| `403` | `INVALID_TAG` | Orijinal Neckplace etiketi değil veya imza doğrulanamadı |
| `403` | `REPLAY_DETECTED` | `NTAG 424 DNA` `readCounter` önceki değerden büyük değil (kopya şüphesi) |
| `403` | `NECKLACE_LOCKED` | Kolye dondurulmuş / çalıntı olarak kilitlenmiş |
| `404` | `NOT_FOUND` | Kolye veya davet kodu bulunamadı |
| `409` | `ALREADY_CLAIMED` | Kolye zaten başka bir hesaba kayıtlı |
| `409` | `ALREADY_PAIRED` | Kullanıcılardan biri zaten aktif bir eşleşmede |
| `410` | `INVITE_EXPIRED` | Davet kodunun 24 saatlik süresi dolmuş veya kullanılmış |
| `429` | `RATE_LIMITED` | Çok fazla istek; `Retry-After` başlığına uyulur |
| `500` | `INTERNAL_ERROR` | Beklenmeyen sunucu hatası (`requestId` ile loglanır) |

---

## 5. `NTAG215` → `NTAG 424 DNA` (SUN / CMAC) Genişleme Mimarisi

```mermaid
flowchart TD
    Endpoint["/v1/nfc/scan & /v1/nfc/verify-and-claim"] --> Router["TagVerifier Router (chipType'a göre)"]
    Router --> Sim["SimulatorTagVerifier (Sadece DEBUG/DEV)"]
    Router --> Ntag215["Ntag215TagVerifier (Prototip: serialNo + UID + activationCode)"]
    Router --> Ntag424["Ntag424DnaSunVerifier (Üretim: AES-128 CMAC + readCounter)"]
```

- **Soyut Sözleşme:**
  ```kotlin
  // Kavramsal kontrat — Cloud Run (Node.js/TypeScript veya Ktor) aynı mantığı uygular
  VerifiedTagResult(
      serialNo: String,
      chipType: ChipType, // SIMULATOR | NTAG215 | NTAG424_DNA
      readCounter: Long?, // Sadece NTAG 424 DNA
      verifiedAt: Instant
  )
  ```
- **Üretime Geçişte Değişmeyecekler:** Android UI, ViewModel'ler, Deep Link formatı (`https://neckplace.app/t/{payload}`), Firestore şeması ve tüm API endpoint imzaları sabit kalır.
- **Üretimde Eklenecek Tek Şey:** `nfc_registry` içindeki `keyRef` alanının Secret Manager üzerindeki AES-128 anahtarına bağlanması ve `Ntag424DnaSunVerifier` içinde `SDMMAC` (CMAC) ile artan `SDMReadCtr` kontrolünün açılması.

---

## 6. Günlük Seri (`streakCount`) Güncelleme Kuralı

- Çiftin her iki üyesi aynı takvim gününde (`Europe/Istanbul`, veya ileride kullanıcı tercihi) `daily_answers` belgesi oluşturduğunda veya bir sunucu tetikleyicisi çağrıldığında `streakCount` bir kez artırılır.
- Önceki gün tamamlanmadıysa `streakCount` `1` olarak yeniden başlar.
- `streakCount` istemciye kapalıdır; yalnızca Cloud Run Admin SDK günceller.

---

## 7. Sıradaki Adım (Gün 4)

- **Issue #4:** Obsidyen zemin, şampanya/altın ve gümüş vurgulu Neckplace tasarım sistemi (`docs/DESIGN_SYSTEM.md`) ve temel ekran wireframe'leri.
