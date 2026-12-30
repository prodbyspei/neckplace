package com.neckplace.core.network

import com.neckplace.core.model.PulseEvent
import com.neckplace.core.model.PulseType

/**
 * Pure JVM specification for Android `VibrationEffect.createWaveform`.
 * `timings[i]` is duration in milliseconds; `amplitudes[i]` is strength in `0..255`.
 */
class PulsePatternSpec(
    val timings: LongArray,
    val amplitudes: IntArray,
    val repeatIndex: Int = -1,
)

/**
 * Pure Kotlin mapper and vibration pattern catalog for `/couples/{coupleId}/pulses/{pulseId}`.
 * Strictly aligned with `firestore.rules`:
 * - create keys: `['senderUid', 'type', 'createdAt']` (no `readAt`)
 * - partner read-receipt update keys: `['readAt']`
 */
object PulseDocumentMapper {
    const val MAX_OBSERVED_PULSES = 20L

    fun patternFor(type: PulseType): PulsePatternSpec = when (type) {
        PulseType.HEARTBEAT -> PulsePatternSpec(
            timings = longArrayOf(0L, 75L, 90L, 120L, 260L, 75L, 90L, 120L),
            amplitudes = intArrayOf(0, 220, 0, 255, 0, 175, 0, 210),
        )
        PulseType.MISS_YOU -> PulsePatternSpec(
            timings = longArrayOf(0L, 180L, 140L, 240L),
            amplitudes = intArrayOf(0, 140, 0, 190),
        )
        PulseType.HUG -> PulsePatternSpec(
            timings = longArrayOf(0L, 140L, 60L, 220L, 60L, 320L),
            amplitudes = intArrayOf(0, 110, 0, 180, 0, 235),
        )
        PulseType.THINKING -> PulsePatternSpec(
            timings = longArrayOf(0L, 45L, 110L, 55L),
            amplitudes = intArrayOf(0, 150, 0, 130),
        )
    }

    fun displayLabelTr(type: PulseType): String = when (type) {
        PulseType.HEARTBEAT -> "Kalp Atışı"
        PulseType.MISS_YOU -> "Seni Özledim"
        PulseType.HUG -> "Sarıl"
        PulseType.THINKING -> "Seni Düşünüyorum"
    }

    fun shortLabelTr(type: PulseType): String = when (type) {
        PulseType.HEARTBEAT -> "Kalp"
        PulseType.MISS_YOU -> "Özledim"
        PulseType.HUG -> "Sarıl"
        PulseType.THINKING -> "Düşün"
    }

    fun descriptionTr(type: PulseType): String = when (type) {
        PulseType.HEARTBEAT -> "Çift ritimli kalp atışı titreşimi"
        PulseType.MISS_YOU -> "Yavaş ve derin özlem titreşimi"
        PulseType.HUG -> "Yükselen sıcak sarılma ritmi"
        PulseType.THINKING -> "Hafif ve zarif çift dokunuş"
    }

    fun buildCreatePulseDocument(
        senderUid: String,
        type: PulseType,
        serverTimestamp: Any,
    ): Map<String, Any> = linkedMapOf(
        "senderUid" to senderUid,
        "type" to type.name,
        "createdAt" to serverTimestamp,
    )

    fun buildMarkReadUpdate(serverTimestamp: Any): Map<String, Any> = linkedMapOf(
        "readAt" to serverTimestamp,
    )

    fun mapToPulseEvent(
        data: Map<String, Any?>,
        id: String,
        timestampMillisExtractor: (Any?) -> Long?,
    ): PulseEvent? {
        val senderUid = (data["senderUid"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val rawType = (data["type"] as? String)?.uppercase() ?: return null
        val type = PulseType.entries.firstOrNull { it.name == rawType } ?: return null
        val createdAtMillis = timestampMillisExtractor(data["createdAt"]) ?: return null
        val readAtMillis = timestampMillisExtractor(data["readAt"])
        return PulseEvent(
            id = id,
            senderUid = senderUid,
            type = type,
            createdAtEpochMillis = createdAtMillis,
            readAtEpochMillis = readAtMillis,
        )
    }

    fun isIncomingUnread(event: PulseEvent, currentUid: String): Boolean =
        currentUid.isNotBlank() && event.senderUid != currentUid && event.readAtEpochMillis == null
}
