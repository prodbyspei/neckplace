package com.neckplace.core.nfc

import com.neckplace.core.model.NecklaceTagPayload

sealed interface NfcReadEvent {
    data class Success(
        val payload: NecklaceTagPayload,
        val uidHex: String? = null,
    ) : NfcReadEvent

    data class InvalidTag(
        val reason: String,
        val uidHex: String? = null,
    ) : NfcReadEvent

    data class EmptyTag(
        val uidHex: String? = null,
    ) : NfcReadEvent

    data class Error(
        val message: String,
    ) : NfcReadEvent
}

/**
 * Pure Kotlin helper that evaluates URI candidates read from an NDEF tag so extraction logic
 * can be unit-tested without an Android device or Robolectric.
 */
object NdefTagExtractor {
    fun extractNecklaceEvent(
        uriCandidates: List<String>,
        uidHex: String? = null,
        detectedNdefMaxBytes: Int? = null,
    ): NfcReadEvent {
        if (uriCandidates.isEmpty()) {
            return NfcReadEvent.EmptyTag(uidHex = uidHex)
        }
        var lastError: String? = null
        for (rawUri in uriCandidates) {
            val parsed = NecklaceUriParser.parse(rawUri, detectedNdefMaxBytes = detectedNdefMaxBytes)
            if (parsed.isSuccess) {
                return NfcReadEvent.Success(
                    payload = parsed.getOrThrow(),
                    uidHex = uidHex,
                )
            }
            lastError = parsed.exceptionOrNull()?.message
        }
        return NfcReadEvent.InvalidTag(
            reason = lastError ?: "Bu etiket geçerli bir Neckplace kolyesi değil.",
            uidHex = uidHex,
        )
    }

    fun bytesToHex(bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty()) return null
        return bytes.joinToString(separator = "") { "%02X".format(it) }
    }
}
