package com.neckplace.core.network

import com.neckplace.core.model.Couple
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.PulseEvent
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure Kotlin safety rules for unpairing/archiving a couple and naming JSON exports.
 */
object CoupleArchivePolicy {
    const val CONFIRMATION_KEYWORD = "AYRIL"
    private val SAFE_ID_REGEX = Regex("[^A-Za-z0-9_-]")
    private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun normalizeConfirmation(raw: String): String =
        raw.trim()
            .replace('ı', 'I')
            .replace('i', 'I')
            .replace('İ', 'I')
            .uppercase(Locale.ROOT)

    fun validateConfirmation(raw: String): NecklaceError? {
        return if (normalizeConfirmation(raw) == CONFIRMATION_KEYWORD) {
            null
        } else {
            NecklaceError.InvalidRequest("Onaylamak için kutuya $CONFIRMATION_KEYWORD yazmalısın.")
        }
    }

    fun buildExportFilename(
        coupleId: String?,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): String {
        val safeCouple = coupleId?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.replace(SAFE_ID_REGEX, "_")
            ?.take(24)
            ?: "personal"
        val dateStr = Instant.ofEpochMilli(nowEpochMillis).atZone(ZoneOffset.UTC).toLocalDate().format(DATE_FORMATTER)
        return "neckplace_export_${safeCouple}_${dateStr}.json"
    }
}

/**
 * Zero-dependency RFC 8259 JSON exporter for user-facing couple and necklace data.
 * Intentionally excludes emails, auth tokens, and FCM tokens.
 */
object CoupleDataExportBuilder {
    fun buildJsonExport(
        exportedAtIso: String,
        ownerUid: String,
        ownerDisplayName: String,
        couple: Couple?,
        dates: RelationshipDates,
        partnerDisplayName: String?,
        necklaces: List<Necklace>,
        pulses: List<PulseEvent>,
    ): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"schemaVersion\": 1,\n")
        sb.append("  \"exportedAt\": ").append(jsonString(exportedAtIso)).append(",\n")
        sb.append("  \"account\": {\n")
        sb.append("    \"uid\": ").append(jsonString(ownerUid)).append(",\n")
        sb.append("    \"displayName\": ").append(jsonString(ownerDisplayName)).append("\n")
        sb.append("  },\n")
        sb.append("  \"couple\": ")
        if (couple == null) {
            sb.append("null,\n")
        } else {
            sb.append("{\n")
            sb.append("    \"coupleId\": ").append(jsonString(couple.coupleId)).append(",\n")
            sb.append("    \"status\": ").append(jsonString(couple.status.name)).append(",\n")
            sb.append("    \"sharedTheme\": ").append(jsonString(couple.sharedTheme.name)).append(",\n")
            sb.append("    \"streakCount\": ").append(couple.streakCount).append(",\n")
            sb.append("    \"totalScanCount\": ").append(couple.totalScanCount).append(",\n")
            sb.append("    \"partnerDisplayName\": ").append(jsonNullableString(partnerDisplayName)).append(",\n")
            sb.append("    \"anniversaryDate\": ").append(
                jsonNullableString(dates.anniversaryDateEpochMillis?.let { CoupleDocumentMapper.formatEpochForInput(it) }),
            ).append(",\n")
            sb.append("    \"firstMetDate\": ").append(
                jsonNullableString(dates.firstMetDateEpochMillis?.let { CoupleDocumentMapper.formatEpochForInput(it) }),
            ).append("\n")
            sb.append("  },\n")
        }

        sb.append("  \"necklaces\": [")
        if (necklaces.isNotEmpty()) sb.append("\n")
        necklaces.forEachIndexed { index, n ->
            sb.append("    {\n")
            sb.append("      \"serialNo\": ").append(jsonString(n.serialNo)).append(",\n")
            sb.append("      \"modelCode\": ").append(jsonString(n.modelCode)).append(",\n")
            sb.append("      \"chipType\": ").append(jsonString(n.chipType.name)).append(",\n")
            sb.append("      \"status\": ").append(jsonString(n.status.name)).append(",\n")
            sb.append("      \"nickname\": ").append(jsonNullableString(n.nickname)).append(",\n")
            sb.append("      \"scanCount\": ").append(n.scanCount).append(",\n")
            sb.append("      \"lostModeEnabled\": ").append(n.lostModeEnabled).append("\n")
            sb.append("    }").append(if (index < necklaces.lastIndex) "," else "").append("\n")
        }
        sb.append(if (necklaces.isNotEmpty()) "  ],\n" else "],\n")

        sb.append("  \"recentPulses\": [")
        if (pulses.isNotEmpty()) sb.append("\n")
        pulses.forEachIndexed { index, p ->
            sb.append("    {\n")
            sb.append("      \"id\": ").append(jsonString(p.id)).append(",\n")
            sb.append("      \"senderUid\": ").append(jsonString(p.senderUid)).append(",\n")
            sb.append("      \"type\": ").append(jsonString(p.type.name)).append(",\n")
            sb.append("      \"createdAtIso\": ").append(jsonString(Instant.ofEpochMilli(p.createdAtEpochMillis).toString())).append(",\n")
            sb.append("      \"readAtIso\": ").append(
                jsonNullableString(p.readAtEpochMillis?.let { Instant.ofEpochMilli(it).toString() }),
            ).append("\n")
            sb.append("    }").append(if (index < pulses.lastIndex) "," else "").append("\n")
        }
        sb.append(if (pulses.isNotEmpty()) "  ]\n" else "]\n")
        sb.append("}")
        return sb.toString()
    }

    private fun jsonNullableString(value: String?): String =
        if (value == null) "null" else jsonString(value)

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
