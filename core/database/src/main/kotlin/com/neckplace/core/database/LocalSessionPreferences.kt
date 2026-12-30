package com.neckplace.core.database

/**
 * Placeholder module contract for Room offline cache and DataStore preferences (Faz 1 / Faz 4).
 */
interface LocalSessionPreferences {
    suspend fun getPendingNfcPayload(): String?
    suspend fun setPendingNfcPayload(rawUrl: String?)
    suspend fun hasCompletedOnboarding(): Boolean
    suspend fun setOnboardingCompleted(completed: Boolean)
}
