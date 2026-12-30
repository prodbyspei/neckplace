package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.NecklaceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NecklaceDocumentMapperTest {
    @Test
    fun ownerUpdateContainsOnlyRuleAllowedKeysAndDeletesBlankOptionals() {
        val payload = NecklaceDocumentMapper.buildOwnerPreferencesUpdate(
            nickname = "   ",
            lostModeEnabled = true,
            lostMessage = "  Bulursanız destekle iletişime geçin.  ",
            serverTimestamp = "SERVER_TIME",
            deleteSentinel = "DELETE_FIELD",
        )
        assertEquals(setOf("nickname", "lostModeEnabled", "lostMessage", "updatedAt"), payload.keys)
        assertEquals("DELETE_FIELD", payload["nickname"])
        assertEquals(true, payload["lostModeEnabled"])
        assertEquals("Bulursanız destekle iletişime geçin.", payload["lostMessage"])
        assertEquals("SERVER_TIME", payload["updatedAt"])
    }

    @Test
    fun validatesNicknameAndLostMessageBounds() {
        assertNull(NecklaceDocumentMapper.validatePreferences("a".repeat(60), "b".repeat(300)))
        assertNotNull(NecklaceDocumentMapper.validatePreferences("a".repeat(61), null))
        assertNotNull(NecklaceDocumentMapper.validatePreferences(null, "b".repeat(301)))
    }

    @Test
    fun mapsFirestoreDocumentWithAllChipTypes() {
        val mapped = NecklaceDocumentMapper.mapToNecklace(
            data = mapOf(
                "serialNo" to "NP-2026-000777",
                "chipType" to "NTAG213",
                "modelCode" to "GOLD_MOON_V1",
                "pairGroupId" to "PG-2026-0099",
                "ownerUid" to "uid_1",
                "status" to "ACTIVE",
                "nickname" to "Ay Işığım",
                "lostModeEnabled" to false,
                "scanCount" to 19L,
            ),
            fallbackSerial = "NP-FALLBACK",
        )
        assertEquals("NP-2026-000777", mapped.serialNo)
        assertEquals(ChipType.NTAG213, mapped.chipType)
        assertEquals("PG-2026-0099", mapped.pairGroupId)
        assertEquals(NecklaceStatus.ACTIVE, mapped.status)
        assertEquals("Ay Işığım", mapped.nickname)
        assertEquals(19, mapped.scanCount)
    }
}
