package com.neckplace.core.database

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local preference storage for Neckplace app lock state and KVKK consent metadata.
 * Cleared completely on sign-out and permanent account deletion.
 */
@Singleton
class SecurityPrivacyPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isBiometricLockEnabled(): Boolean =
        prefs.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false)

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, enabled).apply()
    }

    fun getLastExportAtMillis(): Long =
        prefs.getLong(KEY_LAST_EXPORT_AT_MILLIS, 0L)

    fun setLastExportAtMillis(epochMillis: Long) {
        prefs.edit().putLong(KEY_LAST_EXPORT_AT_MILLIS, epochMillis.coerceAtLeast(0L)).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "neckplace_security_privacy"
        private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
        private const val KEY_LAST_EXPORT_AT_MILLIS = "last_export_at_millis"
    }
}
