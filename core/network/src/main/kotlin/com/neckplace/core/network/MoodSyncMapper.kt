package com.neckplace.core.network

import com.neckplace.core.model.Mood
import com.neckplace.core.model.UserProfile

data class UserMoodObservation(
    val profile: UserProfile,
    val moodUpdatedAtMillis: Long? = null,
)

/**
 * Pure Kotlin helper for one-tap live mood updates on `/users/{uid}` and partner mood display.
 * Strictly aligned with `firestore.rules`:
 * changing `mood` MUST also set `moodUpdatedAt == request.time` and `updatedAt == request.time`.
 */
object MoodSyncMapper {
    private const val FRESH_WINDOW_MS = 2 * 3_600_000L

    val SELECTABLE_MOODS: List<Mood> = listOf(
        Mood.HAPPY,
        Mood.MISSING_YOU,
        Mood.LOVE,
        Mood.HUG,
        Mood.TIRED,
        Mood.BUSY,
    )

    fun buildMoodUpdate(
        mood: Mood,
        serverTimestamp: Any,
    ): Map<String, Any> = linkedMapOf(
        "mood" to mood.name,
        "moodUpdatedAt" to serverTimestamp,
        "updatedAt" to serverTimestamp,
    )

    fun shortLabelTr(mood: Mood): String = when (mood) {
        Mood.HAPPY -> "Mutlu"
        Mood.MISSING_YOU -> "Özledim"
        Mood.HUG -> "Sarıl"
        Mood.TIRED -> "Yorgun"
        Mood.BUSY -> "Meşgul"
        Mood.LOVE -> "Aşık"
        Mood.NONE -> "Nötr"
    }

    fun descriptionTr(mood: Mood): String = when (mood) {
        Mood.HAPPY -> "Enerjik ve neşeli hissediyorum"
        Mood.MISSING_YOU -> "Şu an aklımdasın, özledim"
        Mood.LOVE -> "Kalbimin her yeri seninle"
        Mood.HUG -> "Kocaman bir sarılmaya ihtiyacım var"
        Mood.TIRED -> "Biraz dinlenmeye ihtiyacım var"
        Mood.BUSY -> "Yoğunum ama aklımdasın"
        Mood.NONE -> "Belirtilmedi"
    }

    fun formatMoodBadgeLabelTr(
        mood: Mood,
        moodUpdatedAtMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        val base = shortLabelTr(mood)
        if (moodUpdatedAtMillis == null || moodUpdatedAtMillis <= 0L) return base
        return "$base · ${CoupleDashboardMapper.formatRelativeTimeTr(moodUpdatedAtMillis, nowMillis)}"
    }

    fun isFreshMood(
        moodUpdatedAtMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        if (moodUpdatedAtMillis == null || moodUpdatedAtMillis <= 0L) return false
        return (nowMillis - moodUpdatedAtMillis) in 0L..FRESH_WINDOW_MS
    }
}
