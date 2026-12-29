package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.NecklaceTagPayload
import java.net.URI

/**
 * Parses Neckplace App Link / NDEF URI records (`https://neckplace.app/t/{serialNo}`).
 * Supports NTAG213 / NTAG215 / NTAG216 / generic NDEF URLs and NTAG 424 DNA SUN parameters
 * (`picc`, `cmac`).
 */
object NecklaceUriParser {
    private const val EXPECTED_SCHEME = "https"
    private const val EXPECTED_HOST = "neckplace.app"
    private const val TAG_PATH_PREFIX = "/t/"
    private val SERIAL_REGEX = Regex("^[A-Za-z0-9_-]{3,64}$")

    fun parse(
        rawUrl: String,
        detectedNdefMaxBytes: Int? = null,
    ): Result<NecklaceTagPayload> {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrElse {
            return Result.failure(IllegalArgumentException("Malformed NFC URI"))
        }
        if (!EXPECTED_SCHEME.equals(uri.scheme, ignoreCase = true) ||
            !EXPECTED_HOST.equals(uri.host, ignoreCase = true)
        ) {
            return Result.failure(IllegalArgumentException("Unsupported NFC host"))
        }
        val path = uri.path.orEmpty()
        if (!path.startsWith(TAG_PATH_PREFIX)) {
            return Result.failure(IllegalArgumentException("Unsupported NFC path"))
        }
        val serialNo = path.removePrefix(TAG_PATH_PREFIX).trim('/')
        if (!SERIAL_REGEX.matches(serialNo)) {
            return Result.failure(IllegalArgumentException("Invalid necklace serial number"))
        }

        val queryParams = parseQuery(uri.rawQuery)
        val picc = queryParams["picc"]?.takeIf { it.isNotBlank() }
        val cmac = queryParams["cmac"]?.takeIf { it.isNotBlank() }
        val chipType = if (picc != null && cmac != null) {
            ChipType.NTAG424_DNA
        } else {
            NfcTagClassifier.classifyByMaxSize(detectedNdefMaxBytes)
        }

        return Result.success(
            NecklaceTagPayload(
                rawUrl = rawUrl.trim(),
                serialNo = serialNo,
                chipType = chipType,
                piccData = picc,
                cmac = cmac,
            ),
        )
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split('&')
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx) to pair.substring(idx + 1)
            }
            .toMap()
    }
}
