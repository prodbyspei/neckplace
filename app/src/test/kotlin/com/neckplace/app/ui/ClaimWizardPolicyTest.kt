package com.neckplace.app.ui

import com.neckplace.core.model.ChipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaimWizardPolicyTest {
    @Test
    fun normalizesAndValidatesNicknameAgainstFirestoreRuleLimit() {
        assertNull(ClaimWizardPolicy.normalizeNickname("   "))
        assertEquals("Yıldızım", ClaimWizardPolicy.normalizeNickname("  Yıldızım  "))
        assertNull(ClaimWizardPolicy.validateNickname("a".repeat(60)))
        assertNotNull(ClaimWizardPolicy.validateNickname("a".repeat(61)))
    }

    @Test
    fun formatsKnownAndFallbackModelLabels() {
        assertEquals("Silver Heart v1", ClaimWizardPolicy.formatModelLabel("SILVER_HEART_V1"))
        assertEquals("Gold Pair Set v1", ClaimWizardPolicy.formatModelLabel("PAIR_SET_GOLD_V1"))
        assertEquals("Onyx Drop V2", ClaimWizardPolicy.formatModelLabel("ONYX_DROP_V2"))
    }

    @Test
    fun formatsAllSupportedNtagChipTypes() {
        assertEquals("NTAG 213", ClaimWizardPolicy.formatChipLabel(ChipType.NTAG213))
        assertEquals("NTAG 215", ClaimWizardPolicy.formatChipLabel(ChipType.NTAG215))
        assertEquals("NTAG 216", ClaimWizardPolicy.formatChipLabel(ChipType.NTAG216))
        assertEquals("NTAG 424 DNA", ClaimWizardPolicy.formatChipLabel(ChipType.NTAG424_DNA))
        assertEquals("NTAG (Standart)", ClaimWizardPolicy.formatChipLabel(ChipType.NTAG_GENERIC))
        assertEquals("Simülatör", ClaimWizardPolicy.formatChipLabel(ChipType.SIMULATOR))
    }

    @Test
    fun differentiatesPairAndSinglePreviewSubtitles() {
        assertTrue(ClaimWizardPolicy.buildPreviewSubtitle(hasPairGroup = true).contains("Çift Seti"))
        assertTrue(ClaimWizardPolicy.buildPreviewSubtitle(hasPairGroup = false).contains("Tekli"))
    }
}
