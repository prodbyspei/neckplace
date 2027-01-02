package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType

data class BatchTagRecord(
    val serialNo: String,
    val batchId: String,
    val modelCode: String,
    val chipType: ChipType,
    val pairGroupId: String? = null,
    val manufacturedDateIso: String,
    val activationCodeHash: String? = null,
)

data class BatchCsvError(
    val lineNumber: Int,
    val reasonTr: String,
)

data class BatchCsvValidationResult(
    val records: List<BatchTagRecord>,
    val errors: List<BatchCsvError>,
    val pairGroupCounts: Map<String, Int>,
) {
    val isValid: Boolean get() = errors.isEmpty() && records.isNotEmpty()
    val singleCount: Int get() = records.count { it.pairGroupId.isNullOrBlank() }
    val pairSetCount: Int get() = pairGroupCounts.count { it.value == 2 }
}

/**
 * Pure Kotlin production batch CSV parser, validator, exporter, and Cloud Run Admin SDK seed
 * generator for Neckplace NFC jewelry manufacturing (Day 43).
 */
object ProductionBatchManifest {
    const val CSV_HEADER = "serialNo,batchId,modelCode,chipType,pairGroupId,manufacturedDateIso,activationCodeHash"
    const val PROVISION_URL_PREFIX = "https://neckplace.app/t/"

    private val SERIAL_REGEX = Regex("^[A-Za-z0-9_-]{3,64}$")
    private val BATCH_REGEX = Regex("^[A-Za-z0-9_-]{3,40}$")
    private val MODEL_REGEX = Regex("^[A-Z0-9_]{3,48}$")
    private val DATE_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val SHA256_HEX_REGEX = Regex("^[a-fA-F0-9]{64}$")

    fun formatProvisionUrl(serialNo: String): String = "$PROVISION_URL_PREFIX${serialNo.trim()}"

    fun parseAndValidateCsv(csvText: String): BatchCsvValidationResult {
        val rawLines = csvText.replace("\r\n", "\n").replace("\r", "\n").split('\n')
        val errors = mutableListOf<BatchCsvError>()
        val records = mutableListOf<BatchTagRecord>()
        val seenSerials = mutableSetOf<String>()
        var headerSeen = false

        rawLines.forEachIndexed { index, rawLine ->
            val lineNo = index + 1
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed

            if (!headerSeen) {
                headerSeen = true
                if (line != CSV_HEADER) {
                    errors.add(
                        BatchCsvError(
                            lineNumber = lineNo,
                            reasonTr = "Geçersiz CSV başlığı. Beklenen: $CSV_HEADER",
                        ),
                    )
                }
                return@forEachIndexed
            }

            val columns = line.split(',').map { it.trim() }
            if (columns.size != 7) {
                errors.add(
                    BatchCsvError(
                        lineNumber = lineNo,
                        reasonTr = "Satırda 7 sütun olmalı (bulunan: ${columns.size}).",
                    ),
                )
                return@forEachIndexed
            }

            val serialNo = columns[0]
            val batchId = columns[1]
            val modelCode = columns[2]
            val chipRaw = columns[3]
            val pairGroupRaw = columns[4]
            val mfgDate = columns[5]
            val activationHashRaw = columns[6]

            val lineErrors = mutableListOf<String>()
            if (!SERIAL_REGEX.matches(serialNo)) {
                lineErrors.add("Geçersiz serialNo ('$serialNo').")
            } else if (!seenSerials.add(serialNo)) {
                lineErrors.add("Tekrarlanan serialNo ('$serialNo').")
            }

            if (!BATCH_REGEX.matches(batchId)) {
                lineErrors.add("Geçersiz batchId ('$batchId').")
            }
            if (!MODEL_REGEX.matches(modelCode)) {
                lineErrors.add("modelCode yalnızca BÜYÜK HARF, rakam ve '_' içerebilir ('$modelCode').")
            }

            val chipType = ChipType.entries.firstOrNull { it.name == chipRaw }
            if (chipType == null || chipType == ChipType.SIMULATOR) {
                lineErrors.add("Üretim CSV içinde geçersiz chipType ('$chipRaw').")
            }

            if (pairGroupRaw.isNotEmpty() && !BATCH_REGEX.matches(pairGroupRaw)) {
                lineErrors.add("Geçersiz pairGroupId ('$pairGroupRaw').")
            }

            if (!isValidIsoDate(mfgDate)) {
                lineErrors.add("Geçersiz tarih formatı ('$mfgDate', beklenen YYYY-MM-DD).")
            }

            if (activationHashRaw.isNotEmpty() && !SHA256_HEX_REGEX.matches(activationHashRaw)) {
                lineErrors.add("activationCodeHash 64 karakter hex SHA-256 olmalı (düz metin kod yazmayın).")
            }

            if (lineErrors.isNotEmpty()) {
                lineErrors.forEach { reason ->
                    errors.add(BatchCsvError(lineNumber = lineNo, reasonTr = reason))
                }
                return@forEachIndexed
            }

            records.add(
                BatchTagRecord(
                    serialNo = serialNo,
                    batchId = batchId,
                    modelCode = modelCode,
                    chipType = chipType!!,
                    pairGroupId = pairGroupRaw.ifEmpty { null },
                    manufacturedDateIso = mfgDate,
                    activationCodeHash = activationHashRaw.lowercase().ifEmpty { null },
                ),
            )
        }

        if (!headerSeen) {
            errors.add(BatchCsvError(lineNumber = 1, reasonTr = "CSV boş veya başlık satırı eksik."))
        }

        val pairCounts = records
            .mapNotNull { it.pairGroupId }
            .groupingBy { it }
            .eachCount()

        pairCounts.forEach { (pairId, count) ->
            if (count != 2) {
                errors.add(
                    BatchCsvError(
                        lineNumber = 0,
                        reasonTr = "Çift seti '$pairId' tam 2 kolye içermeli (bulunan: $count).",
                    ),
                )
            }
        }

        return BatchCsvValidationResult(
            records = records,
            errors = errors,
            pairGroupCounts = pairCounts,
        )
    }

