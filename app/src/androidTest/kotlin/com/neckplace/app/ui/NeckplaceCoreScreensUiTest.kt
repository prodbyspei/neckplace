package com.neckplace.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.neckplace.app.R
import com.neckplace.core.model.PulseType
import com.neckplace.core.network.HomeDashboardState
import com.neckplace.core.network.PulseDocumentMapper
import com.neckplace.core.ui.theme.NeckplaceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NecklaceCoreScreensUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun str(resId: Int, vararg formatArgs: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resId, *formatArgs)

    @Test
    fun homeScreen_unpairedState_rendersPairingAndPulseActions() {
        var pairingClicks = 0
        var moodClicks = 0
        var pulseClicks = 0

        composeRule.setContent {
            NeckplaceTheme {
                HomeScreen(
                    onOpenScan = {},
                    currentMoodLabel = "Mutlu",
                    onEditMood = { moodClicks += 1 },
                    dashboard = HomeDashboardState(isPaired = false),
                    onOpenPairing = { pairingClicks += 1 },
                    selectedPulseType = PulseType.HEARTBEAT,
                    onPulseSent = { pulseClicks += 1 },
                )
            }
        }

        val homeTitle = str(R.string.home_title)
        val unpairedCd = str(R.string.home_unpaired_cd)
        val moodCd = str(R.string.home_mood_cd, "Mutlu")
        val heartbeatLabel = PulseDocumentMapper.displayLabelTr(PulseType.HEARTBEAT)
        val pulseHint = str(R.string.home_pulse_tap_hint, heartbeatLabel)
        val pulseSentHint = str(R.string.home_pulse_sent_count, heartbeatLabel, 1)

        composeRule.onNodeWithText(homeTitle).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(unpairedCd).assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription(moodCd).assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription(pulseHint).assertIsDisplayed().performClick()
        composeRule.onNodeWithText(pulseSentHint).assertIsDisplayed()

        assertEquals(1, pairingClicks)
        assertEquals(1, moodClicks)
        assertEquals(1, pulseClicks)
    }

    @Test
    fun homeScreen_pairedState_rendersPartnerSummaryAndDaysCounter() {
        var pairingClicks = 0

        composeRule.setContent {
            NeckplaceTheme {
                HomeScreen(
                    onOpenScan = {},
                    dashboard = HomeDashboardState(
                        isPaired = true,
                        isCoupleActive = true,
                        daysTogetherLabel = "128 Gün",
                        partnerDisplayName = "Elif Kaya",
                        partnerInitials = "EK",
                        partnerMoodLabel = "Özledim · Az önce",
                        partnerStatusLabel = "Ortak tema: Obsidyen Altın",
                    ),
                    onOpenPairing = { pairingClicks += 1 },
                )
            }
        }

        composeRule.onNodeWithText("128 Gün").assertIsDisplayed()
        composeRule.onNodeWithText("Elif Kaya").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(str(R.string.home_paired_cd))
            .assertIsDisplayed()
            .performClick()

        assertEquals(1, pairingClicks)
    }

    @Test
    fun biometricLockOverlay_displaysMessageAndTriggersCallbacks() {
        var unlocked = false
        var signedOut = false
        val errorCopy = "Doğrulama iptal edildi."

        composeRule.setContent {
            NeckplaceTheme {
                BiometricLockOverlay(
                    statusMessage = errorCopy,
                    onUnlockClick = { unlocked = true },
                    onSignOutClick = { signedOut = true },
                )
            }
        }

        composeRule.onNodeWithText(str(R.string.lock_title)).assertIsDisplayed()
        composeRule.onNodeWithText(errorCopy).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.lock_unlock_btn)).assertIsDisplayed().performClick()
        composeRule.onNodeWithText(str(R.string.settings_sign_out)).assertIsDisplayed().performClick()

        assertTrue(unlocked)
        assertTrue(signedOut)
    }

    @Test
    fun onboardingAuthScreen_advancesSlidesAndInvokesPreviewSignIn() {
        var completed = false
        var previewSignedIn = false

        composeRule.setContent {
            NeckplaceTheme {
                OnboardingAuthScreen(
                    initialPage = 0,
                    hasPendingNfc = false,
                    isBackendConnected = false,
                    isSigningIn = false,
                    authErrorMessage = null,
                    showDebugPreviewOption = true,
                    onGoogleSignIn = {},
                    onDebugPreviewSignIn = { previewSignedIn = true },
                    onOnboardingCompleted = { completed = true },
                )
            }
        }

        composeRule.onNodeWithText("Devam").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Devam").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Önizleme Modunda Devam Et").assertIsDisplayed().performClick()

        assertTrue(completed)
        assertTrue(previewSignedIn)
    }
}
