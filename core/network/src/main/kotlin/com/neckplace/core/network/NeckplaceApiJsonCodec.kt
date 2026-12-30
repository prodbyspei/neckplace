package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.ClaimResult
import com.neckplace.core.model.LostFoundInfo
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NecklaceStatus
import com.neckplace.core.model.PairCandidate
import com.neckplace.core.model.ScanAction
import com.neckplace.core.model.ScanOutcome
import com.neckplace.core.model.ScanUpdateInfo
import com.neckplace.core.model.ScannedNecklaceSummary

/**
 * Zero-dependency pure Kotlin JSON codec matching `docs/API_CONTRACT.md`.
 * Avoids Android's stubbed `org.json` so all HTTP serialization/deserialization
 * runs identically on JVM unit tests and Android devices.
 */
object NecklaceApiJsonCodec {
    fun encodeScanRequest(request: TagVerificationRequest): String = buildString {
        append('{')
        appendField("rawUrl", request.payload.rawUrl)
        append(',')
        appendField("source", request.source.name)
        append(',')
        append(quote("tagHint"))
        append(":{")
        appendField("chipType", request.payload.chipType.name)
        request.uidHex?.trim()?.takeIf { it.isNotEmpty() }?.let { uid ->
            append(',')
            appendField("uidHex", uid)
        }
        append('}')
        append('}')
    }

