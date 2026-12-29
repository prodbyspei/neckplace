package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType

/**
 * Classifies standard NDEF NFC tags from their writable NDEF maxSize (bytes).
 * Typical usable capacities:
 * - NTAG213: ~137-144 bytes
 * - NTAG215: ~492-504 bytes
 * - NTAG216: ~868-888 bytes
 */
object NfcTagClassifier {
    const val NTAG213_TYPICAL_MAX_BYTES = 137
    private const val NTAG213_UPPER_BOUND = 180
    private const val NTAG215_UPPER_BOUND = 600

    fun classifyByMaxSize(ndefMaxBytes: Int?): ChipType {
        if (ndefMaxBytes == null || ndefMaxBytes <= 0) return ChipType.NTAG_GENERIC
        return when {
            ndefMaxBytes <= NTAG213_UPPER_BOUND -> ChipType.NTAG213
            ndefMaxBytes <= NTAG215_UPPER_BOUND -> ChipType.NTAG215
            else -> ChipType.NTAG216
        }
    }
}
