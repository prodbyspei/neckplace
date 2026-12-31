package com.neckplace.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationAndAccessibilityTest {

    @Test
    fun resolveAppLocaleSupportsTurkishEnglishAndFallback() {
        assertEquals(AppLocale.EN, LocalizationPolicy.resolveAppLocale("en"))
        assertEquals(AppLocale.EN, LocalizationPolicy.resolveAppLocale("en-US"))
        assertEquals(AppLocale.TR, LocalizationPolicy.resolveAppLocale("tr-TR"))
        assertEquals(AppLocale.TR, LocalizationPolicy.resolveAppLocale("de-DE"))
        assertEquals(AppLocale.TR, LocalizationPolicy.resolveAppLocale(null))
    }

    @Test
    fun navLabelsMatchTurkishAndEnglishDefinitions() {
        assertEquals("Biz", LocalizationPolicy.navLabelFor("biz", AppLocale.TR))
        assertEquals("Us", LocalizationPolicy.navLabelFor("biz", AppLocale.EN))
        assertEquals("Kolyem", LocalizationPolicy.navLabelFor("kolyem", AppLocale.TR))
        assertEquals("Necklace", LocalizationPolicy.navLabelFor("kolyem", AppLocale.EN))
        assertEquals("Anılar", LocalizationPolicy.navLabelFor("anilar", AppLocale.TR))
        assertEquals("Memories", LocalizationPolicy.navLabelFor("anilar", AppLocale.EN))
        assertEquals("Ayarlar", LocalizationPolicy.navLabelFor("ayarlar", AppLocale.TR))
        assertEquals("Settings", LocalizationPolicy.navLabelFor("ayarlar", AppLocale.EN))
    }

    @Test
    fun neckplaceMetallicAccentsMeetWcagAaOnObsidianBackgroundAndSurface() {
        val background = 0x0B0B0E
        val surface = 0x14141A
        val accents = listOf(
            0xD4AF7A, // GoldPrimary
            0xC9CDD4, // SilverPrimary
            0xE0A8B8, // RosePrimary
            0xB8B5B0, // ObsidianPlatinumPrimary
            0xF5F2EB, // IvoryPrimary
            0xA8A39A, // StoneSecondary
            0x8C8880, // AshMuted
            0x7CC4A4, // SuccessSage
            0xE56B6F, // ErrorCrimson
        )
        for (color in accents) {
            assertTrue(
                "Accent 0x${color.toString(16)} should meet WCAG AA on background",
                LocalizationPolicy.meetsWcagAA(color, background),
            )
            assertTrue(
                "Accent 0x${color.toString(16)} should meet WCAG AA on surface",
                LocalizationPolicy.meetsWcagAA(color, surface),
            )
        }
    }

    @Test
    fun lowContrastColorPairFailsNormalTextThreshold() {
        assertFalse(LocalizationPolicy.meetsWcagAA(0x262630, 0x14141A, isLargeText = false))
        assertTrue(LocalizationPolicy.contrastRatio(0xFFFFFF, 0x000000) > 20.0)
    }

    @Test
    fun fontScaleCategoriesClassifyDefaultLargeAndExtraLarge() {
        assertEquals("DEFAULT", LocalizationPolicy.describeFontScaleCategory(1.0f))
        assertEquals("L", LocalizationPolicy.describeFontScaleCategory(1.3f))
        assertEquals("XL", LocalizationPolicy.describeFontScaleCategory(1.6f))
    }
}
