package com.neckplace.core.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord

data class ParsedNdefTag(
    val event: NfcReadEvent,
    val appRecordPackage: String? = null,
    val hasForeignAppRecord: Boolean = false,
)

/**
 * Parses full NDEF messages (URI + Android Application Record / AAR) and incoming App Link /
 * NFC intents. Keeps pure Kotlin entry points for JVM unit testing without Robolectric.
 */
object NdefMessageParser {
    const val APP_PACKAGE_NAME = "com.neckplace.app"
    const val TAG_URL_PREFIX = "https://neckplace.app/t/"
    private const val AAR_TYPE_NAME = "android.com:pkg"

    fun parseMessage(
        message: NdefMessage?,
        uidHex: String? = null,
        detectedNdefMaxBytes: Int? = null,
    ): ParsedNdefTag {
        if (message == null || message.records.isEmpty()) {
            return ParsedNdefTag(event = NfcReadEvent.EmptyTag(uidHex = uidHex))
        }
        val uriCandidates = mutableListOf<String>()
        val aarPackages = mutableListOf<String>()

        for (record in message.records) {
            if (isAarRecord(record)) {
                val pkg = record.payload.toString(Charsets.UTF_8).trim()
                if (pkg.isNotEmpty()) aarPackages.add(pkg)
            } else {
                record.toUri()?.toString()?.let { uriCandidates.add(it) }
            }
        }
        return parseRecords(
            uriCandidates = uriCandidates,
            aarPackages = aarPackages,
            uidHex = uidHex,
            detectedNdefMaxBytes = detectedNdefMaxBytes,
        )
    }

    fun parseRecords(
        uriCandidates: List<String>,
        aarPackages: List<String>,
        uidHex: String? = null,
        detectedNdefMaxBytes: Int? = null,
    ): ParsedNdefTag {
        val matchingAar = aarPackages.firstOrNull { it == APP_PACKAGE_NAME }
        val firstAar = matchingAar ?: aarPackages.firstOrNull()
        val hasForeignAar = aarPackages.isNotEmpty() && matchingAar == null

        if (hasForeignAar && uriCandidates.isEmpty()) {
            return ParsedNdefTag(
                event = NfcReadEvent.InvalidTag(
                    reason = "Bu etiket farklı bir uygulamaya ($firstAar) ait.",
                    uidHex = uidHex,
                ),
                appRecordPackage = firstAar,
                hasForeignAppRecord = true,
            )
        }

        val event = NdefTagExtractor.extractNecklaceEvent(
            uriCandidates = uriCandidates,
            uidHex = uidHex,
            detectedNdefMaxBytes = detectedNdefMaxBytes,
        )
        return ParsedNdefTag(
            event = event,
            appRecordPackage = firstAar,
            hasForeignAppRecord = hasForeignAar,
        )
    }

    /**
     * Parses a deep-link or NFC launch URL (from Intent.dataString) into an [NfcReadEvent].
     * Returns null when the URI is unrelated (e.g. launcher start or non-tag link).
     */
    fun parseLaunchUri(dataUriString: String?): NfcReadEvent? {
        if (dataUriString.isNullOrBlank()) return null
        val trimmed = dataUriString.trim()
        if (!trimmed.startsWith("https://neckplace.app/t/", ignoreCase = true) &&
            !trimmed.startsWith("http://neckplace.app/t/", ignoreCase = true)
        ) {
            return null
        }
        val parsed = NecklaceUriParser.parse(trimmed)
        return if (parsed.isSuccess) {
            NfcReadEvent.Success(payload = parsed.getOrThrow())
        } else {
            NfcReadEvent.InvalidTag(
                reason = parsed.exceptionOrNull()?.message ?: "Geçersiz Neckplace bağlantısı.",
            )
        }
    }

    private fun isAarRecord(record: NdefRecord): Boolean {
        if (record.tnf != NdefRecord.TNF_EXTERNAL_TYPE) return false
        val typeName = String(record.type, Charsets.US_ASCII)
        return typeName == AAR_TYPE_NAME
    }
}
