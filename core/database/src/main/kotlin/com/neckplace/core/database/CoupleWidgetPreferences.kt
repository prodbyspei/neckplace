package com.neckplace.core.database

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local SharedPreferences store backing the Neckplace Glance home screen widget.
 * Cleared on sign-out so no private couple details linger on the launcher.
 */
@Singleton
class CoupleWidgetPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSnapshot(): CoupleWidgetSnapshot {
        val raw = prefs.getString(KEY_SNAPSHOT, null)
        return CoupleWidgetPolicy.decodeSnapshot(raw)
    }

    fun saveSnapshot(snapshot: CoupleWidgetSnapshot) {
        val existing = loadSnapshot()
        val preservedFeedback = if (snapshot.lastFeedback.isNotBlank()) {
            snapshot.lastFeedback to snapshot.lastFeedbackAtMillis
        } else {
            existing.lastFeedback to existing.lastFeedbackAtMillis
        }
        val merged = snapshot.copy(
            lastFeedback = preservedFeedback.first,
            lastFeedbackAtMillis = preservedFeedback.second,
        )
        prefs.edit()
            .putString(KEY_SNAPSHOT, CoupleWidgetPolicy.encodeSnapshot(merged))
            .apply()
    }

    fun updateLastFeedback(
        message: String,
        atEpochMillis: Long = System.currentTimeMillis(),
    ): CoupleWidgetSnapshot {
        val current = loadSnapshot()
        val updated = current.copy(
            lastFeedback = CoupleWidgetPolicy.sanitizeText(
                raw = message,
                fallback = "",
                maxLength = CoupleWidgetPolicy.MAX_FEEDBACK_LENGTH,
            ),
            lastFeedbackAtMillis = atEpochMillis,
        )
        prefs.edit()
            .putString(KEY_SNAPSHOT, CoupleWidgetPolicy.encodeSnapshot(updated))
            .apply()
        return updated
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "neckplace_home_widget"
        private const val KEY_SNAPSHOT = "widget_snapshot_v1"
    }
}
