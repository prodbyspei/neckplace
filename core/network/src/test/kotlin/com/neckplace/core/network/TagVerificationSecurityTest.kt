package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NecklaceTagPayload
import com.neckplace.core.model.ScanAction
import com.neckplace.core.model.ScanSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TagVerificationSecurityTest {
    @Test
    fun sunPolicyValidatesHexAndLengthBounds() {
        assertNull(
            Ntag424SunPolicy.validateSunParameters(
                piccData = "0123456789ABCDEF0123456789ABCDEF",
                cmac = "0123456789ABCDEF",
            ),
        )
        assertTrue(
            Ntag424SunPolicy.validateSunParameters(null, "0123456789ABCDEF") is NecklaceError.InvalidTag,
        )
        assertTrue(
            Ntag424SunPolicy.validateSunParameters("ZZZZZZZZZZZZZZZZ", "0123456789ABCDEF") is NecklaceError.InvalidTag,
        )
        assertTrue(
            Ntag424SunPolicy.validateSunParameters("0123456789ABCDEF", "SHORT") is NecklaceError.InvalidTag,
        )
    }

    @Test
    fun readCounterBlocksReplayAndNegativeValues() {
        assertNull(Ntag424SunPolicy.checkReadCounter(previousCounter = 5L, incomingCounter = 6L))
        assertTrue(
            Ntag424SunPolicy.checkReadCounter(previousCounter = 5L, incomingCounter = 5L) is NecklaceError.ReplayDetected,
        )
        assertTrue(
            Ntag424SunPolicy.checkReadCounter(previousCounter = 5L, incomingCounter = 4L) is NecklaceError.ReplayDetected,
        )
        assertTrue(
            Ntag424SunPolicy.checkReadCounter(previousCounter = 5L, incomingCounter = -1L) is NecklaceError.InvalidRequest,
        )
    }

    @Test
    fun fakeServiceDetectsReplayAndValidatesProductionSunTags() = runBlocking {
        val service = FakeTagVerificationService()

        // Non-simulator NTAG 424 DNA with malformed params must fail.
        val badProd = service.verifyScan(
            TagVerificationRequest(
                payload = NecklaceTagPayload(
                    rawUrl = "https://neckplace.app/t/NP-2026-000100?picc=BAD&cmac=BAD",
                    serialNo = "NP-2026-000100",
                    chipType = ChipType.NTAG424_DNA,
                    piccData = "BAD",
                    cmac = "BAD",
                ),
                source = ScanSource.APP_LINK,
            ),
        )
        assertTrue(badProd is NecklaceResult.Failure)
        assertTrue((badProd as NecklaceResult.Failure).error is NecklaceError.InvalidTag)

        // Increasing counter succeeds; repeating the same counter triggers ReplayDetected.
        val first = service.verifyScan(
            TagVerificationRequest(
                payload = NecklaceTagPayload(
                    rawUrl = "https://neckplace.app/t/NP-2026-000200?picc=0123456789ABCDEF&cmac=0123456789ABCDEF",
                    serialNo = "NP-2026-000200",
                    chipType = ChipType.NTAG424_DNA,
                    piccData = "0123456789ABCDEF",
                    cmac = "0123456789ABCDEF",
                ),
                source = ScanSource.APP_LINK,
                simulatedReadCounter = 10L,
            ),
        )
        assertTrue(first is NecklaceResult.Success)

        val replay = service.verifyScan(
            TagVerificationRequest(
                payload = NecklaceTagPayload(
                    rawUrl = "https://neckplace.app/t/NP-2026-000200?picc=0123456789ABCDEF&cmac=0123456789ABCDEF",
                    serialNo = "NP-2026-000200",
                    chipType = ChipType.NTAG424_DNA,
                    piccData = "0123456789ABCDEF",
                    cmac = "0123456789ABCDEF",
                ),
                source = ScanSource.APP_LINK,
                simulatedReadCounter = 10L,
            ),
        )
        assertTrue(replay is NecklaceResult.Failure)
        assertTrue((replay as NecklaceResult.Failure).error is NecklaceError.ReplayDetected)
    }

    @Test
    fun fakeServiceClaimsPairNecklaceOnceAndBlocksDuplicateClaim() = runBlocking {
        val service = FakeTagVerificationService(currentUid = "uid_me")
        val request = TagVerificationRequest(
            payload = NecklaceTagPayload(
                rawUrl = "https://neckplace.app/t/NP-SIM-PAIR-001",
                serialNo = "NP-SIM-PAIR-001",
                chipType = ChipType.NTAG424_DNA,
            ),
            source = ScanSource.SIMULATOR,
        )

        val claimed = service.verifyAndClaim(request, nickname = "Altın Kalp")
        assertTrue(claimed is NecklaceResult.Success)
        val result = (claimed as NecklaceResult.Success).value
        assertEquals("uid_me", result.necklace.ownerUid)
        assertTrue(result.pairCandidate.canStartPairRitual)

        val duplicate = service.verifyAndClaim(request)
        assertTrue(duplicate is NecklaceResult.Failure)
        assertTrue((duplicate as NecklaceResult.Failure).error is NecklaceError.AlreadyClaimed)

        val lost = service.verifyScan(
            TagVerificationRequest(
                payload = NecklaceTagPayload(
                    rawUrl = "https://neckplace.app/t/NP-SIM-LOST-001",
                    serialNo = "NP-SIM-LOST-001",
                ),
                source = ScanSource.SIMULATOR,
            ),
        ) as NecklaceResult.Success
        assertEquals(ScanAction.LOST_FOUND, lost.value.action)
        assertNotNull(lost.value.lostFound?.message)
    }
}
