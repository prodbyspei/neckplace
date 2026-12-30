package com.neckplace.app.auth

import com.neckplace.core.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRoutingPolicyTest {
    private val sampleUser = UserProfile(uid = "uid-1", displayName = "Deniz")

    @Test
    fun showsSplashWhileBootstrappingEvenIfUserIsPresent() {
        assertEquals(
            AppEntryState.SPLASH,
            AuthRoutingPolicy.resolveEntryState(
                isBootstrapping = true,
                signedInUser = sampleUser,
                isDebugPreviewActive = true,
            ),
        )
    }

    @Test
    fun showsOnboardingAuthWhenSignedOutAndPreviewInactive() {
        assertEquals(
            AppEntryState.ONBOARDING_AUTH,
            AuthRoutingPolicy.resolveEntryState(
                isBootstrapping = false,
                signedInUser = null,
                isDebugPreviewActive = false,
            ),
        )
    }

    @Test
    fun allowsAuthenticatedStateForSignedInUserOrDebugPreview() {
        assertEquals(
            AppEntryState.AUTHENTICATED,
            AuthRoutingPolicy.resolveEntryState(
                isBootstrapping = false,
                signedInUser = sampleUser,
                isDebugPreviewActive = false,
            ),
        )
        assertEquals(
            AppEntryState.AUTHENTICATED,
            AuthRoutingPolicy.resolveEntryState(
                isBootstrapping = false,
                signedInUser = null,
                isDebugPreviewActive = true,
            ),
        )
    }

    @Test
    fun jumpsDirectlyToLastSlideWhenOnboardingAlreadyCompleted() {
        assertEquals(0, AuthRoutingPolicy.initialOnboardingPage(hasCompletedOnboarding = false))
        assertEquals(
            AuthRoutingPolicy.LAST_ONBOARDING_PAGE,
            AuthRoutingPolicy.initialOnboardingPage(hasCompletedOnboarding = true),
        )
    }

    @Test
    fun autoOpensScanOnlyAfterAuthenticationWhenPendingPayloadExists() {
        assertFalse(
            AuthRoutingPolicy.shouldAutoOpenScan(
                entryState = AppEntryState.ONBOARDING_AUTH,
                hasPendingNfcEvent = true,
                isCurrentlyOnScanRoute = false,
            ),
        )
        assertTrue(
            AuthRoutingPolicy.shouldAutoOpenScan(
                entryState = AppEntryState.AUTHENTICATED,
                hasPendingNfcEvent = true,
                isCurrentlyOnScanRoute = false,
            ),
        )
        assertFalse(
            AuthRoutingPolicy.shouldAutoOpenScan(
                entryState = AppEntryState.AUTHENTICATED,
                hasPendingNfcEvent = true,
                isCurrentlyOnScanRoute = true,
            ),
        )
        assertFalse(
            AuthRoutingPolicy.shouldAutoOpenScan(
                entryState = AppEntryState.AUTHENTICATED,
                hasPendingNfcEvent = false,
                isCurrentlyOnScanRoute = false,
            ),
        )
    }
}
