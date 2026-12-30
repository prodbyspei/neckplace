package com.neckplace.core.ui.theme

import com.neckplace.core.model.SharedTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NecklaceMaterialThemeResolverTest {

    @Test
    fun detectRoseGoldTakesPrecedenceOverGold() {
        assertEquals(
            NecklaceMaterialAccent.ROSE_GOLD,
            NecklaceMaterialThemeResolver.detectMaterialFromModelCode("ROSE_GOLD_HEART_V2"),
        )
        assertEquals(
            NecklaceMaterialAccent.ROSE_GOLD,
            NecklaceMaterialThemeResolver.detectMaterialFromModelCode("rosegold_locket"),
        )
        assertEquals(
            NecklaceMaterialAccent.ROSE_GOLD,
            NecklaceMaterialThemeResolver.detectMaterialFromModelCode("kuvars_damla"),
        )
    }

    @Test
    fun detectSilverObsidianAndGoldTokens() {
        assertEquals(
            NecklaceMaterialAccent.SILVER,
            NecklaceMaterialThemeResolver.detectMaterialFromModelCode("SILVER_HEART_V1"),
        )
        assertEquals(
            NecklaceMaterialAccent.SILVER,
            NecklaceMaterialThemeResolver.detectMaterialFromModelCode("gumus_ay_v1"),
        )
        assertEquals(
            NecklaceMaterialAccent.OBSIDIAN,
            NecklaceMaterialThemeResolver.detectMaterialFromModelCode("OBSIDIAN_BAR_PRO"),
        )
        assertEquals(
            NecklaceMaterialAccent.OBSIDIAN,
            NecklaceMaterialThemeResolver.detectMaterialFromModelCode("onyx_edition"),
        )
        assertEquals(
            NecklaceMaterialAccent.GOLD,
            NecklaceMaterialThemeResolver.detectMaterialFromModelCode("CHAMPAGNE_GOLD_COIN"),
        )
    }

    @Test
    fun detectUnknownOrBlankModelCodeReturnsNull() {
        assertNull(NecklaceMaterialThemeResolver.detectMaterialFromModelCode(null))
        assertNull(NecklaceMaterialThemeResolver.detectMaterialFromModelCode("   "))
        assertNull(NecklaceMaterialThemeResolver.detectMaterialFromModelCode("CLASSIC_EDITION_X"))
    }

    @Test
    fun sharedThemeMappingAndStoredNameFallback() {
        assertEquals(
            NecklaceMaterialAccent.GOLD,
            NecklaceMaterialThemeResolver.fromSharedTheme(SharedTheme.OBSIDIAN_GOLD),
        )
        assertEquals(
            NecklaceMaterialAccent.SILVER,
            NecklaceMaterialThemeResolver.fromSharedTheme(SharedTheme.SILVER_MOON),
        )
        assertEquals(
            NecklaceMaterialAccent.ROSE_GOLD,
            NecklaceMaterialThemeResolver.fromSharedTheme(SharedTheme.ROSE_QUARTZ),
        )
        assertEquals(
            NecklaceMaterialAccent.OBSIDIAN,
            NecklaceMaterialThemeResolver.fromStoredName("obsidian", SharedTheme.SILVER_MOON),
        )
        assertEquals(
            NecklaceMaterialAccent.SILVER,
            NecklaceMaterialThemeResolver.fromStoredName("unknown", SharedTheme.SILVER_MOON),
        )
    }

    @Test
    fun autoMatchSuggestionTriggersOnlyWhenMaterialDiffers() {
        assertFalse(
            NecklaceMaterialThemeResolver.shouldSuggestAutoMatch(
                detected = null,
                current = NecklaceMaterialAccent.GOLD,
            ),
        )
        assertFalse(
            NecklaceMaterialThemeResolver.shouldSuggestAutoMatch(
                detected = NecklaceMaterialAccent.SILVER,
                current = NecklaceMaterialAccent.SILVER,
            ),
        )
        assertTrue(
            NecklaceMaterialThemeResolver.shouldSuggestAutoMatch(
                detected = NecklaceMaterialAccent.SILVER,
                current = NecklaceMaterialAccent.GOLD,
            ),
        )
    }
}