    fun exportCsv(records: List<BatchTagRecord>): String = buildString {
        appendLine(CSV_HEADER)
        records.forEach { rec ->
            appendLine(
                listOf(
                    rec.serialNo,
                    rec.batchId,
                    rec.modelCode,
                    rec.chipType.name,
                    rec.pairGroupId.orEmpty(),
                    rec.manufacturedDateIso,
                    rec.activationCodeHash.orEmpty(),
                ).joinToString(","),
            )
        }
    }

    /**
     * Generates a JSON payload aligned with `/necklaces/{serialNo}` for server-side
     * Cloud Run Admin SDK batch import.
     */
    fun buildAdminSeedJson(records: List<BatchTagRecord>): String = buildString {
        appendLine("[")
        records.forEachIndexed { idx, rec ->
            val comma = if (idx < records.lastIndex) "," else ""
            appendLine("  {")
            appendLine("    \"serialNo\": \"${jsonEscape(rec.serialNo)}\",")
            appendLine("    \"batchId\": \"${jsonEscape(rec.batchId)}\",")
            appendLine("    \"modelCode\": \"${jsonEscape(rec.modelCode)}\",")
            appendLine("    \"chipType\": \"${rec.chipType.name}\",")
            appendLine("    \"pairGroupId\": ${rec.pairGroupId?.let { "\"${jsonEscape(it)}\"" } ?: "null"},")
            appendLine("    \"status\": \"UNCLAIMED\",")
            appendLine("    \"lostModeEnabled\": false,")
            appendLine("    \"scanCount\": 0,")
            appendLine("    \"manufacturedDateIso\": \"${jsonEscape(rec.manufacturedDateIso)}\",")
            appendLine("    \"provisionUrl\": \"${jsonEscape(formatProvisionUrl(rec.serialNo))}\",")
            appendLine("    \"activationCodeHash\": ${rec.activationCodeHash?.let { "\"${jsonEscape(it)}\"" } ?: "null"}")
            appendLine("  }$comma")
        }
        append("]")
    }

    private fun isValidIsoDate(raw: String): Boolean {
        val match = DATE_REGEX.matchEntire(raw) ?: return false
        val month = match.groupValues[2].toIntOrNull() ?: return false
        val day = match.groupValues[3].toIntOrNull() ?: return false
        return month in 1..12 && day in 1..31
    }

    private fun jsonEscape(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }
}
