package com.neckplace.core.network

import com.neckplace.core.model.Couple
import com.neckplace.core.model.CoupleStatus
import com.neckplace.core.model.SharedTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class RelationshipDates(
    val anniversaryDateEpochMillis: Long? = null,
    val firstMetDateEpochMillis: Long? = null,
)

/**
 * Pure Kotlin helper for `/couples/{coupleId}` updates and Turkish date formatting/validation.
 * Strictly aligned with `firestore.rules` allowed keys:
 * `['anniversaryDate', 'firstMetDate', 'sharedTheme', 'updatedAt']`.
 */
object CoupleDocumentMapper {
    private val TURKISH_MONTHS = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara",
    )
    private val INPUT_TR_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val INPUT_ISO_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun parseDateInputToEpochMillis(
        raw: String,
        today: LocalDate = LocalDate.now(ZoneOffset.UTC),
    ): Result<Long?> {
        val clean = raw.trim()
        if (clean.isEmpty()) return Result.success(null)
        val parsed = runCatching {
            when {
                clean.contains('.') -> LocalDate.parse(clean, INPUT_TR_FORMATTER)
                clean.contains('-') -> LocalDate.parse(clean, INPUT_ISO_FORMATTER)
                else -> throw IllegalArgumentException("Biçim GG.AA.YYYY olmalı.")
            }
        }.getOrElse {
            return Result.failure(IllegalArgumentException("Geçerli bir tarih gir (ör. 14.02.2025)."))
        }
        if (parsed.isAfter(today)) {
            return Result.failure(IllegalArgumentException("Tarih bugünden ileri olamaz."))
        }
        return Result.success(parsed.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    }

    fun formatEpochForInput(epochMillis: Long?): String {
        if (epochMillis == null) return ""
        val date = Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return date.format(INPUT_TR_FORMATTER)
    }

    fun formatEpochForDisplay(epochMillis: Long): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC).toLocalDate()
        val monthLabel = TURKISH_MONTHS.getOrElse(date.monthValue - 1) { "" }
        return "${date.dayOfMonth} $monthLabel ${date.year}"
    }

    fun daysTogetherSince(
        startEpochMillis: Long,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): Int {
        val startDate = Instant.ofEpochMilli(startEpochMillis).atZone(ZoneOffset.UTC).toLocalDate()
        val nowDate = Instant.ofEpochMilli(nowEpochMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return ChronoUnit.DAYS.between(startDate, nowDate).toInt().coerceAtLeast(0)
    }

    fun buildPreferencesUpdate(
        sharedTheme: SharedTheme,
        anniversaryTimestamp: Any?,
        firstMetTimestamp: Any?,
        serverTimestamp: Any,
        deleteSentinel: Any,
    ): Map<String, Any> = linkedMapOf(
        "sharedTheme" to sharedTheme.name,
        "anniversaryDate" to (anniversaryTimestamp ?: deleteSentinel),
        "firstMetDate" to (firstMetTimestamp ?: deleteSentinel),
        "updatedAt" to serverTimestamp,
    )

    @Suppress("UNCHECKED_CAST")
    fun mapToCouple(data: Map<String, Any?>, fallbackCoupleId: String): Couple {
        val memberIds = (data["memberIds"] as? List<Any?>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val status = CoupleStatus.entries.firstOrNull {
            it.name == (data["status"] as? String)?.uppercase()
        } ?: CoupleStatus.PENDING
        val theme = SharedTheme.entries.firstOrNull {
            it.name == (data["sharedTheme"] as? String)?.uppercase()
        } ?: SharedTheme.OBSIDIAN_GOLD
        return Couple(
            coupleId = fallbackCoupleId,
            memberIds = memberIds,
            status = status,
            sharedTheme = theme,
            streakCount = (data["streakCount"] as? Number)?.toInt() ?: 0,
            totalScanCount = (data["totalScanCount"] as? Number)?.toInt() ?: 0,
        )
    }
}
