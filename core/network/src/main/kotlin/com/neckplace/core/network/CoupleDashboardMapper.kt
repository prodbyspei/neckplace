package com.neckplace.core.network

import com.neckplace.core.model.Couple
import com.neckplace.core.model.CoupleStatus
import com.neckplace.core.model.Mood
import com.neckplace.core.model.SharedTheme
import com.neckplace.core.model.UserProfile
import java.util.Locale

data class HomeDashboardState(
    val isPaired: Boolean = false,
    val isCoupleActive: Boolean = false,
    val daysTogetherLabel: String = "342 Gün",
    val daysTogetherSubtitle: String = "Birlikte geçen zaman (örnek veri · düzenlemek için dokun)",
    val datesSummaryLabel: String = "Yıldönümü ve tanışma tarihi ekle",
    val streakCount: Int = 0,
    val streakLabel: String = "Seri: 0",
    val totalScanCount: Int = 0,
    val sharedThemeLabel: String = "Obsidyen Altın",
    val lastTouchTitle: String = "Son Bağlantı",
    val lastTouchLabel: String = "Henüz yok",
    val lastTouchStatusLabel: String = "● Eşleşme bekleniyor",
    val lastTouchActive: Boolean = false,
    val partnerDisplayName: String? = null,
    val partnerInitials: String? = null,
    val partnerMoodLabel: String? = null,
    val partnerStatusLabel: String? = null,
    val quickNoteTitle: String = "Bekleyen Not",
    val quickNoteLabel: String = "1 Örnek Not",
    val quickNoteSubtitle: String = "NFC ile aç →",
    val isUsingSampleData: Boolean = true,
)

/**
 * Pure Kotlin state builder for the `Biz` Home Dashboard.
 * Keeps UI formatting, Turkish relative times, initials, and unpaired fallbacks unit-testable.
 */
object CoupleDashboardMapper {
    private val TURKISH_LOCALE = Locale.forLanguageTag("tr-TR")
    private const val MINUTE_MS = 60_000L
    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 86_400_000L

    fun resolvePartnerUid(couple: Couple?, currentUid: String): String? {
        if (couple == null || currentUid.isBlank()) return null
        return couple.memberIds.firstOrNull { it.isNotBlank() && it != currentUid }
    }

