package com.neckplace.core.network

import com.neckplace.core.model.Couple
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.PulseEvent
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

data class KvkkDataSummaryItem(
    val title: String,
    val detail: String,
)

/**
 * Pure Kotlin KVKK / GDPR privacy policy helpers, account deletion safeguards,
 * and PII-safe full personal data export builder.
 *
 * Strictly aligned with `firestore.rules`:
 * - `/users/{uid}` deletion requires `coupleId == ''` (unpair/archive first).
 * - `/users_private/{uid}` supports owner-only `delete` and `biometricLockEnabled` update.
 */
object SecurityAndPrivacyPolicy {
    const val DELETE_CONFIRMATION_KEYWORD = "SIL"
    private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun normalizeDeleteKeyword(raw: String): String =
        raw.trim()
            .replace('ı', 'I')
            .replace('i', 'I')
            .replace('İ', 'I')
            .uppercase(Locale.ROOT)

    fun validateDeleteConfirmation(
        rawKeyword: String,
        acknowledgedIrreversible: Boolean,
        isPaired: Boolean,
    ): NecklaceError? {
        if (isPaired) {
            return NecklaceError.InvalidRequest(
                "Hesabını kalıcı olarak silmeden önce 'Veri Dışa Aktar & Bağ Yönetimi' ekranından çift bağını arşivlemelisin.",
            )
        }
        if (!acknowledgedIrreversible) {
            return NecklaceError.InvalidRequest(
                "Devam etmek için silme işleminin geri alınamayacağını onaylamalısın.",
            )
        }
        return if (normalizeDeleteKeyword(rawKeyword) == DELETE_CONFIRMATION_KEYWORD) {
            null
        } else {
            NecklaceError.InvalidRequest("Onaylamak için kutuya SİL yazmalısın.")
        }
    }

    fun canDeleteAccountDirectly(isPaired: Boolean): Boolean = !isPaired

    fun buildPrivacyExportFilename(nowEpochMillis: Long = System.currentTimeMillis()): String {
        val dateStr = Instant.ofEpochMilli(nowEpochMillis).atZone(ZoneOffset.UTC).toLocalDate().format(DATE_FORMATTER)
        return "neckplace_kvkk_verilerim_${dateStr}.json"
    }

    fun buildKvkkSummaryItems(
        necklaceCount: Int,
        memoryCount: Int,
        noteCount: Int,
        capsuleCount: Int,
        wishCount: Int,
        dailyAnswerCount: Int,
        biometricLockEnabled: Boolean,
    ): List<KvkkDataSummaryItem> = listOf(
        KvkkDataSummaryItem(
            title = "Hesap & Profil",
            detail = "Görünen ad, ruh hali ve uygulama kilidi tercihi (${if (biometricLockEnabled) "Biyometrik kilit açık" else "Kapalı"}).",
        ),
        KvkkDataSummaryItem(
            title = "Kolyeler & Anılar",
            detail = "$necklaceCount kolye, $memoryCount zaman tüneli anısı, $noteCount gizli not, $capsuleCount zaman kapsülü.",
        ),
        KvkkDataSummaryItem(
            title = "Çift Etkileşimleri",
            detail = "$wishCount ortak hayal ve $dailyAnswerCount günlük soru yanıtı.",
        ),
        KvkkDataSummaryItem(
            title = "Gizlilik İlkeleri",
            detail = "Otomatik GPS konumu toplanmaz, üçüncü taraf reklam izleyicisi yoktur ve e-posta/token dışa aktarıma eklenmez.",
        ),
    )

    fun buildFullKvkkExportJson(
        exportedAtIso: String,
        ownerUid: String,
        ownerDisplayName: String,
        couple: Couple?,
        dates: RelationshipDates,
        partnerDisplayName: String?,
        necklaces: List<Necklace>,
        pulses: List<PulseEvent>,
        memoryCount: Int,
        noteCount: Int,
        capsuleCount: Int,
        wishCount: Int,
        dailyAnswerCount: Int,
        customSpecialDayTitles: List<String>,
        pinnedSongTitle: String?,
        biometricLockEnabled: Boolean,
    ): String {
        val baseExport = CoupleDataExportBuilder.buildJsonExport(
            exportedAtIso = exportedAtIso,
            ownerUid = ownerUid,
            ownerDisplayName = ownerDisplayName,
            couple = couple,
            dates = dates,
            partnerDisplayName = partnerDisplayName,
            necklaces = necklaces,
            pulses = pulses,
        ).trimEnd()
        val trimmedBase = if (baseExport.endsWith("}")) {
            baseExport.dropLast(1).trimEnd()
        } else {
            return baseExport
        }
        val sb = StringBuilder()
        sb.append(trimmedBase).append(",\n")
        sb.append("  \"kvkkSummary\": {\n")
        sb.append("    \"biometricLockEnabled\": ").append(biometricLockEnabled).append(",\n")
        sb.append("    \"memoryCount\": ").append(memoryCount.coerceAtLeast(0)).append(",\n")
        sb.append("    \"secretNoteCount\": ").append(noteCount.coerceAtLeast(0)).append(",\n")
        sb.append("    \"timeCapsuleCount\": ").append(capsuleCount.coerceAtLeast(0)).append(",\n")
        sb.append("    \"wishCount\": ").append(wishCount.coerceAtLeast(0)).append(",\n")
        sb.append("    \"dailyAnswerCount\": ").append(dailyAnswerCount.coerceAtLeast(0)).append(",\n")
        sb.append("    \"customSpecialDays\": [")
        customSpecialDayTitles.forEachIndexed { idx, title ->
            if (idx > 0) sb.append(", ")
            sb.append(jsonString(title.trim()))
        }
        sb.append("],\n")
        sb.append("    \"pinnedSongTitle\": ").append(
            pinnedSongTitle?.trim()?.takeIf { it.isNotEmpty() }?.let { jsonString(it) } ?: "null",
        ).append(",\n")
        sb.append("    \"excludesSecrets\": true,\n")
        sb.append("    \"thirdPartyAdTracking\": false\n")
        sb.append("  }\n")
        sb.append("}")
        return sb.toString()
    }

    private fun jsonString(value: String): String {
        val out = StringBuilder(value.length + 2)
        out.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (ch < ' ') {
                    out.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    out.append(ch)
                }
            }
        }
        out.append('"')
        return out.toString()
    }
}
