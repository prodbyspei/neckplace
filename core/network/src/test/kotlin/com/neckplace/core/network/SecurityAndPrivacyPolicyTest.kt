package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.Couple
import com.neckplace.core.model.CoupleStatus
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceStatus
import com.neckplace.core.model.SharedTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndPrivacyPolicyTest {

    @Test
    fun deleteConfirmationSupportsTurkishCharacters() {
        assertNull(
            SecurityAndPrivacyPolicy.validateDeleteConfirmation(
                rawKeyword = "SİL",
                acknowledgedIrreversible = true,
                isPaired = false,
            ),
        )
        assertNull(
            SecurityAndPrivacyPolicy.validateDeleteConfirmation(
                rawKeyword = "  sil ",
                acknowledgedIrreversible = true,
                isPaired = false,
            ),
        )
        assertNull(
            SecurityAndPrivacyPolicy.validateDeleteConfirmation(
                rawKeyword = "sıl",
                acknowledgedIrreversible = true,
                isPaired = false,
            ),
        )
    }

    @Test
    fun deleteBlockedWhenPairedOrUnacknowledgedOrWrongKeyword() {
        assertFalse(SecurityAndPrivacyPolicy.canDeleteAccountDirectly(isPaired = true))
        assertTrue(SecurityAndPrivacyPolicy.canDeleteAccountDirectly(isPaired = false))

        assertNotNull(
            SecurityAndPrivacyPolicy.validateDeleteConfirmation("SİL", true, isPaired = true),
        )
        assertNotNull(
            SecurityAndPrivacyPolicy.validateDeleteConfirmation("SİL", false, isPaired = false),
        )
        assertNotNull(
            SecurityAndPrivacyPolicy.validateDeleteConfirmation("ONAY", true, isPaired = false),
        )
    }

    @Test
    fun privacyExportFilenameUsesIsoDate() {
        val now = 1_767_139_200_000L // 2025-12-31T00:00:00Z
        val name = SecurityAndPrivacyPolicy.buildPrivacyExportFilename(now)
        assertTrue(name.startsWith("neckplace_kvkk_verilerim_"))
        assertTrue(name.endsWith(".json"))
        assertEquals("neckplace_kvkk_verilerim_2025-12-31.json", name)
    }

    @Test
    fun kvkkExportIncludesCountsEscapesStringsAndExcludesSecrets() {
        val json = SecurityAndPrivacyPolicy.buildFullKvkkExportJson(
            exportedAtIso = "2026-12-30T20:00:00Z",
            ownerUid = "uid_123",
            ownerDisplayName = "Deniz",
            couple = Couple(
                coupleId = "cpl_1",
                memberIds = listOf("uid_123", "uid_456"),
                status = CoupleStatus.ACTIVE,
                sharedTheme = SharedTheme.OBSIDIAN_GOLD,
                streakCount = 5,
                totalScanCount = 12,
            ),
            dates = RelationshipDates(),
            partnerDisplayName = "Ece",
            necklaces = listOf(
                Necklace(
                    serialNo = "NP-2026-1",
                    chipType = ChipType.NTAG213,
                    modelCode = "SILVER_HEART_V1",
                    pairGroupId = null,
                    ownerUid = "uid_123",
                    status = NecklaceStatus.ACTIVE,
                ),
            ),
            pulses = emptyList(),
            memoryCount = 4,
            noteCount = 2,
            capsuleCount = 1,
            wishCount = 3,
            dailyAnswerCount = 7,
            customSpecialDayTitles = listOf("İlk \"Kahve\"\nGünü"),
            pinnedSongTitle = "Bir Derdim Var",
            biometricLockEnabled = true,
        )

        assertTrue(json.contains("\"kvkkSummary\""))
        assertTrue(json.contains("\"biometricLockEnabled\": true"))
        assertTrue(json.contains("\"memoryCount\": 4"))
        assertTrue(json.contains("\"secretNoteCount\": 2"))
        assertTrue(json.contains("\"timeCapsuleCount\": 1"))
        assertTrue(json.contains("\"wishCount\": 3"))
        assertTrue(json.contains("\"dailyAnswerCount\": 7"))
        assertTrue(json.contains("İlk \\\"Kahve\\\"\\nGünü"))
        assertTrue(json.contains("\"excludesSecrets\": true"))
        assertFalse(json.contains("fcmToken"))
        assertFalse(json.contains("@gmail.com"))
    }

    @Test
    fun kvkkSummaryItemsDescribeCurrentCountsAndPrivacyDefaults() {
        val items = SecurityAndPrivacyPolicy.buildKvkkSummaryItems(
            necklaceCount = 1,
            memoryCount = 3,
            noteCount = 2,
            capsuleCount = 1,
            wishCount = 4,
            dailyAnswerCount = 6,
            biometricLockEnabled = true,
        )
        assertEquals(4, items.size)
        assertTrue(items.first().detail.contains("Biyometrik kilit açık"))
        assertTrue(items[1].detail.contains("1 kolye"))
        assertTrue(items.last().detail.contains("GPS"))
    }
}