    fun encodeVerifyAndClaimRequest(
        request: TagVerificationRequest,
        nickname: String?,
    ): String = buildString {
        append('{')
        appendField("rawUrl", request.payload.rawUrl)
        nickname?.trim()?.takeIf { it.isNotEmpty() }?.let { cleanNick ->
            append(',')
            appendField("nickname", cleanNick)
        }
        request.activationCode?.trim()?.takeIf { it.isNotEmpty() }?.let { code ->
            append(',')
            appendField("activationCode", code)
        }
        append('}')
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeScanOutcome(rawBody: String): NecklaceResult<ScanOutcome> {
        return try {
            val root = MiniJsonParser(rawBody).parse() as? Map<String, Any?>
                ?: return NecklaceResult.Failure(NecklaceError.InternalError("Geçersiz sunucu yanıtı (JSON nesnesi bekleniyordu)."))

            val actionStr = root.string("action")
                ?: return NecklaceResult.Failure(NecklaceError.InternalError("Sunucu yanıtında 'action' alanı eksik."))
            val action = ScanAction.entries.firstOrNull { it.name == actionStr.uppercase() }
                ?: return NecklaceResult.Failure(NecklaceError.InternalError("Bilinmeyen tarama aksiyonu: $actionStr"))

            val necklaceMap = root["necklace"] as? Map<String, Any?>
                ?: return NecklaceResult.Failure(NecklaceError.InternalError("Sunucu yanıtında 'necklace' alanı eksik."))

            val summary = ScannedNecklaceSummary(
                serialNo = necklaceMap.string("serialNo").orEmpty(),
                modelCode = necklaceMap.string("modelCode").orEmpty(),
                chipType = parseChipType(necklaceMap.string("chipType")),
                status = parseStatus(necklaceMap.string("status")),
                hasPairGroup = necklaceMap.boolean("hasPairGroup") ?: false,
            )

            val scanUpdate = (root["scanUpdate"] as? Map<String, Any?>)?.let { u ->
                val unlockedIds = (u["unlockedNoteIds"] as? List<Any?>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                ScanUpdateInfo(
                    scanCount = u.int("scanCount") ?: 0,
                    coupleTotalScanCount = u.int("coupleTotalScanCount"),
                    unlockedNoteIds = unlockedIds,
                )
            }

            val lostFound = (root["lostFound"] as? Map<String, Any?>)?.let { lf ->
                lf.string("message")?.let { LostFoundInfo(message = it) }
            }

            NecklaceResult.Success(
                ScanOutcome(
                    action = action,
                    necklace = summary,
                    scanUpdate = scanUpdate,
                    lostFound = lostFound,
                ),
            )
        } catch (e: IllegalArgumentException) {
            NecklaceResult.Failure(NecklaceError.InternalError("Sunucu yanıtı çözümlenemedi: ${e.message}"))
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeClaimResult(rawBody: String): NecklaceResult<ClaimResult> {
        return try {
            val root = MiniJsonParser(rawBody).parse() as? Map<String, Any?>
                ?: return NecklaceResult.Failure(NecklaceError.InternalError("Geçersiz kayıt yanıtı."))

            val necklaceMap = root["necklace"] as? Map<String, Any?>
                ?: return NecklaceResult.Failure(NecklaceError.InternalError("Kayıt yanıtında 'necklace' alanı eksik."))
            val pairMap = root["pairCandidate"] as? Map<String, Any?>

            val necklace = Necklace(
                serialNo = necklaceMap.string("serialNo").orEmpty(),
                chipType = parseChipType(necklaceMap.string("chipType")),
                modelCode = necklaceMap.string("modelCode").orEmpty(),
                pairGroupId = necklaceMap.string("pairGroupId"),
                ownerUid = necklaceMap.string("ownerUid").orEmpty(),
                status = parseStatus(necklaceMap.string("status")),
                nickname = necklaceMap.string("nickname"),
                lostModeEnabled = necklaceMap.boolean("lostModeEnabled") ?: false,
                lostMessage = necklaceMap.string("lostMessage"),
                scanCount = necklaceMap.int("scanCount") ?: 1,
            )

            val pairCandidate = PairCandidate(
                mateClaimed = pairMap?.boolean("mateClaimed") ?: false,
                canStartPairRitual = pairMap?.boolean("canStartPairRitual") ?: false,
            )

            NecklaceResult.Success(
                ClaimResult(
                    necklace = necklace,
                    pairCandidate = pairCandidate,
                ),
            )
        } catch (e: IllegalArgumentException) {
            NecklaceResult.Failure(NecklaceError.InternalError("Kayıt yanıtı çözümlenemedi: ${e.message}"))
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeErrorEnvelope(
        httpStatus: Int,
        rawBody: String,
    ): NecklaceError {
        val parsed = runCatching { MiniJsonParser(rawBody).parse() as? Map<String, Any?> }.getOrNull()
        val errorObj = parsed?.get("error") as? Map<String, Any?>
        val code = errorObj?.string("code")
        val message = errorObj?.string("message")
        val requestId = errorObj?.string("requestId")

        if (!code.isNullOrBlank()) {
            return NecklaceError.fromErrorCode(
                code = code,
                message = message?.takeIf { it.isNotBlank() } ?: defaultMessageForStatus(httpStatus),
                requestId = requestId,
            )
        }

        return when (httpStatus) {
            400 -> NecklaceError.InvalidRequest(message ?: "İstek bilgileri geçersiz.")
            401 -> NecklaceError.Unauthenticated(message ?: "Oturum doğrulanamadı.")
            403 -> NecklaceError.PermissionDenied(message ?: "Bu işlem için yetkiniz yok.")
            404 -> NecklaceError.NotFound(message ?: "İstenen kolye kaydı bulunamadı.")
            409 -> NecklaceError.AlreadyClaimed(message ?: "Bu işlem mevcut durumla çakışıyor.")
            429 -> NecklaceError.RateLimited(message ?: "Çok fazla deneme yapıldı. Lütfen biraz bekle.")
            else -> NecklaceError.InternalError(
                message = message ?: defaultMessageForStatus(httpStatus),
                requestId = requestId,
            )
        }
    }

    private fun parseChipType(raw: String?): ChipType =
        ChipType.entries.firstOrNull { it.name == raw?.uppercase() } ?: ChipType.NTAG_GENERIC

    private fun parseStatus(raw: String?): NecklaceStatus =
        NecklaceStatus.entries.firstOrNull { it.name == raw?.uppercase() } ?: NecklaceStatus.UNCLAIMED

    private fun defaultMessageForStatus(status: Int): String =
        "Sunucu hatası oluştu (HTTP $status)."

    private fun StringBuilder.appendField(key: String, value: String) {
        append(quote(key))
        append(':')
        append(quote(value))
    }

    private fun quote(value: String): String = buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        append(String.format("\\u%04x", ch.code))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }

    private fun Map<String, Any?>.string(key: String): String? = this[key] as? String
    private fun Map<String, Any?>.boolean(key: String): Boolean? = this[key] as? Boolean
    private fun Map<String, Any?>.int(key: String): Int? = (this[key] as? Number)?.toInt()
}

/**
 * Minimal RFC 8259 recursive-descent parser for API responses.
 */
private class MiniJsonParser(private val input: String) {
    private var pos = 0

    fun parse(): Any? {
        skipWhitespace()
        val result = parseValue()
        skipWhitespace()
        if (pos != input.length) {
            throw IllegalArgumentException("Unexpected trailing token at index $pos")
        }
        return result
    }

    private fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= input.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (val ch = input[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected character '$ch' at index $pos")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // '{'
        val map = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == '}') {
            pos++
            return map
        }
        while (true) {
            skipWhitespace()
            if (pos >= input.length || input[pos] != '"') {
                throw IllegalArgumentException("Expected object key at index $pos")
            }
            val key = parseString()
            skipWhitespace()
            expect(':')
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Unterminated object")
            when (input[pos]) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        pos++ // '['
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == ']') {
            pos++
            return list
        }
        while (true) {
            list.add(parseValue())
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Unterminated array")
            when (input[pos]) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
            }
        }
    }

    private fun parseString(): String {
        pos++ // '"'
        val sb = StringBuilder()
        while (pos < input.length) {
            val ch = input[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = input[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > input.length) throw IllegalArgumentException("Invalid unicode escape")
                            val hex = input.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated string")
    }

    private fun parseLiteral(literal: String, value: Any?): Any? {
        if (!input.startsWith(literal, pos)) {
            throw IllegalArgumentException("Expected '$literal' at index $pos")
        }
        pos += literal.length
        return value
    }

    private fun parseNumber(): Number {
        val start = pos
        if (input[pos] == '-') pos++
        while (pos < input.length && input[pos] in '0'..'9') pos++
        var isFloating = false
        if (pos < input.length && input[pos] == '.') {
            isFloating = true
            pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
            isFloating = true
            pos++
            if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        val raw = input.substring(start, pos)
        return if (isFloating) {
            raw.toDouble()
        } else {
            raw.toLongOrNull() ?: throw IllegalArgumentException("Invalid integer '$raw'")
        }
    }

    private fun expect(expected: Char) {
        if (pos >= input.length || input[pos] != expected) {
            throw IllegalArgumentException("Expected '$expected' at index $pos")
        }
        pos++
    }

    private fun skipWhitespace() {
        while (pos < input.length && input[pos] in " \t\r\n") pos++
    }
}
