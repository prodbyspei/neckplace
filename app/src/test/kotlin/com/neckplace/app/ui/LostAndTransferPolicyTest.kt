package com.neckplace.app.ui

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.NecklaceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LostAndTransferPolicyTest {
    @Test
    fun permitsEditsOnlyWhenActiveOrLostMatchingFirestoreRules() {
        assertTrue(LostAndTransferPolicy.canOwnerEditPreferences(NecklaceStatus.ACTIVE))
        assertTrue(LostAndTransferPolicy.canOwnerEditPreferences(NecklaceStatus.LOST))
        assertFalse(LostAndTransferPolicy.canOwnerEditPreferences(NecklaceStatus.LOCKED))
        assertFalse(LostAndTransferPolicy.canOwnerEditPreferences(NecklaceStatus.UNCLAIMED))
    }

    @Test
    fun validatesLostMessageLengthAndResolvesDefaultFallback() {
        assertNull(LostAndTransferPolicy.validateLostMessage("a".repeat(300)))
        assertNotNull(LostAndTransferPolicy.validateLostMessage("a".repeat(301)))
        assertNull(LostAndTransferPolicy.normalizeLostMessage("   "))
        assertEquals(
            LostAndTransferPolicy.DEFAULT_LOST_MESSAGE,
            LostAndTransferPolicy.resolveFinderMessage("   "),
        )
    }

    @Test
    fun flagsPotentialPhoneOrEmailInPublicLostMessage() {
        assertTrue(LostAndTransferPolicy.containsPotentialPersonalInfo("Bana test@example.com yaz"))
        assertTrue(LostAndTransferPolicy.containsPotentialPersonalInfo("Ara: +90 555 123 45 67"))
        assertFalse(LostAndTransferPolicy.containsPotentialPersonalInfo(LostAndTransferPolicy.DEFAULT_LOST_MESSAGE))
    }

    @Test
    fun buildsEncodedSupportMailtoUriAndTransferBody() {
        val body = LostAndTransferPolicy.buildGiftTransferBody(
            serialNo = "NP-2026-000123",
            chipType = ChipType.NTAG213,
            modelLabel = "Silver Heart v1",
        )
        assertTrue(body.contains("NP-2026-000123"))
        assertTrue(body.contains("NTAG 213"))
        val uri = LostAndTransferPolicy.buildSupportMailtoUri("Kolye Devir", body)
        assertTrue(uri.startsWith("mailto:destek@neckplace.app?subject=Kolye%20Devir"))
    }
}
