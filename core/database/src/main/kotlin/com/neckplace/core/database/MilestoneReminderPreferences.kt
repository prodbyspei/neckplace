package com.neckplace.core.database

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class ReminderSettings(
    val enabled: Boolean = true,
    val daysBefore: Int = 1,
)

data class StoredSpecialDay(
    val id: String,
    val title: String,
    val month: Int,
    val dayOfMonth: Int,
)

/**
 * Lightweight local persistence for milestone reminder preferences and custom annual
 * special days (e.g., partner birthday). Stored on-device in private SharedPreferences.
 */
@Singleton
class MilestoneReminderPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): ReminderSettings = ReminderSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, true),
        daysBefore = prefs.getInt(KEY_DAYS_BEFORE, 1).let { if (it in ALLOWED_LEAD_DAYS) it else 1 },
    )

    fun saveSettings(settings: ReminderSettings) {
        val safeDays = if (settings.daysBefore in ALLOWED_LEAD_DAYS) settings.daysBefore else 1
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putInt(KEY_DAYS_BEFORE, safeDays)
            .apply()
    }

    fun loadSpecialDays(): List<StoredSpecialDay> {
        val raw = prefs.getString(KEY_CUSTOM_DAYS, null) ?: return emptyList()
        val flat = MemoryInteractionPolicy.decodeStringList(raw)
        val result = mutableListOf<StoredSpecialDay>()
        var i = 0
        while (i + 3 < flat.size) {
            val id = flat[i]
            val month = flat[i + 1].toIntOrNull()
            val day = flat[i + 2].toIntOrNull()
            val title = flat[i + 3]
            if (id.isNotBlank() && title.isNotBlank() && month != null && day != null && month in 1..12 && day in 1..31) {
                result.add(StoredSpecialDay(id = id, title = title, month = month, dayOfMonth = day))
            }
            i += 4
        }
        return result
    }

    fun saveSpecialDays(days: List<StoredSpecialDay>) {
        val flat = days.flatMap { listOf(it.id, it.month.toString(), it.dayOfMonth.toString(), it.title) }
        prefs.edit()
            .putString(KEY_CUSTOM_DAYS, MemoryInteractionPolicy.encodeStringList(flat))
            .apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "neckplace_milestone_reminders"
        private const val KEY_ENABLED = "reminders_enabled"
        private const val KEY_DAYS_BEFORE = "reminders_days_before"
        private const val KEY_CUSTOM_DAYS = "custom_special_days"
        val ALLOWED_LEAD_DAYS = setOf(0, 1, 3)
    }
}