    fun extractInitials(displayName: String): String {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "NP"
            parts.size == 1 -> parts.first().take(2).uppercase(TURKISH_LOCALE)
            else -> (parts.first().take(1) + parts.last().take(1)).uppercase(TURKISH_LOCALE)
        }
    }

    fun formatSharedThemeTr(theme: SharedTheme): String = when (theme) {
        SharedTheme.OBSIDIAN_GOLD -> "Obsidyen Altın"
        SharedTheme.SILVER_MOON -> "Gümüş Ay"
        SharedTheme.ROSE_QUARTZ -> "Rose Kuvars"
    }

    fun formatMoodTr(mood: Mood): String = when (mood) {
        Mood.HAPPY -> "Mutlu"
        Mood.MISSING_YOU -> "Özledim"
        Mood.HUG -> "Sarılmak İstiyorum"
        Mood.TIRED -> "Yorgun"
        Mood.BUSY -> "Meşgul"
        Mood.LOVE -> "Aşık"
        Mood.NONE -> "Ruh Hali Yok"
    }

    fun formatRelativeTimeTr(
        timestampMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        if (timestampMillis == null || timestampMillis <= 0L) return "Henüz yok"
        val delta = (nowMillis - timestampMillis).coerceAtLeast(0L)
        return when {
            delta < MINUTE_MS -> "Az önce"
            delta < HOUR_MS -> "${delta / MINUTE_MS} dk önce"
            delta < DAY_MS -> "${delta / HOUR_MS} sa önce"
            delta < DAY_MS * 2 -> "Dün"
            else -> "${delta / DAY_MS} gün önce"
        }
    }

    fun buildDashboardState(
        couple: Couple?,
        partnerProfile: UserProfile?,
        dates: RelationshipDates,
        totalNecklaceScans: Int,
        lastPulseEpochMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
        isDebugPartnerPreview: Boolean = false,
        partnerMoodUpdatedAtMillis: Long? = null,
    ): HomeDashboardState {
        val isPaired = couple != null
        val isCoupleActive = couple?.status == CoupleStatus.ACTIVE
        val annivMillis = dates.anniversaryDateEpochMillis
        val metMillis = dates.firstMetDateEpochMillis
        val startEpoch = annivMillis ?: metMillis

        val daysTogetherLabel = when {
            startEpoch != null -> "${CoupleDocumentMapper.daysTogetherSince(startEpoch, nowMillis)} Gün"
            isPaired -> "Tarih Ekle"
            else -> "342 Gün"
        }
        val daysTogetherSubtitle = when {
            annivMillis != null -> "Yıldönümü: ${CoupleDocumentMapper.formatEpochForDisplay(annivMillis)}"
            metMillis != null -> "Tanışma: ${CoupleDocumentMapper.formatEpochForDisplay(metMillis)}"
            isPaired -> "Özel gününüzü ve ortak temanızı belirlemek için dokun"
            else -> "Birlikte geçen zaman (örnek veri · düzenlemek için dokun)"
        }
        val datesSummaryLabel = when {
            annivMillis != null && metMillis != null ->
                "Yıldönümü: ${CoupleDocumentMapper.formatEpochForDisplay(annivMillis)} · Tanışma: ${CoupleDocumentMapper.formatEpochForDisplay(metMillis)}"
            annivMillis != null -> "Yıldönümü: ${CoupleDocumentMapper.formatEpochForDisplay(annivMillis)}"
            metMillis != null -> "Tanışma: ${CoupleDocumentMapper.formatEpochForDisplay(metMillis)}"
            else -> "Yıldönümü ve tanışma tarihi ekle"
        }

        val resolvedTheme = couple?.sharedTheme ?: SharedTheme.OBSIDIAN_GOLD
        val themeLabel = formatSharedThemeTr(resolvedTheme)
        val streakCount = couple?.streakCount ?: 0
        val effectiveScans = (couple?.totalScanCount ?: 0).takeIf { it > 0 } ?: totalNecklaceScans.coerceAtLeast(0)

        val lastTouchLabel = when {
            lastPulseEpochMillis != null -> formatRelativeTimeTr(lastPulseEpochMillis, nowMillis)
            effectiveScans > 0 -> "$effectiveScans Okutma"
            else -> "Henüz yok"
        }
        val lastTouchTitle = if (lastPulseEpochMillis != null || effectiveScans == 0) {
            "Son Bağlantı"
        } else {
            "Toplam Okutma"
        }
        val lastTouchStatusLabel = when {
            lastPulseEpochMillis != null -> "● Az önce hissedildi"
            isCoupleActive -> "● Aktif bağ"
            isPaired -> "● Eşleşme onayı bekliyor"
            else -> "● Eşleşme bekleniyor"
        }

        val partnerName = partnerProfile?.displayName?.trim()?.takeIf { it.isNotEmpty() }
        val partnerStatusLabel = when {
            !isPaired -> null
            isDebugPartnerPreview -> "Örnek partner · $themeLabel"
            isCoupleActive -> "Ortak tema: $themeLabel"
            else -> "Bağlantı hazırlanıyor"
        }

        val partnerMoodBadge = partnerProfile?.let {
            MoodSyncMapper.formatMoodBadgeLabelTr(it.mood, partnerMoodUpdatedAtMillis, nowMillis)
        }

        return HomeDashboardState(
            isPaired = isPaired,
            isCoupleActive = isCoupleActive,
            daysTogetherLabel = daysTogetherLabel,
            daysTogetherSubtitle = daysTogetherSubtitle,
            datesSummaryLabel = datesSummaryLabel,
            streakCount = streakCount,
            streakLabel = "Seri: $streakCount",
            totalScanCount = effectiveScans,
            sharedThemeLabel = themeLabel,
            lastTouchTitle = lastTouchTitle,
            lastTouchLabel = lastTouchLabel,
            lastTouchStatusLabel = lastTouchStatusLabel,
            lastTouchActive = lastPulseEpochMillis != null || isCoupleActive,
            partnerDisplayName = partnerName,
            partnerInitials = partnerName?.let { extractInitials(it) },
            partnerMoodLabel = partnerMoodBadge,
            partnerStatusLabel = partnerStatusLabel,
            quickNoteTitle = if (isPaired) "Gizli Notlar" else "Bekleyen Not",
            quickNoteLabel = if (isPaired) "Not Bırak" else "1 Örnek Not",
            quickNoteSubtitle = if (isPaired) "NFC ile açılır →" else "NFC ile aç →",
            isUsingSampleData = !isPaired && startEpoch == null,
        )
    }
}
