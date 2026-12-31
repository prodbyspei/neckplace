package com.neckplace.core.database

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight persistent implementation of [LocalSessionPreferences] backed by private
 * SharedPreferences so pending NFC payloads survive process death or Google Sign-In redirects
 * without extra dependencies. Ready to swap for DataStore in Faz 4 if needed.
 */
@Singleton
class SharedPrefsLocalSessionPreferences @Inject constructor(
    @ApplicationContext context: Context,
) : LocalSessionPreferences {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override suspend fun getPendingNfcPayload(): String? =
        prefs.getString(KEY_PENDING_NFC_PAYLOAD, null)?.takeIf { it.isNotBlank() }

    override suspend fun setPendingNfcPayload(rawUrl: String?) {
        prefs.edit().apply {
            if (rawUrl.isNullOrBlank()) {
                remove(KEY_PENDING_NFC_PAYLOAD)
            } else {
                putString(KEY_PENDING_NFC_PAYLOAD, rawUrl.trim())
            }
        }.apply()
    }

    override suspend fun hasCompletedOnboarding(): Boolean =
        prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }

    companion object {
        private const val PREFS_NAME = "neckplace_session_prefs"
        private const val KEY_PENDING_NFC_PAYLOAD = "pending_nfc_payload"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseBindingsModule {
    @Binds
    @Singleton
    abstract fun bindLocalSessionPreferences(
        impl: SharedPrefsLocalSessionPreferences,
    ): LocalSessionPreferences

    @Binds
    @Singleton
    abstract fun bindTimelineOfflineCache(
        impl: SqliteTimelineOfflineCache,
    ): TimelineOfflineCache

    @Binds
    @Singleton
    abstract fun bindOfflineSyncQueueStore(
        impl: SqliteOfflineSyncQueueStore,
    ): OfflineSyncQueueStore
}
