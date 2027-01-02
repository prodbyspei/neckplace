package com.neckplace.app

import com.neckplace.app.auth.AppEntryState
import com.neckplace.app.auth.AuthRoutingPolicy
import com.neckplace.app.ui.ClaimWizardPolicy
import com.neckplace.core.database.OfflineSyncPolicy
import com.neckplace.core.model.ChipType
import com.neckplace.core.model.Couple
import com.neckplace.core.model.CoupleStatus
import com.neckplace.core.model.Mood
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.SharedTheme
import com.neckplace.core.model.UserProfile
import com.neckplace.core.network.CoupleDashboardMapper
import com.neckplace.core.network.RelationshipDates
import com.neckplace.core.nfc.NecklaceUriParser
import com.neckplace.core.ui.theme.NecklaceMaterialAccent
import com.neckplace.core.ui.theme.NecklaceMaterialThemeResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NecklaceCoreFlowsTest {

    @Test
    fun nfcScanFlowDefersUntilAuthThenResolvesClaimLabelsAndThemeAccent() {
        val parsed = NecklaceUriParser.parse(
            rawUrl = "https://neckplace.app/t/NP-2026-004213",
            detectedNdefMaxBytes = 137,
        ).getOrThrow()

        assertEquals(ChipType.NTAG213, parsed.chipType)
        assertEquals("NTAG 213", ClaimWizardPolicy.formatChipLabel(parsed.chipType))
        assertNull(ClaimWizardPolicy.validateNickname("İlk Kolyem"))

        val signedOutEntry = AuthRoutingPolicy.resolveEntryState(
            isBootstrapping = false,
            signedInUser = null,
            isDebugPreviewActive = false,
        )
        assertEquals(AppEntryState.ONBOARDING_AUTH, signedOutEntry)
        assertFalse(
            AuthRoutingPolicy.shouldAutoOpenScan(
                entryState = signedOutEntry,
                hasPendingNfcEvent = true,
                isCurrentlyOnScanRoute = false,
            ),
        )

        val signedInEntry = AuthRoutingPolicy.resolveEntryState(
            isBootstrapping = false,
            signedInUser = UserProfile(uid = "u1", displayName = "Elif Kaya"),
            isDebugPreviewActive = false,
        )
        assertEquals(AppEntryState.AUTHENTICATED, signedInEntry)
        assertTrue(
            AuthRoutingPolicy.shouldAutoOpenScan(
                entryState = signedInEntry,
                hasPendingNfcEvent = true,
                isCurrentlyOnScanRoute = false,
            ),
        )

        assertEquals(
            NecklaceMaterialAccent.ROSE_GOLD,
            NecklaceMaterialThemeResolver.detectMaterialFromModelCode("ROSE_GOLD_HEART_V1"),
        )
    }

    @Test
    fun pairedDashboardStateUsesPartnerInitialsThemeAndMood() {
        val now = 1_767_300_000_000L
        val couple = Couple(
            coupleId = "couple_1",
            memberIds = listOf("u1", "u2"),
            status = CoupleStatus.ACTIVE,
            sharedTheme = SharedTheme.SILVER_MOON,
            streakCount = 14,
            totalScanCount = 27,
        )
        val partner = UserProfile(
            uid = "u2",
            displayName = "İrem Deniz",
            mood = Mood.LOVE,
        )
        val state = CoupleDashboardMapper.buildDashboardState(
            couple = couple,
            partnerProfile = partner,
            dates = RelationshipDates(anniversaryDateEpochMillis = now - (10L * 86_400_000L)),
            totalNecklaceScans = 5,
            lastPulseEpochMillis = now - 120_000L,
            nowMillis = now,
            partnerMoodUpdatedAtMillis = now - 30_000L,
        )

        assertTrue(state.isPaired)
        assertTrue(state.isCoupleActive)
        assertEquals("İD", state.partnerInitials)
        assertEquals("İrem Deniz", state.partnerDisplayName)
        assertEquals("Gümüş Ay", state.sharedThemeLabel)
        assertEquals(27, state.totalScanCount)
        assertEquals("Seri: 14", state.streakLabel)
        assertEquals("10 Gün", state.daysTogetherLabel)
        assertTrue(state.partnerMoodLabel.orEmpty().contains("Aşık"))
        assertFalse(state.isUsingSampleData)
    }

    @Test
    fun offlineSyncRetriesNetworkErrorsAndDropsPermanentErrors() {
        val networkErr = NecklaceError.NetworkUnavailable("Bağlantı yok, lütfen tekrar dene.")
        val claimedErr = NecklaceError.AlreadyClaimed("Bu kolye başka bir hesaba kayıtlı.")
        val invalidErr = NecklaceError.InvalidRequest("Başlık boş olamaz.")

        assertTrue(OfflineSyncPolicy.isRetryableErrorMessage(networkErr.message))
        assertFalse(OfflineSyncPolicy.isRetryableErrorMessage(claimedErr.message))
        assertFalse(OfflineSyncPolicy.isRetryableErrorMessage(invalidErr.message))
    }
}
