package com.neckplace.core.network

import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.TimeCapsule
import com.neckplace.core.model.UnlockType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Pure Kotlin validation, countdown formatting, and document mapping for
 * `/couples/{coupleId}/capsules/{capsuleId}` and `/payload/content`.
 * Aligned strictly with hardened `firestore.rules` (`ruleset 9f4ee93a`):
 * - `unlockAt` and `unlockScanTarget` are mutually exclusive.
 * - `DATE` create requires `unlockAt > request.time`.
 * - `SCAN_COUNT` create requires `1 <= unlockScanTarget <= 1_000_000` and `> totalScanCount`.
 * - Payload requires `body` in `1..4000` and optional strict `https://` `mediaUrl`.
 */
object TimeCapsuleDocumentMapper {
    const val MAX_TITLE_LENGTH = 120
    const val MAX_BODY_LENGTH = 4000
    const val MAX_SCAN_TARGET = 1_000_000
    const val MAX_OBSERVED_CAPSULES = 30L
    const val PAYLOAD_DOC_ID = "content"

    private val INPUT_TR_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val INPUT_ISO_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun parseFutureDateToEpochMillis(
        raw: String,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): Result<Long> {
        val clean = raw.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lütfen kapsülün açılacağı tarihi gir (ör. 14.02.2027)."))
        }
        val parsed = runCatching {
            when {
                clean.contains('.') -> LocalDate.parse(clean, INPUT_TR_FORMATTER)
                clean.contains('-') -> LocalDate.parse(clean, INPUT_ISO_FORMATTER)
                else -> throw IllegalArgumentException("Biçim GG.AA.YYYY olmalı.")
            }
        }.getOrElse {
            return Result.failure(IllegalArgumentException("Geçerli bir tarih gir (ör. 14.02.2027)."))
        }
        val epochMillis = parsed.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        if (epochMillis <= nowEpochMillis) {
            return Result.failure(IllegalArgumentException("Açılış tarihi bugünden ileri bir tarih olmalı."))
        }
        return Result.success(epochMillis)
    }

    fun formatDateForInput(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC).toLocalDate().format(INPUT_TR_FORMATTER)

    fun validateCapsuleDraft(
        title: String,
        body: String,
        mediaUrl: String?,
        unlockType: UnlockType,
        unlockAtEpochMillis: Long?,
        unlockScanTarget: Int?,
        currentTotalScans: Int,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): NecklaceError? {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return NecklaceError.InvalidRequest("Lütfen kapsül için bir başlık yaz.")
        }
        if (cleanTitle.length > MAX_TITLE_LENGTH) {
            return NecklaceError.InvalidRequest("Başlık en fazla $MAX_TITLE_LENGTH karakter olabilir.")
        }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) {
            return NecklaceError.InvalidRequest("Lütfen geleceğe bırakacağın mesajı yaz.")
        }
        if (cleanBody.length > MAX_BODY_LENGTH) {
            return NecklaceError.InvalidRequest("Mesaj en fazla $MAX_BODY_LENGTH karakter olabilir.")
        }
        if (!mediaUrl.isNullOrBlank() && MediaNotePolicy.sanitizeStrictHttpsUrl(mediaUrl) == null) {
            return NecklaceError.InvalidRequest(
                "Fotoğraf bağlantısı geçerli bir https:// adresi olmalı (localhost ve boşluk içeremez).",
            )
        }
        when (unlockType) {
            UnlockType.DATE -> {
                if (unlockAtEpochMillis == null || unlockAtEpochMillis <= nowEpochMillis) {
                    return NecklaceError.InvalidRequest("Açılış tarihi gelecekte bir tarih olmalı.")
                }
            }
            UnlockType.SCAN_COUNT -> {
                if (unlockScanTarget == null || unlockScanTarget !in 1..MAX_SCAN_TARGET) {
                    return NecklaceError.InvalidRequest("Okutma hedefi 1 ile $MAX_SCAN_TARGET arasında olmalı.")
                }
                if (unlockScanTarget <= currentTotalScans) {
                    return NecklaceError.InvalidRequest(
                        "Okutma hedefi mevcut toplam okutmadan ($currentTotalScans) büyük olmalı.",
                    )
                }
            }
        }
        return null
    }

    fun buildCreateCapsuleMetadata(
        creatorUid: String,
        title: String,
        unlockType: UnlockType,
        unlockAtTimestamp: Any?,
        unlockScanTarget: Int?,
        serverTimestamp: Any,
    ): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "creatorUid" to creatorUid.trim(),
            "title" to title.trim(),
            "unlockType" to unlockType.name,
            "createdAt" to serverTimestamp,
        )
        when (unlockType) {
            UnlockType.DATE -> {
                requireNotNull(unlockAtTimestamp) { "DATE capsule requires unlockAtTimestamp" }
                map["unlockAt"] = unlockAtTimestamp
            }
            UnlockType.SCAN_COUNT -> {
                requireNotNull(unlockScanTarget) { "SCAN_COUNT capsule requires unlockScanTarget" }
                map["unlockScanTarget"] = unlockScanTarget
            }
        }
        return map
    }

    fun buildCreateCapsulePayload(
        creatorUid: String,
        body: String,
        mediaUrl: String?,
        serverTimestamp: Any,
    ): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "creatorUid" to creatorUid.trim(),
            "body" to body.trim(),
            "createdAt" to serverTimestamp,
        )
        MediaNotePolicy.sanitizeStrictHttpsUrl(mediaUrl)?.let { map["mediaUrl"] = it }
        return map
    }

    fun mapToTimeCapsule(
        metadata: Map<String, Any?>,
        id: String,
        payload: Map<String, Any?>? = null,
        timestampMillisExtractor: (Any?) -> Long?,
    ): TimeCapsule? {
        val creatorUid = (metadata["creatorUid"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val title = (metadata["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val typeRaw = (metadata["unlockType"] as? String)?.uppercase() ?: return null
        val unlockType = UnlockType.entries.firstOrNull { it.name == typeRaw } ?: return null
        val createdAtMillis = timestampMillisExtractor(metadata["createdAt"]) ?: return null
        return TimeCapsule(
            id = id,
            creatorUid = creatorUid,
            title = title,
            unlockType = unlockType,
            unlockAtEpochMillis = timestampMillisExtractor(metadata["unlockAt"]),
            unlockScanTarget = (metadata["unlockScanTarget"] as? Number)?.toInt(),
            body = payload?.get("body") as? String,
            mediaUrl = payload?.get("mediaUrl") as? String,
            createdAtEpochMillis = createdAtMillis,
        )
    }

    fun isUnlocked(
        capsule: TimeCapsule,
        currentTotalScans: Int,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        return when (capsule.unlockType) {
            UnlockType.DATE -> {
                val unlockAt = capsule.unlockAtEpochMillis ?: return false
                nowEpochMillis >= unlockAt
            }
            UnlockType.SCAN_COUNT -> {
                val target = capsule.unlockScanTarget ?: return false
                currentTotalScans >= target
            }
        }
    }

    fun progressFraction(
        capsule: TimeCapsule,
        currentTotalScans: Int,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): Float {
        return when (capsule.unlockType) {
            UnlockType.DATE -> {
                val unlockAt = capsule.unlockAtEpochMillis ?: return 0f
                val totalSpan = unlockAt - capsule.createdAtEpochMillis
                if (totalSpan <= 0L) {
                    1f
                } else {
                    ((nowEpochMillis - capsule.createdAtEpochMillis).toFloat() / totalSpan.toFloat())
                        .coerceIn(0f, 1f)
                }
            }
            UnlockType.SCAN_COUNT -> {
                val target = capsule.unlockScanTarget ?: return 0f
                if (target <= 0) {
                    1f
                } else {
                    (currentTotalScans.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                }
            }
        }
    }

    fun formatCountdownLabelTr(
        capsule: TimeCapsule,
        currentTotalScans: Int,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): String {
        if (isUnlocked(capsule, currentTotalScans, nowEpochMillis)) {
            return "Kilit açıldı · Okumaya hazır"
        }
        return when (capsule.unlockType) {
            UnlockType.DATE -> {
                val unlockAt = capsule.unlockAtEpochMillis ?: return "Tarih bekleniyor"
                val dateLabel = CoupleDocumentMapper.formatEpochForDisplay(unlockAt)
                val nowDate = Instant.ofEpochMilli(nowEpochMillis).atZone(ZoneOffset.UTC).toLocalDate()
                val targetDate = Instant.ofEpochMilli(unlockAt).atZone(ZoneOffset.UTC).toLocalDate()
                val daysLeft = ChronoUnit.DAYS.between(nowDate, targetDate)
                if (daysLeft >= 1L) {
                    "$dateLabel · $daysLeft gün kaldı"
                } else {
                    val hoursLeft = ((unlockAt - nowEpochMillis) / 3_600_000L).coerceAtLeast(1L)
                    "$dateLabel · $hoursLeft saat kaldı"
                }
            }
            UnlockType.SCAN_COUNT -> {
                val target = capsule.unlockScanTarget ?: return "Hedef bekleniyor"
                val remaining = (target - currentTotalScans).coerceAtLeast(0)
                "$currentTotalScans / $target okutma · $remaining kaldı"
            }
        }
    }

    fun unlockTypeLabelTr(unlockType: UnlockType): String = when (unlockType) {
        UnlockType.DATE -> "Tarih Kilidi"
        UnlockType.SCAN_COUNT -> "Okutma Hedefi"
    }
}
