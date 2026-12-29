package com.neckplace.core.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable

sealed interface NfcWriteResult {
    data class Success(
        val serialNo: String,
        val tagUrl: String,
        val uidHex: String?,
        val bytesWritten: Int,
        val verified: Boolean,
    ) : NfcWriteResult

    data class ReadOnly(val uidHex: String?) : NfcWriteResult

    data class InsufficientCapacity(
        val requiredBytes: Int,
        val maxBytes: Int,
        val uidHex: String?,
    ) : NfcWriteResult

    data class VerificationFailed(
        val expectedSerialNo: String,
        val reason: String,
        val uidHex: String?,
    ) : NfcWriteResult

    data class UnsupportedTag(val uidHex: String?) : NfcWriteResult

    data class Error(
        val message: String,
        val uidHex: String? = null,
    ) : NfcWriteResult
}

/**
 * Pure Kotlin validation and verification helpers for provisioning Neckplace test tags.
 */
object NfcProvisionSpec {
    private val SERIAL_REGEX = Regex("^[A-Za-z0-9_-]{3,64}$")

    fun buildTagUrl(serialNo: String): Result<String> {
        val clean = serialNo.trim()
        if (!SERIAL_REGEX.matches(clean)) {
            return Result.failure(
                IllegalArgumentException("Seri numarası 3–64 karakter olmalı (harf, rakam, - veya _)."),
            )
        }
        return Result.success("${NdefMessageParser.TAG_URL_PREFIX}$clean")
    }

    /**
     * Conservative NDEF byte-size estimate for URI record + AAR record headers and payloads.
     */
    fun estimateMessageBytes(
        tagUrl: String,
        packageName: String = NdefMessageParser.APP_PACKAGE_NAME,
    ): Int {
        // Short-record URI (without "https://" prefix byte) + overhead + external AAR record overhead
        val uriPayloadBytes = 1 + tagUrl.removePrefix("https://").toByteArray(Charsets.UTF_8).size
        val uriRecordBytes = 4 + uriPayloadBytes
        val aarTypeBytes = "android.com:pkg".toByteArray(Charsets.US_ASCII).size
        val aarPayloadBytes = packageName.toByteArray(Charsets.UTF_8).size
        val aarRecordBytes = 3 + aarTypeBytes + aarPayloadBytes
        return uriRecordBytes + aarRecordBytes
    }

    fun verifyReadBack(
        expectedSerialNo: String,
        parsed: ParsedNdefTag,
    ): Boolean {
        if (parsed.hasForeignAppRecord) return false
        if (parsed.appRecordPackage != NdefMessageParser.APP_PACKAGE_NAME) return false
        val event = parsed.event as? NfcReadEvent.Success ?: return false
        return event.payload.serialNo == expectedSerialNo.trim()
    }
}

/**
 * Writes a Neckplace NDEF URI record + Android Application Record (AAR) to writable NFC tags
 * (NTAG213 / NTAG215 / NTAG216 and other standard NDEF tags) and reads the message back to confirm provisioning.
 */
class NfcTagWriter {
    fun writeProvisionTag(
        tag: Tag,
        serialNo: String,
    ): NfcWriteResult {
        val uidHex = NdefTagExtractor.bytesToHex(tag.id)
        val cleanSerial = serialNo.trim()
        val tagUrl = NfcProvisionSpec.buildTagUrl(cleanSerial).getOrElse { error ->
            return NfcWriteResult.Error(error.message ?: "Geçersiz seri numarası.", uidHex)
        }

        val message = NdefMessage(
            arrayOf(
                NdefRecord.createUri(tagUrl),
                NdefRecord.createApplicationRecord(NdefMessageParser.APP_PACKAGE_NAME),
            ),
        )
        val requiredBytes = message.toByteArray().size

        val ndef = Ndef.get(tag)
        if (ndef != null) {
            return runCatching {
                ndef.connect()
                try {
                    if (!ndef.isWritable) {
                        return@runCatching NfcWriteResult.ReadOnly(uidHex)
                    }
                    if (requiredBytes > ndef.maxSize) {
                        return@runCatching NfcWriteResult.InsufficientCapacity(
                            requiredBytes = requiredBytes,
                            maxBytes = ndef.maxSize,
                            uidHex = uidHex,
                        )
                    }
                    ndef.writeNdefMessage(message)
                    val readBack = runCatching { ndef.ndefMessage }.getOrNull()
                    if (readBack == null) {
                        return@runCatching NfcWriteResult.Success(
                            serialNo = cleanSerial,
                            tagUrl = tagUrl,
                            uidHex = uidHex,
                            bytesWritten = requiredBytes,
                            verified = false,
                        )
                    }
                    val parsed = NdefMessageParser.parseMessage(readBack, uidHex)
                    if (!NfcProvisionSpec.verifyReadBack(cleanSerial, parsed)) {
                        return@runCatching NfcWriteResult.VerificationFailed(
                            expectedSerialNo = cleanSerial,
                            reason = "Yazılan veri geri okunduğunda doğrulanamadı.",
                            uidHex = uidHex,
                        )
                    }
                    NfcWriteResult.Success(
                        serialNo = cleanSerial,
                        tagUrl = tagUrl,
                        uidHex = uidHex,
                        bytesWritten = requiredBytes,
                        verified = true,
                    )
                } finally {
                    runCatching { ndef.close() }
                }
            }.getOrElse { error ->
                NfcWriteResult.Error(error.message ?: "Etikete yazılırken hata oluştu.", uidHex)
            }
        }

        val formatable = NdefFormatable.get(tag) ?: return NfcWriteResult.UnsupportedTag(uidHex)
        return runCatching {
            formatable.connect()
            try {
                formatable.format(message)
                NfcWriteResult.Success(
                    serialNo = cleanSerial,
                    tagUrl = tagUrl,
                    uidHex = uidHex,
                    bytesWritten = requiredBytes,
                    verified = false,
                )
            } finally {
                runCatching { formatable.close() }
            }
        }.getOrElse { error ->
            NfcWriteResult.Error(error.message ?: "Etiket biçimlendirilirken hata oluştu.", uidHex)
        }
    }
}
