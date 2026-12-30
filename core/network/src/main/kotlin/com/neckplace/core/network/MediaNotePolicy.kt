package com.neckplace.core.network

import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NoteMediaType
import kotlin.math.abs

/**
 * Zero-budget media note rules aligned 1:1 with hardened `firestore.rules` (`ruleset 9f4ee93a`).
 * No Firebase Storage (Blaze) is required; photo and audio notes reference validated `https://` URLs.
 */
object MediaNotePolicy {
    const val MAX_IMAGE_DIMENSION_PX = 1280
    const val MAX_IMAGE_BYTES = 4 * 1024 * 1024
    const val DEFAULT_WAVEFORM_BARS = 28
    const val NETWORK_TIMEOUT_MS = 5_000
    const val MAX_REDIRECT_HOPS = 3

    // Must remain identical to `isValidUrl(url)` in firestore.rules line 54.
    private val STRICT_HTTPS_URL_REGEX = Regex(
        "^https://[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?([.][A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)+(:[0-9]+)?(/[A-Za-z0-9._~:?#@!$&'()*+,;=%/-]*)?$",
    )

    fun sanitizeStrictHttpsUrl(rawUrl: String?): String? {
        val clean = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (clean.length !in 10..2048 || !STRICT_HTTPS_URL_REGEX.matches(clean)) return null
        return clean
    }

    fun validateMediaNote(
        title: String?,
        body: String,
        mediaType: NoteMediaType,
        mediaUrl: String?,
    ): NecklaceError? {
        val cleanTitle = title?.trim().orEmpty()
        if (cleanTitle.length > SecretNoteDocumentMapper.MAX_TITLE_LENGTH) {
            return NecklaceError.InvalidRequest(
                "Başlık en fazla ${SecretNoteDocumentMapper.MAX_TITLE_LENGTH} karakter olabilir.",
            )
        }
        val cleanBody = body.trim()
        return when (mediaType) {
            NoteMediaType.TEXT -> {
                when {
                    cleanBody.isEmpty() ->
                        NecklaceError.InvalidRequest("Lütfen gizli not mesajını yaz.")
                    cleanBody.length > SecretNoteDocumentMapper.MAX_BODY_LENGTH ->
                        NecklaceError.InvalidRequest(
                            "Mesaj en fazla ${SecretNoteDocumentMapper.MAX_BODY_LENGTH} karakter olabilir.",
                        )
                    !mediaUrl.isNullOrBlank() ->
                        NecklaceError.InvalidRequest("Metin notlarına medya bağlantısı eklenemez.")
                    else -> null
                }
            }
            NoteMediaType.PHOTO, NoteMediaType.AUDIO -> {
                when {
                    cleanBody.length > SecretNoteDocumentMapper.MAX_BODY_LENGTH ->
                        NecklaceError.InvalidRequest(
                            "Açıklama en fazla ${SecretNoteDocumentMapper.MAX_BODY_LENGTH} karakter olabilir.",
                        )
                    sanitizeStrictHttpsUrl(mediaUrl) == null ->
                        NecklaceError.InvalidRequest(
                            "Medya bağlantısı geçerli bir https:// adresi olmalı (localhost ve boşluk içeremez).",
                        )
                    else -> null
                }
            }
        }
    }

    /**
     * Returns the smallest power-of-two `BitmapFactory.Options.inSampleSize` so neither
     * decoded dimension exceeds [maxDimPx].
     */
    fun calculateDownsampleSize(
        width: Int,
        height: Int,
        maxDimPx: Int = MAX_IMAGE_DIMENSION_PX,
    ): Int {
        if (width <= 0 || height <= 0 || maxDimPx <= 0) return 1
        var sampleSize = 1
        while (width / sampleSize > maxDimPx || height / sampleSize > maxDimPx) {
            sampleSize *= 2
        }
        return sampleSize
    }

    /**
     * Generates a stable, aesthetically shaped waveform array from [seed] with values in `0.18f..1.0f`.
     */
    fun generateDeterministicWaveform(
        seed: String,
        barCount: Int = DEFAULT_WAVEFORM_BARS,
    ): List<Float> {
        if (barCount <= 0) return emptyList()
        var state = seed.ifBlank { "neckplace-audio" }.fold(1125899906842597L) { acc, ch ->
            acc * 31L + ch.code.toLong()
        }
        if (state == 0L) state = 0x5EED_CAFE_BABEL
        return List(barCount) { index ->
            state = state xor (state shl 13)
            state = state xor (state ushr 7)
            state = state xor (state shl 17)
            val normalized = (abs(state % 1000L) / 1000f)
            val centerDistance = abs((index.toFloat() / (barCount - 1).coerceAtLeast(1)) - 0.5f)
            val envelope = 1f - (centerDistance * 0.55f)
            (0.18f + (normalized * 0.82f * envelope)).coerceIn(0.18f, 1.0f)
        }
    }

    fun formatDurationMs(durationMs: Long): String {
        val safeSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
        val minutes = safeSeconds / 60L
        val seconds = safeSeconds % 60L
        return String.format(java.util.Locale.ROOT, "%02d:%02d", minutes, seconds)
    }

    fun mediaTypeLabelTr(mediaType: NoteMediaType): String = when (mediaType) {
        NoteMediaType.TEXT -> "Metin"
        NoteMediaType.PHOTO -> "Fotoğraf"
        NoteMediaType.AUDIO -> "Sesli Not"
    }
}
