package com.neckplace.core.database

import com.neckplace.core.model.SharedTheme

data class CoupleWidgetSnapshot(
    val isSignedIn: Boolean = false,
    val isPaired: Boolean = false,
    val coupleId: String = "",
    val currentUid: String = "",
    val daysLabel: String = "342 Gün",
    val daysSubtitle: String = "Neckplace uygulamasını aç",
    val partnerName: String = "Eşleşme bekleniyor",
    val partnerMoodLabel: String = "Bağlantı yok",
    val sharedThemeName: String = SharedTheme.OBSIDIAN_GOLD.name,
    val hapticEnabled: Boolean = true,
    val lastFeedback: String = "",
    val lastFeedbackAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

/**
 * Pure Kotlin state encoding, sanitization, TTL feedback, and quick-pulse gating
 * for the Neckplace Jetpack Glance home screen widget.
 */
object CoupleWidgetPolicy {
    const val MAX_TITLE_LENGTH = 36
    const val MAX_SUBTITLE_LENGTH = 56
    const val MAX_FEEDBACK_LENGTH = 64
    const val FEEDBACK_TTL_MS = 120_000L
    private const val SERIALIZED_FIELD_COUNT = 13

    fun sanitizeText(
        raw: String?,
        fallback: String,
        maxLength: Int = MAX_TITLE_LENGTH,
    ): String {
        val collapsed = raw
            .orEmpty()
            .replace('\n', ' ')
            .replace('\r', ' ')
            .trim()
            .replace(Regex("\\s+"), " ")
        if (collapsed.isEmpty()) return fallback
        if (collapsed.length <= maxLength) return collapsed
        return collapsed.take((maxLength - 1).coerceAtLeast(1)).trimEnd() + "…"
    }

    fun resolveTheme(themeName: String?): SharedTheme {
        return SharedTheme.entries.firstOrNull {
            it.name.equals(themeName?.trim(), ignoreCase = true)
        } ?: SharedTheme.OBSIDIAN_GOLD
    }

    fun canSendQuickPulse(snapshot: CoupleWidgetSnapshot): Boolean {
        return snapshot.isSignedIn &&
            snapshot.currentUid.isNotBlank() &&
            snapshot.coupleId.isNotBlank()
    }

    fun isRemoteCoupleId(coupleId: String): Boolean {
        val clean = coupleId.trim()
        return clean.isNotEmpty() &&
            !clean.startsWith("cpl_debug_") &&
            !clean.startsWith("cpl_pair_")
    }

    fun resolveActiveFeedback(
        snapshot: CoupleWidgetSnapshot,
        nowMillis: Long = System.currentTimeMillis(),
    ): String? {
        val clean = snapshot.lastFeedback.trim()
        if (clean.isEmpty() || snapshot.lastFeedbackAtMillis <= 0L) return null
        val age = nowMillis - snapshot.lastFeedbackAtMillis
        return if (age in 0L..FEEDBACK_TTL_MS) clean else null
    }

    fun formatPulseSentFeedback(isRemote: Boolean): String {
        return if (isRemote) {
            "Seni Düşünüyorum gönderildi"
        } else {
            "Örnek dokunuş kaydedildi"
        }
    }

    fun statusBadgeText(snapshot: CoupleWidgetSnapshot): String = when {
        !snapshot.isSignedIn -> "Giriş yap"
        !snapshot.isPaired -> "Eşleşme bekleniyor"
        isRemoteCoupleId(snapshot.coupleId) -> "Bağlı"
        else -> "Önizleme"
    }

    fun encodeSnapshot(snapshot: CoupleWidgetSnapshot): String {
        val fields = listOf(
            if (snapshot.isSignedIn) "1" else "0",
            if (snapshot.isPaired) "1" else "0",
            snapshot.coupleId.trim(),
            snapshot.currentUid.trim(),
            sanitizeText(snapshot.daysLabel, "Tarih Ekle", MAX_TITLE_LENGTH),
            sanitizeText(snapshot.daysSubtitle, "Neckplace", MAX_SUBTITLE_LENGTH),
            sanitizeText(snapshot.partnerName, "Eşleşme bekleniyor", MAX_TITLE_LENGTH),
            sanitizeText(snapshot.partnerMoodLabel, "Bağlantı yok", MAX_TITLE_LENGTH),
            resolveTheme(snapshot.sharedThemeName).name,
            if (snapshot.hapticEnabled) "1" else "0",
            sanitizeText(snapshot.lastFeedback, "", MAX_FEEDBACK_LENGTH),
            snapshot.lastFeedbackAtMillis.coerceAtLeast(0L).toString(),
            snapshot.updatedAtMillis.coerceAtLeast(0L).toString(),
        )
        return MemoryInteractionPolicy.encodeStringList(fields)
    }

    fun decodeSnapshot(raw: String?): CoupleWidgetSnapshot {
        if (raw.isNullOrBlank()) return CoupleWidgetSnapshot()
        val fields = MemoryInteractionPolicy.decodeStringList(raw)
        if (fields.size < SERIALIZED_FIELD_COUNT) return CoupleWidgetSnapshot()
        return CoupleWidgetSnapshot(
            isSignedIn = fields[0] == "1",
            isPaired = fields[1] == "1",
            coupleId = fields[2].trim(),
            currentUid = fields[3].trim(),
            daysLabel = sanitizeText(fields[4], "Tarih Ekle", MAX_TITLE_LENGTH),
            daysSubtitle = sanitizeText(fields[5], "Neckplace", MAX_SUBTITLE_LENGTH),
            partnerName = sanitizeText(fields[6], "Eşleşme bekleniyor", MAX_TITLE_LENGTH),
            partnerMoodLabel = sanitizeText(fields[7], "Bağlantı yok", MAX_TITLE_LENGTH),
            sharedThemeName = resolveTheme(fields[8]).name,
            hapticEnabled = fields[9] != "0",
            lastFeedback = sanitizeText(fields[10], "", MAX_FEEDBACK_LENGTH),
            lastFeedbackAtMillis = fields[11].toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
            updatedAtMillis = fields[12].toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
        )
    }
}
