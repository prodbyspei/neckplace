package com.neckplace.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ModelDefaultsTest {
    @Test
    fun userProfileDefaultsAreSafe() {
        val profile = UserProfile(uid = "u1", displayName = "Deniz")
        assertEquals(Mood.NONE, profile.mood)
        assertEquals("", profile.coupleId)
    }

    @Test
    fun necklaceDefaultsDisableLostMode() {
        val necklace = Necklace(
            serialNo = "NP-2026-000001",
            chipType = ChipType.NTAG215,
            modelCode = "SILVER_HEART_V1",
            ownerUid = "u1",
            status = NecklaceStatus.ACTIVE,
        )
        assertFalse(necklace.lostModeEnabled)
        assertEquals(0, necklace.scanCount)
    }
}
