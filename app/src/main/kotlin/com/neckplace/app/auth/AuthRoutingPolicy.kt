package com.neckplace.app.auth

import com.neckplace.core.model.UserProfile

/**
 * Top-level launch gate for the app after reading onboarding and session state.
 */
enum class AppEntryState {
    SPLASH,
    ONBOARDING_AUTH,
    AUTHENTICATED,
}

/**
 * Pure Kotlin routing policy kept separate from Compose so session/deep-link rules
 * can be verified directly by JVM unit tests.
 */
object AuthRoutingPolicy {
    const val ONBOARDING_PAGE_COUNT = 3
    const val LAST_ONBOARDING_PAGE = ONBOARDING_PAGE_COUNT - 1

    fun resolveEntryState(
        isBootstrapping: Boolean,
        signedInUser: UserProfile?,
        isDebugPreviewActive: Boolean,
    ): AppEntryState = when {
        isBootstrapping -> AppEntryState.SPLASH
        signedInUser != null || isDebugPreviewActive -> AppEntryState.AUTHENTICATED
        else -> AppEntryState.ONBOARDING_AUTH
    }

    fun initialOnboardingPage(hasCompletedOnboarding: Boolean): Int =
        if (hasCompletedOnboarding) LAST_ONBOARDING_PAGE else 0

    fun shouldAutoOpenScan(
        entryState: AppEntryState,
        hasPendingNfcEvent: Boolean,
        isCurrentlyOnScanRoute: Boolean,
    ): Boolean = entryState == AppEntryState.AUTHENTICATED &&
        hasPendingNfcEvent &&
        !isCurrentlyOnScanRoute
}
